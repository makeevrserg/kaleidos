package com.makeevrserg.kaleidos.server.intellij.gradle

import com.intellij.execution.ExecutionManager
import com.intellij.execution.executors.DefaultRunExecutor
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.ui.RunContentDescriptor
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.externalSystem.model.execution.ExternalSystemTaskExecutionSettings
import com.intellij.openapi.externalSystem.service.execution.ProgressExecutionMode
import com.intellij.openapi.externalSystem.task.TaskCallback
import com.intellij.openapi.externalSystem.util.ExternalSystemUtil
import com.intellij.openapi.util.Disposer
import com.makeevrserg.kaleidos.core.di.ProjectDependencies
import com.makeevrserg.kaleidos.server.api.api.GradleTaskRunner
import com.makeevrserg.kaleidos.server.api.model.DevServerLaunchConfig
import com.makeevrserg.kaleidos.server.api.model.GradleRunEvent
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.jetbrains.plugins.gradle.util.GradleConstants
import kotlin.coroutines.CoroutineContext

/**
 * Launches Gradle tasks as regular runs so their output lands in the Run tool window, exactly like
 * the Compose Desktop preview does.
 *
 * @param mainContext run descriptors and `ExternalSystemUtil.runTask` require the event dispatch thread
 * @param backgroundContext destroying an external system process cancels the Gradle task synchronously,
 * which the platform forbids on the event dispatch thread
 */
internal class ExternalSystemGradleTaskRunner(
    private val projectDependencies: ProjectDependencies,
    private val mainContext: CoroutineContext,
    private val backgroundContext: CoroutineContext
) : GradleTaskRunner {

    /** The outcome ends the flow: nothing is reported after the task has finished. */
    private fun ProducerScope<GradleRunEvent>.createTaskCallback(executionName: String): TaskCallback {
        return object : TaskCallback {
            override fun onSuccess() {
                LOG.info("Run '$executionName' finished successfully")
                trySend(GradleRunEvent.Exited(isSuccess = true))
                close()
            }

            override fun onFailure() {
                LOG.info("Run '$executionName' failed or was terminated")
                trySend(GradleRunEvent.Exited(isSuccess = false))
                close()
            }
        }
    }

    /**
     * The process handler of a run only exists once the platform has started it, so the output is
     * captured through the execution topic. Subscription and listener are released together when the
     * flow ends, whether the run finished, the collector left or `runTask` failed.
     */
    override fun run(config: DevServerLaunchConfig, executionName: String): Flow<GradleRunEvent> {
        return callbackFlow {
            val forwarder = RunOutputForwarder(executionName) { text -> trySend(GradleRunEvent.Output(text)) }
            val subscription = Disposer.newDisposable("Kaleidos run output")
            try {
                projectDependencies.messageBus.connect(subscription)
                    .subscribe(ExecutionManager.EXECUTION_TOPIC, forwarder)
                val settings = ExternalSystemTaskExecutionSettings().apply {
                    externalProjectPath = config.rootProjectPath
                    taskNames = listOf(config.qualifiedTaskName)
                    scriptParameters = config.scriptParameters
                    externalSystemIdString = GradleConstants.SYSTEM_ID.id
                    this.executionName = executionName
                }
                withContext(mainContext) {
                    ExternalSystemUtil.runTask(
                        settings,
                        DefaultRunExecutor.EXECUTOR_ID,
                        projectDependencies.project,
                        GradleConstants.SYSTEM_ID,
                        createTaskCallback(executionName),
                        ProgressExecutionMode.IN_BACKGROUND_ASYNC,
                        false
                    )
                }
                trySend(GradleRunEvent.Started)
                awaitClose()
            } finally {
                Disposer.dispose(subscription)
                forwarder.detach()
            }
        }
    }

    /** A closing project has no runs left: the platform destroyed them before disposing the project. */
    override suspend fun stop(executionName: String) {
        if (projectDependencies.project.isDisposed) {
            LOG.info("Not stopping '$executionName': the project is disposed and its runs are already gone")
            return
        }
        val handlers = withContext(mainContext) {
            projectDependencies.runContentManager.allDescriptors
                .filter { descriptor -> descriptor.displayName?.contains(executionName) == true }
                .mapNotNull(RunContentDescriptor::getProcessHandler)
                .filterNot(ProcessHandler::isProcessTerminated)
        }
        LOG.info("Stopping '$executionName': ${handlers.size} running process(es)")
        withContext(backgroundContext) {
            handlers.forEach(ProcessHandler::destroyProcess)
        }
    }

    private companion object {
        val LOG = Logger.getInstance(ExternalSystemGradleTaskRunner::class.java)
    }
}
