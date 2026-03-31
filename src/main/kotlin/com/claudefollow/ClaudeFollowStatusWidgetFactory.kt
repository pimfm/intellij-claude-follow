package com.claudefollow

import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.StatusBar
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import com.intellij.util.Consumer
import java.awt.Component
import java.awt.event.MouseEvent

class ClaudeFollowStatusWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = ClaudeFollowStatusWidget.WIDGET_ID
    override fun getDisplayName(): String = "Claude Follow"
    override fun isAvailable(project: Project): Boolean = true
    override fun createWidget(project: Project): StatusBarWidget = ClaudeFollowStatusWidget(project)
    override fun disposeWidget(widget: StatusBarWidget) = Disposer.dispose(widget)
    override fun canBeEnabledOn(statusBar: StatusBar): Boolean = true
}

class ClaudeFollowStatusWidget(private val project: Project) :
    StatusBarWidget, StatusBarWidget.TextPresentation {

    private var statusBar: StatusBar? = null

    override fun ID(): String = WIDGET_ID

    override fun getPresentation(): StatusBarWidget.WidgetPresentation = this

    override fun install(statusBar: StatusBar) {
        this.statusBar = statusBar
    }

    override fun dispose() {
        statusBar = null
    }

    override fun getText(): String {
        return if (FollowModeService.getInstance().isEnabled) "● Claude Follow" else "○ Claude Follow"
    }

    override fun getTooltipText(): String = "Claude Follow mode — click to toggle (Ctrl+Alt+Shift+F)"

    override fun getClickConsumer(): Consumer<MouseEvent> = Consumer {
        val service = FollowModeService.getInstance()
        service.isEnabled = !service.isEnabled
        statusBar?.updateWidget(ID())
    }

    override fun getAlignment(): Float = Component.CENTER_ALIGNMENT

    companion object {
        const val WIDGET_ID = "ClaudeFollowWidget"
    }
}
