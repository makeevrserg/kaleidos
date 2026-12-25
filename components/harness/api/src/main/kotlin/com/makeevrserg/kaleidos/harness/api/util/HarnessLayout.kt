package com.makeevrserg.kaleidos.harness.api.util

import com.makeevrserg.kaleidos.harness.api.generator.model.GeneratedFile
import java.nio.file.Path

internal fun harnessRoot(moduleDirectory: String): Path {
    val buildDirectory = "build"
    val generatedDirectory = "kaleidos"
    return Path.of(
        moduleDirectory,
        buildDirectory,
        generatedDirectory
    )
}

internal fun harnessKotlinRoot(moduleDirectory: String): Path {
    return harnessRoot(moduleDirectory).resolve(GeneratedFile.KOTLIN_DIRECTORY)
}

internal fun harnessResourcesRoot(moduleDirectory: String): Path {
    return harnessRoot(moduleDirectory).resolve(GeneratedFile.RESOURCES_DIRECTORY)
}

internal fun harnessInitScript(hostDirectory: String): Path {
    return harnessRoot(hostDirectory).resolve(GeneratedFile.INIT_SCRIPT_NAME)
}
