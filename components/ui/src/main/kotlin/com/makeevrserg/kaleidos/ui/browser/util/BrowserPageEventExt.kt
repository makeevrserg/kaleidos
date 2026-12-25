package com.makeevrserg.kaleidos.ui.browser.util

import com.makeevrserg.kaleidos.preview.api.feature.model.PageLoad
import com.makeevrserg.kaleidos.ui.browser.model.BrowserPageEvent

internal fun BrowserPageEvent.isObservedPageEvent(isPageActive: Boolean): Boolean {
    val httpScheme = "http"
    val noStatus = 0
    if (!isPageActive && this !is BrowserPageEvent.Navigate) return false
    return when (this) {
        is BrowserPageEvent.Started -> isMain
        is BrowserPageEvent.Failed -> isMain && !isAborted
        is BrowserPageEvent.Finished -> isMain && url.orEmpty().startsWith(httpScheme) && status != noStatus
        else -> true
    }
}

internal fun BrowserPageEvent.Completion.toPageFailureOrNull(): PageLoad.Failed? {
    return when (this) {
        is BrowserPageEvent.Failed -> PageLoad.Failed(errorText?.takeIf(String::isNotBlank) ?: errorCode)
        is BrowserPageEvent.Finished -> if (status >= BrowserPageEvent.Finished.FIRST_ERROR_STATUS) {
            PageLoad.Failed("The dev server answered HTTP $status")
        } else {
            null
        }
    }
}
