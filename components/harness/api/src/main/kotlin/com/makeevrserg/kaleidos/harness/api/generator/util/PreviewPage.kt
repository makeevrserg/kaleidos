package com.makeevrserg.kaleidos.harness.api.generator.util

import com.makeevrserg.kaleidos.harness.api.generator.model.GeneratedFile
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan
import com.makeevrserg.kaleidos.harness.api.model.HarnessPlan
import com.makeevrserg.kaleidos.host.api.model.DevServerKind

private fun kotlinFile(fileName: String, lines: List<String>): GeneratedFile {
    val directory = packageDirectory(GeneratedFile.PAGE_PACKAGE)
    return GeneratedFile(
        relativePath = "${GeneratedFile.KOTLIN_DIRECTORY}/$directory/$fileName",
        content = lines.joinToString(separator = "\n", postfix = "\n")
    )
}

private fun webpackEntryPointFile(): GeneratedFile {
    val entryPointFileName = "PreviewMain.kt"
    val lines = listOf(
        GeneratedFile.HEADER,
        "package ${GeneratedFile.PAGE_PACKAGE}",
        "",
        "import org.jetbrains.compose.web.renderComposable",
        "",
        "private const val ROOT_ELEMENT_ID = \"root\"",
        "",
        "public fun main() {",
        "    renderComposable(rootElementId = ROOT_ELEMENT_ID) {",
        "        PreviewPage()",
        "    }",
        "}"
    )
    return kotlinFile(entryPointFileName, lines)
}

private fun kobwebRouteFile(): GeneratedFile {
    val routeFileName = "KaleidosRoute.kt"
    val lines = listOf(
        GeneratedFile.HEADER,
        "package ${GeneratedFile.PAGE_PACKAGE}",
        "",
        "import androidx.compose.runtime.Composable",
        "import com.varabyte.kobweb.core.Page",
        "",
        "@Page(\"${HarnessHostPlan.KOBWEB_ROUTE}\")",
        "@Composable",
        "public fun KaleidosRoute() {",
        "    PreviewPage()",
        "}"
    )
    return kotlinFile(routeFileName, lines)
}

private fun webpackDocumentFile(): GeneratedFile {
    val lines = listOf(
        "<!DOCTYPE html>",
        "<html lang=\"en\">",
        "<head>",
        "    <meta charset=\"utf-8\">",
        "    <title>${HarnessHostPlan.TITLE}</title>",
        "    <style>body { margin: 0; }</style>",
        "</head>",
        "<body>",
        "<div id=\"root\"></div>",
        "<script src=\"${HarnessHostPlan.WEBPACK_BUNDLE_NAME}\"></script>",
        "</body>",
        "</html>"
    )
    return GeneratedFile(
        relativePath = "${GeneratedFile.RESOURCES_DIRECTORY}/${HarnessHostPlan.WEBPACK_FILE_NAME}",
        content = lines.joinToString(separator = "\n", postfix = "\n")
    )
}

@Suppress("StringShouldBeRawString")
internal fun HarnessPlan.generatePreviewPage(): List<GeneratedFile> {
    val pageFileName = "PreviewPage.kt"
    val page = kotlinFile(pageFileName, generatePreviewPageSource())
    return when (host.kind) {
        DevServerKind.KOBWEB -> listOf(page, kobwebRouteFile())
        DevServerKind.WEBPACK -> listOf(
            page,
            webpackEntryPointFile(),
            webpackDocumentFile()
        )
    }
}
