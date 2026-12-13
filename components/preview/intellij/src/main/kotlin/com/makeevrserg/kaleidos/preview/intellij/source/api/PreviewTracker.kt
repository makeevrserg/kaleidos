package com.makeevrserg.kaleidos.preview.intellij.source.api

/** Observes an IDE signal and feeds updates to the preview store until cancelled. */
interface PreviewTracker {
    suspend fun track()
}
