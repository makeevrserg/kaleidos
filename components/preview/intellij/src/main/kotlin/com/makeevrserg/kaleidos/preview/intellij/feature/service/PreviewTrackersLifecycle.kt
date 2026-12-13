package com.makeevrserg.kaleidos.preview.intellij.feature.service

import com.makeevrserg.kaleidos.core.lifecycle.api.Lifecycle
import com.makeevrserg.kaleidos.preview.intellij.source.api.PreviewTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import java.util.concurrent.atomic.AtomicReference

/**
 * Runs the IDE trackers from enable to disable. Resources each tracker acquires are released by its
 * own cancellation handling, so a component needs no separate disposable for them.
 */
internal class PreviewTrackersLifecycle(
    private val scope: CoroutineScope,
    private val trackers: List<PreviewTracker>
) : Lifecycle {
    private val job = AtomicReference<Job?>(null)

    override fun onEnable() {
        job.getAndSet(
            scope.launch {
                supervisorScope {
                    trackers.forEach { tracker -> launch { tracker.track() } }
                }
            }
        )?.cancel()
    }

    override fun onDisable() {
        job.getAndSet(null)?.cancel()
    }
}
