package com.makeevrserg.kaleidos.host.intellij.gradle

import com.intellij.openapi.application.readAction
import com.makeevrserg.kaleidos.host.api.api.PreviewHostLocator
import com.makeevrserg.kaleidos.host.api.api.PreviewProjectStructureReader
import com.makeevrserg.kaleidos.host.api.model.PreviewHostResolution
import com.makeevrserg.kaleidos.host.api.usecase.SelectPreviewHostUseCase
import kotlinx.coroutines.withContext
import java.nio.file.Path
import kotlin.coroutines.CoroutineContext

/**
 * Answers from the module model of the IDE as recorded by the last Gradle sync.
 *
 * @param backgroundContext module model access takes a read action, which must not be requested
 * from the event dispatch thread
 */
internal class IntellijPreviewHostLocator(
    private val structureReader: PreviewProjectStructureReader,
    private val graphReader: ModuleDependencyGraphReader,
    private val selector: SelectPreviewHostUseCase,
    private val backgroundContext: CoroutineContext
) : PreviewHostLocator {

    override suspend fun locate(filePath: String): PreviewHostResolution {
        val structure = structureReader.read()
        val fileModuleDirectory = withContext(backgroundContext) {
            readAction { graphReader.moduleDirectoryOf(filePath) }
        }
        if (fileModuleDirectory == null) {
            val reason = if (!structure.isImported) {
                SelectPreviewHostUseCase.GRADLE_NOT_IMPORTED
            } else {
                "${Path.of(filePath).fileName} is not part of a Gradle module"
            }
            return PreviewHostResolution.NotFound(reason)
        }
        return selector.invoke(fileModuleDirectory, structure)
    }
}
