package com.makeevrserg.kaleidos.harness.api.generator.util

import com.makeevrserg.kaleidos.harness.api.generator.model.GeneratedFile
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan
import com.makeevrserg.kaleidos.harness.api.model.HarnessPlan
import com.makeevrserg.kaleidos.harness.api.model.PreviewModulePlan
import com.makeevrserg.kaleidos.harness.api.model.PrivatePreviewFile
import com.makeevrserg.kaleidos.harness.api.util.harnessKotlinRoot
import com.makeevrserg.kaleidos.harness.api.util.harnessResourcesRoot
import com.makeevrserg.kaleidos.host.api.model.DevServerKind

private val SCRIPT_BODY = listOf(
    "def configurePreviewServer = { project, injection ->",
    "    def kotlin = project.extensions.getByName('kotlin')",
    "    kotlin.js { target ->",
    "        target.browser { browser ->",
    "            browser.commonWebpackConfig { config ->",
    "                config.outputFileName = injection.outputFileName",
    "                def devServer = config.devServer",
    "                if (devServer == null) {",
    "                    devServer = config.getClass().getClassLoader()",
    "                        .loadClass('org.jetbrains.kotlin.gradle.targets.js.webpack." +
        "KotlinWebpackConfig\$DevServer')",
    "                        .getDeclaredConstructor().newInstance()",
    "                    config.devServer = devServer",
    "                }",
    "                devServer.port = injection.devServerPort",
    "                devServer.open = false",
    "            }",
    "        }",
    "    }",
    "}",
    "",
    "def injectPreviewSources = { project, injection, sourceSetName ->",
    "    def kotlin = project.extensions.getByName('kotlin')",
    "    if (injection.devServerPort != null) {",
    "        kotlin.js { target -> target.binaries.executable() }",
    "        // Applied after the build script of the module: the last webpack configuration wins,",
    "        // and the page has to be served under the name and on the port the plugin expects.",
    "        project.afterEvaluate { evaluated -> configurePreviewServer(evaluated, injection) }",
    "    }",
    "    kotlin.sourceSets.configureEach { sourceSet ->",
    "        injection.excludedSourcePaths.each { pattern -> sourceSet.kotlin.exclude(pattern) }",
    "        if (sourceSet.name != sourceSetName) return",
    "        sourceSet.kotlin.srcDir(injection.kotlinSrcDir)",
    "        if (injection.resourcesSrcDir != null) sourceSet.resources.srcDir(injection.resourcesSrcDir)",
    "        if (project.path == previewHostPath) {",
    "            previewInjections.keySet().findAll { path -> path != previewHostPath }.each { path ->",
    "                project.dependencies.add(",
    "                    sourceSet.implementationConfigurationName, project.dependencies.project(path: path)",
    "                )",
    "            }",
    "        }",
    "    }",
    "}",
    "",
    "gradle.beforeProject { project ->",
    "    def injection = previewInjections[project.path]",
    "    if (injection == null) return",
    "    project.pluginManager.withPlugin('org.jetbrains.kotlin.multiplatform') {",
    "        injectPreviewSources(project, injection, 'jsMain')",
    "    }",
    "    project.pluginManager.withPlugin('org.jetbrains.kotlin.js') {",
    "        injectPreviewSources(project, injection, 'main')",
    "    }",
    "}"
)

private fun groovyString(value: String): String {
    val escaped = value.replace("\\", "\\\\").replace("'", "\\'")
    return "'$escaped'"
}

private fun groovyStringList(values: List<String>): String {
    return values.joinToString(
        prefix = "[",
        postfix = "]",
        transform = ::groovyString
    )
}

private fun injectionEntry(
    gradlePath: String,
    kotlinDirectory: String,
    resourcesDirectory: String?,
    devServerPort: Int?,
    excludedSourcePaths: List<String>
): List<String> {
    return buildList {
        add("    ${groovyString(gradlePath)}: [")
        add("        kotlinSrcDir: ${groovyString(kotlinDirectory)},")
        add("        resourcesSrcDir: ${resourcesDirectory?.let(::groovyString) ?: "null"},")
        add("        devServerPort: ${devServerPort ?: "null"},")
        add("        outputFileName: ${groovyString(HarnessHostPlan.WEBPACK_BUNDLE_NAME)},")
        add("        excludedSourcePaths: ${groovyStringList(excludedSourcePaths)}")
        add("    ],")
    }
}

private fun List<String>.withoutTrailingComma(): List<String> {
    val mapEntryEnd = "],"
    val mapEntrySeparator = ","
    val lastEntryIndex = indexOfLast { line -> line.endsWith(mapEntryEnd) }
    if (lastEntryIndex < 0) return this
    return mapIndexed { index, line ->
        if (index == lastEntryIndex) line.removeSuffix(mapEntrySeparator) else line
    }
}

private fun PreviewModulePlan.privatePreviewSourcePaths(): List<String> {
    return privatePreviewFiles.map(PrivatePreviewFile::sourcePath)
}

private fun HarnessPlan.injections(): List<String> {
    val hostDirectory = host.directory
    val isWebpack = host.kind == DevServerKind.WEBPACK
    val registryOnlyModules = modules.filterNot { module -> module.directory == hostDirectory }
    val hostPrivatePreviewSourcePaths = modules
        .filter { module -> module.directory == hostDirectory }
        .flatMap(PreviewModulePlan::privatePreviewSourcePaths)
    return buildList {
        add("def previewInjections = [")
        registryOnlyModules.forEach { module ->
            addAll(
                injectionEntry(
                    gradlePath = module.gradlePath,
                    kotlinDirectory = harnessKotlinRoot(module.directory).toString(),
                    resourcesDirectory = null,
                    devServerPort = null,
                    excludedSourcePaths = module.privatePreviewSourcePaths()
                )
            )
        }
        addAll(
            injectionEntry(
                gradlePath = host.gradlePath,
                kotlinDirectory = harnessKotlinRoot(hostDirectory).toString(),
                resourcesDirectory = harnessResourcesRoot(hostDirectory).toString().takeIf { isWebpack },
                devServerPort = host.devServerPort,
                excludedSourcePaths = host.excludedSourcePaths + hostPrivatePreviewSourcePaths
            )
        )
        add("]")
    }.withoutTrailingComma()
}

internal fun HarnessPlan.generatePreviewInitScript(): GeneratedFile {
    val lines = buildList {
        add(GeneratedFile.HEADER)
        add("")
        add("def previewHostPath = ${groovyString(host.gradlePath)}")
        add("")
        addAll(injections())
        add("")
        addAll(SCRIPT_BODY)
    }
    return GeneratedFile(
        relativePath = GeneratedFile.INIT_SCRIPT_NAME,
        content = lines.joinToString(separator = "\n", postfix = "\n")
    )
}
