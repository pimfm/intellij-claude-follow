package com.claudefollow

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.panel

class ClaudeFollowConfigurable : BoundConfigurable("Claude Follow") {

    private val service = FollowModeService.getInstance()

    override fun createPanel(): DialogPanel = panel {
        row {
            checkBox("Enable follow mode on startup")
                .bindSelected(service::isEnabled)
        }
        row("Highlight duration (seconds):") {
            spinner(1..60)
                .bindIntValue(service::highlightDurationSeconds)
        }
    }
}
