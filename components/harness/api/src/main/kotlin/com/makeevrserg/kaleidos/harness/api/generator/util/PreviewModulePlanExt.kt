package com.makeevrserg.kaleidos.harness.api.generator.util

import com.makeevrserg.kaleidos.harness.api.generator.model.GeneratedFile
import com.makeevrserg.kaleidos.harness.api.model.PreviewModulePlan

private fun PreviewModulePlan.fqnLines(): List<String> {
    return previews.mapIndexed { index, preview ->
        val separator = if (index == previews.lastIndex) "" else ","
        "        \"${preview.fqn}\"$separator"
    }
}

private fun PreviewModulePlan.renderLines(): List<String> {
    return previews.map { preview ->
        "            \"${preview.fqn}\" -> ${preview.callFqn()}()"
    }
}

internal fun PreviewModulePlan.generatePreviewRegistry(): GeneratedFile {
    val packageName = registryPackage(gradlePath)
    val lines = buildList {
        add(GeneratedFile.HEADER)
        add("package $packageName")
        add("")
        add("import androidx.compose.runtime.Composable")
        add("")
        add("public object ${GeneratedFile.REGISTRY_CLASS} {")
        add("    public val fqns: List<String> = listOf(")
        addAll(fqnLines())
        add("    )")
        add("")
        add("    @Composable")
        add("    public fun Render(fqn: String) {")
        add("        when (fqn) {")
        addAll(renderLines())
        add("            else -> Unit")
        add("        }")
        add("    }")
        add("}")
    }
    return GeneratedFile(
        relativePath = "${GeneratedFile.KOTLIN_DIRECTORY}/${packageDirectory(packageName)}/" +
            "${GeneratedFile.REGISTRY_CLASS}.kt",
        content = lines.joinToString(separator = "\n", postfix = "\n")
    )
}
