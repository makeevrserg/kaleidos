package com.makeevrserg.kaleidos.preview.intellij.source.service

import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileContentChangeEvent
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.makeevrserg.kaleidos.core.di.ProjectDependencies
import com.makeevrserg.kaleidos.preview.api.feature.api.PreviewStore
import com.makeevrserg.kaleidos.preview.intellij.source.api.PreviewTracker
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

internal class SourceSaveTracker(
    private val projectDependencies: ProjectDependencies,
    private val contract: PreviewStore
) : PreviewTracker {
    private fun isProjectKotlinSourceSave(event: VFileContentChangeEvent): Boolean {
        return event.file.extension == KOTLIN_EXTENSION && projectDependencies.fileIndex.isInContent(event.file)
    }

    override suspend fun track() {
        callbackFlow {
            val listener = object : BulkFileListener {
                override fun after(events: List<VFileEvent>) {
                    if (events.filterIsInstance<VFileContentChangeEvent>().any(::isProjectKotlinSourceSave)) {
                        trySend(Unit)
                    }
                }
            }
            val connection = projectDependencies.messageBus.connect()
            connection.subscribe(VirtualFileManager.VFS_CHANGES, listener)
            awaitClose { connection.disconnect() }
        }.collect { contract.onSourcesSaved() }
    }

    private companion object {
        const val KOTLIN_EXTENSION = "kt"
    }
}
