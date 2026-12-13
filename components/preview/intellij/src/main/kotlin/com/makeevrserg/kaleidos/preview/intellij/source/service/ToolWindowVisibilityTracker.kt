package com.makeevrserg.kaleidos.preview.intellij.source.service

import com.intellij.openapi.util.Disposer
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.openapi.wm.ex.ToolWindowManagerListener
import com.makeevrserg.kaleidos.core.di.ProjectDependencies
import com.makeevrserg.kaleidos.preview.api.feature.api.PreviewStore
import com.makeevrserg.kaleidos.preview.intellij.source.api.PreviewTracker
import com.makeevrserg.kaleidos.preview.intellij.toolwindow.model.PreviewToolWindowIds
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext

/**
 * Reports whether the preview tool window is visible, so nothing is rendered and no dev server is
 * started while the user cannot see the result.
 *
 * @param mainContext [com.makeevrserg.kaleidos.core.coroutine.model.PreviewDispatchers.main]; the tool
 * window state is read on the event dispatch thread
 */
internal class ToolWindowVisibilityTracker(
    private val projectDependencies: ProjectDependencies,
    private val contract: PreviewStore,
    private val mainContext: CoroutineContext
) : PreviewTracker {
    private fun isPreviewToolWindowVisible(): Boolean {
        return projectDependencies.toolWindowManager.getToolWindow(PreviewToolWindowIds.ID)?.isVisible == true
    }

    /** Reports visibility until cancelled. */
    override suspend fun track() {
        callbackFlow {
            val listener = object : ToolWindowManagerListener {
                override fun stateChanged(toolWindowManager: ToolWindowManager) {
                    trySend(isPreviewToolWindowVisible())
                }
            }
            val subscription = Disposer.newDisposable("Kaleidos tool window visibility")
            withContext(mainContext) {
                projectDependencies.messageBus.connect(subscription)
                    .subscribe(ToolWindowManagerListener.TOPIC, listener)
                trySend(isPreviewToolWindowVisible())
            }
            awaitClose { Disposer.dispose(subscription) }
        }.collect(contract::onToolWindowVisibilityChanged)
    }
}
