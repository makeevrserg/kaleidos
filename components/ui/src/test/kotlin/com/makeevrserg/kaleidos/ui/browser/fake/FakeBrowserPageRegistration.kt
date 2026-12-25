package com.makeevrserg.kaleidos.ui.browser.fake

import com.makeevrserg.kaleidos.ui.browser.api.BrowserPageRegistration
import com.makeevrserg.kaleidos.ui.browser.model.BrowserPageEvent
import kotlinx.coroutines.channels.SendChannel

/** Scripts only the native boundary; production code owns observation, navigation ordering and cleanup. */
internal class FakeBrowserPageRegistration : BrowserPageRegistration {
    val calls = mutableListOf<String>()

    val navigatedUrls = mutableListOf<String?>()

    var navigationEvents: List<BrowserPageEvent> = emptyList()

    var titleRegistrationFailure: Exception? = null

    var loadRegistrationFailure: Exception? = null

    var navigationFailure: Exception? = null

    var events: SendChannel<BrowserPageEvent>? = null
        private set

    override fun registerLoadHandler(events: SendChannel<BrowserPageEvent>): AutoCloseable {
        loadRegistrationFailure?.let { t -> throw t }
        calls.add("register-load")
        this.events = events
        return AutoCloseable { calls.add("remove-load") }
    }

    override fun registerTitleHandler(events: SendChannel<BrowserPageEvent>): AutoCloseable {
        titleRegistrationFailure?.let { t -> throw t }
        calls.add("register-title")
        check(events === this.events)
        return AutoCloseable { calls.add("remove-title") }
    }

    override fun navigate(url: String?) {
        navigationFailure?.let { t -> throw t }
        calls.add("navigate")
        navigatedUrls.add(url)
        navigationEvents.forEach(::emit)
    }

    fun emit(event: BrowserPageEvent) {
        checkNotNull(events).trySend(event).getOrThrow()
    }
}
