package com.claudefollow

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.wm.WindowManager

class ToggleFollowModeAction : AnAction() {

    override fun actionPerformed(e: AnActionEvent) {
        val service = FollowModeService.getInstance()
        service.isEnabled = !service.isEnabled

        val project = e.project ?: return
        WindowManager.getInstance()
            .getStatusBar(project)
            ?.updateWidget(ClaudeFollowStatusWidget.WIDGET_ID)
    }

    override fun update(e: AnActionEvent) {
        val enabled = FollowModeService.getInstance().isEnabled
        e.presentation.text = if (enabled) "Disable Claude Follow" else "Enable Claude Follow"
        e.presentation.description = "Toggle following Claude Code file changes in real-time"
    }

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
}
