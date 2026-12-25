package com.makeevrserg.kaleidos.harness.api.generator.util

import com.makeevrserg.kaleidos.harness.api.generator.model.GeneratedFile
import com.makeevrserg.kaleidos.harness.api.model.HarnessPreview

private fun moduleSegment(gradlePath: String): String {
    val modulePrefix = "m"
    val sanitized = gradlePath.map { character -> if (character.isLetterOrDigit()) character.lowercaseChar() else '_' }
    return modulePrefix + sanitized.joinToString(separator = "")
}

private fun identifier(value: String): String {
    return value.map { character -> if (character.isLetterOrDigit()) character else '_' }
        .joinToString(separator = "")
}

internal fun HarnessPreview.functionName(): String = fqn.substringAfterLast(HarnessPreview.FQN_SEPARATOR)

internal fun HarnessPreview.privatePreviewWrapperName(): String {
    val kotlinExtension = ".kt"
    val wrapperPrefix = "KaleidosPreview_"
    val file = identifier(sourcePath.removeSuffix(kotlinExtension))
    return "$wrapperPrefix${file}_${functionName()}"
}

internal fun HarnessPreview.callFqn(): String {
    if (!isPrivate) return fqn
    val packageName = fqn.substringBeforeLast(HarnessPreview.FQN_SEPARATOR, missingDelimiterValue = "")
    val wrapperName = privatePreviewWrapperName()
    if (packageName.isEmpty()) return wrapperName
    return "$packageName${HarnessPreview.FQN_SEPARATOR}$wrapperName"
}

internal fun privatePreviewFileCopyPath(sourcePath: String): String {
    val privatePreviewFilesDirectory = "kaleidos/sources"
    return "${GeneratedFile.KOTLIN_DIRECTORY}/$privatePreviewFilesDirectory/$sourcePath"
}

internal fun registryPackage(gradlePath: String): String = "${GeneratedFile.PAGE_PACKAGE}.${moduleSegment(gradlePath)}"

internal fun registryFqn(gradlePath: String): String {
    return "${registryPackage(gradlePath)}.${GeneratedFile.REGISTRY_CLASS}"
}

internal fun packageDirectory(packageName: String): String = packageName.replace('.', '/')
