package com.makeevrserg.kaleidos.ui.action.gui

import com.intellij.icons.AllIcons
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.makeevrserg.kaleidos.preview.api.feature.api.PreviewStore
import com.makeevrserg.kaleidos.preview.api.feature.model.renderablePreviews

internal class RestartDevServerAction(
    private val contract: PreviewStore
) : AnAction(
    "Restart Dev Server",
    "Stop the dev server of this module, whoever started it, and start it again",
    AllIcons.Actions.Restart
) {

    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT

    override fun update(e: AnActionEvent) {
        val target = contract.state.value.target
        e.presentation.isEnabled = target?.renderablePreviews?.isNotEmpty() == true
    }

    override fun actionPerformed(e: AnActionEvent) = contract.onRestartServer()
}
