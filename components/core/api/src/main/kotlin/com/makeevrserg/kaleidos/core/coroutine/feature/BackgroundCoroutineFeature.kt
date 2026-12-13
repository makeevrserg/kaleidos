package com.makeevrserg.kaleidos.core.coroutine.feature

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlin.coroutines.CoroutineContext

/**
 * Inherits the dispatcher of the service scope, which IntelliJ backs by `Dispatchers.Default`.
 * Use for PSI scanning and other work that must stay off the event dispatch thread.
 */
internal class BackgroundCoroutineFeature(
    parentScope: CoroutineScope
) : CoroutineFeature {
    override val coroutineContext: CoroutineContext = parentScope.coroutineContext
        .plus(SupervisorJob(parentScope.coroutineContext[Job]))
}
