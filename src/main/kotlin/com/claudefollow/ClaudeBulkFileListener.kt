package com.claudefollow

import com.intellij.notification.Notification
import com.intellij.notification.NotificationType
import com.intellij.notification.Notifications
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.editor.markup.HighlighterLayer
import com.intellij.openapi.editor.markup.HighlighterTargetArea
import com.intellij.openapi.editor.markup.TextAttributes
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileContentChangeEvent
import com.intellij.openapi.vfs.newvfs.events.VFileCreateEvent
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.ui.JBColor
import com.intellij.util.concurrency.AppExecutorUtil
import java.util.concurrent.TimeUnit

class ClaudeBulkFileListener(private val project: Project) : BulkFileListener {

    override fun after(events: MutableList<out VFileEvent>) {
        if (!FollowModeService.getInstance().isEnabled) return

        for (event in events) {
            when (event) {
                is VFileContentChangeEvent -> {
                    val file = event.file ?: continue
                    if (!isProjectFile(file)) continue
                    handleContentChange(file)
                }
                is VFileCreateEvent -> {
                    val file = event.file ?: continue
                    if (!isProjectFile(file) || file.isDirectory) continue
                    handleFileCreated(file)
                }
            }
        }
    }

    private fun isProjectFile(file: VirtualFile): Boolean {
        if (file.isDirectory) return false
        val basePath = project.basePath ?: return false

        // Must be strictly inside the project root (not just a prefix match on a sibling dir)
        val relativePath = file.path.removePrefix(basePath)
        if (!relativePath.startsWith("/")) return false  // not inside basePath

        // Reject dotfiles and hidden directories anywhere in the path
        val segments = relativePath.split("/").filter { it.isNotEmpty() }
        if (segments.any { it.startsWith(".") }) return false

        // Reject common non-source dirs (build output, caches)
        val topLevel = segments.firstOrNull() ?: return false
        if (topLevel in setOf("build", "out", ".gradle", "node_modules", ".git")) return false

        return true
    }

    private fun handleContentChange(file: VirtualFile) {
        val newContent = try {
            ApplicationManager.getApplication().runReadAction<String> {
                String(file.contentsToByteArray())
            }
        } catch (_: Exception) { return }

        val service = FollowModeService.getInstance()
        val prevContent = service.getPreviousContent(file.path)
        service.cacheContent(file.path, newContent)

        if (prevContent == newContent) return

        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            val editorManager = FileEditorManager.getInstance(project)
            editorManager.openFile(file, true)
            val editor = editorManager.selectedTextEditor ?: return@invokeLater

            if (prevContent != null) {
                val firstChanged = findFirstChangedLine(prevContent, newContent)
                if (firstChanged >= 0) {
                    scrollToLine(editor, firstChanged)
                    highlightChanges(editor, prevContent, newContent)
                }
            } else {
                // First time seeing this file — just scroll to top
                scrollToLine(editor, 0)
            }
        }
    }

    private fun handleFileCreated(file: VirtualFile) {
        ApplicationManager.getApplication().invokeLater {
            if (project.isDisposed) return@invokeLater
            FileEditorManager.getInstance(project).openFile(file, true)
            Notifications.Bus.notify(
                Notification("Claude Follow", "Claude created ${file.name}", NotificationType.INFORMATION),
                project
            )
        }
    }

    private fun findFirstChangedLine(prev: String, new: String): Int {
        val prevLines = prev.lines()
        val newLines = new.lines()
        for (i in newLines.indices) {
            if (i >= prevLines.size || prevLines[i] != newLines[i]) return i
        }
        return -1
    }

    private fun scrollToLine(editor: Editor, line: Int) {
        val lineCount = editor.document.lineCount
        if (lineCount == 0) return
        val safeLine = line.coerceIn(0, lineCount - 1)
        val offset = editor.document.getLineStartOffset(safeLine)
        editor.caretModel.moveToOffset(offset)
        editor.scrollingModel.scrollToCaret(ScrollType.CENTER)
    }

    private fun highlightChanges(editor: Editor, prev: String, new: String) {
        val prevLines = prev.lines()
        val newLines = new.lines()
        val markup = editor.markupModel

        // Clear previous Claude highlights
        markup.allHighlighters
            .filter { it.errorStripeTooltip == TOOLTIP }
            .forEach { markup.removeHighlighter(it) }

        val addedAttr = TextAttributes().apply {
            backgroundColor = JBColor(0xC8F5C8, 0x2A4A2A) // green — new line
        }
        val modifiedAttr = TextAttributes().apply {
            backgroundColor = JBColor(0xFFFAC8, 0x4A4A1A) // yellow — changed line
        }

        val lineCount = editor.document.lineCount
        for (i in newLines.indices) {
            if (i >= lineCount) break
            val isAdded = i >= prevLines.size
            val isModified = !isAdded && prevLines[i] != newLines[i]
            if (!isAdded && !isModified) continue

            val start = editor.document.getLineStartOffset(i)
            val end = editor.document.getLineEndOffset(i)
            val h = markup.addRangeHighlighter(
                start, end,
                HighlighterLayer.SELECTION - 1,
                if (isAdded) addedAttr else modifiedAttr,
                HighlighterTargetArea.LINES_IN_RANGE
            )
            h.errorStripeTooltip = TOOLTIP
        }

        val duration = FollowModeService.getInstance().highlightDurationSeconds.toLong()
        AppExecutorUtil.getAppScheduledExecutorService().schedule({
            ApplicationManager.getApplication().invokeLater {
                if (!editor.isDisposed) {
                    markup.allHighlighters
                        .filter { it.errorStripeTooltip == TOOLTIP }
                        .forEach { markup.removeHighlighter(it) }
                }
            }
        }, duration, TimeUnit.SECONDS)
    }

    companion object {
        private const val TOOLTIP = "Claude change"
    }
}
