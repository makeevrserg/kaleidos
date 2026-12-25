package com.makeevrserg.kaleidos.ui.browser.component

import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan
import com.makeevrserg.kaleidos.preview.api.feature.model.PageLoad
import com.makeevrserg.kaleidos.ui.browser.api.BrowserPageRegistration
import com.makeevrserg.kaleidos.ui.browser.model.BrowserPageEvent
import com.makeevrserg.kaleidos.ui.browser.util.isObservedPageEvent
import com.makeevrserg.kaleidos.ui.browser.util.toPageFailureOrNull
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

internal class BrowserPageObserver(
    private val registration: BrowserPageRegistration,
    private val identificationTimeout: Duration
) {
    private fun ProducerScope<PageLoad>.identifyPage(
        title: MutableStateFlow<String?>,
        generation: Long,
        events: Channel<BrowserPageEvent>
    ): Job {
        return launch(start = CoroutineStart.UNDISPATCHED) {
            val identified = withTimeoutOrNull(identificationTimeout) {
                title.first { current -> current == HarnessHostPlan.TITLE }
            }
            val result = if (identified == null) PageLoad.Foreign else PageLoad.Succeeded
            events.send(BrowserPageEvent.Identified(generation, result))
        }
    }

    private suspend fun ProducerScope<PageLoad>.observePageEvents(events: Channel<BrowserPageEvent>) {
        val title = MutableStateFlow<String?>(null)
        var identification: Job? = null
        var generation = 0L
        var isPageActive = false
        events.consumeEach { event ->
            if (!event.isObservedPageEvent(isPageActive)) return@consumeEach
            if (event !is BrowserPageEvent.TitleChanged && event !is BrowserPageEvent.Identified) {
                identification?.cancel()
                generation++
            }
            when (event) {
                is BrowserPageEvent.TitleChanged -> title.value = event.title
                is BrowserPageEvent.Identified -> if (event.generation == generation) send(event.result)
                is BrowserPageEvent.Navigate -> {
                    isPageActive = event.url != null
                    title.value = null
                    registration.navigate(event.url)
                }
                is BrowserPageEvent.Started -> title.value = null
                is BrowserPageEvent.Completion -> {
                    val failure = event.toPageFailureOrNull()
                    if (failure != null) {
                        send(failure)
                    } else {
                        identification = identifyPage(
                            title,
                            generation,
                            events
                        )
                    }
                }
            }
        }
    }

    /**
     * Registers both native handlers before the first URL, then owns their lifetime and page identification.
     * The hooks run synchronously inside the collection; partial registration removes the first handler.
     * One coroutine owns event ordering, with generations rejecting queued results of cancelled checks.
     * Native title callbacks carry no navigation ID, so the caller owns one collection per browser.
     */
    fun observe(urls: Flow<String?>): Flow<PageLoad> {
        return callbackFlow {
            val events = Channel<BrowserPageEvent>(Channel.UNLIMITED)
            val loadRegistration = try {
                registration.registerLoadHandler(events)
            } catch (t: Exception) {
                events.close()
                throw t
            }
            val titleRegistration = try {
                registration.registerTitleHandler(events)
            } catch (t: Exception) {
                events.close()
                loadRegistration.close()
                throw t
            }
            launch {
                observePageEvents(events)
            }
            launch {
                urls.collect { url -> events.trySend(BrowserPageEvent.Navigate(url)) }
            }
            awaitClose {
                events.close()
                try {
                    titleRegistration.close()
                } finally {
                    loadRegistration.close()
                }
            }
        }.buffer(Channel.UNLIMITED)
    }
}
