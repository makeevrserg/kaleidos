package com.makeevrserg.kaleidos.ui.browser.api

import com.makeevrserg.kaleidos.ui.browser.model.BrowserPageEvent
import kotlinx.coroutines.channels.SendChannel

internal interface BrowserPageRegistration {
    fun registerLoadHandler(events: SendChannel<BrowserPageEvent>): AutoCloseable

    fun registerTitleHandler(events: SendChannel<BrowserPageEvent>): AutoCloseable

    fun navigate(url: String?)
}
