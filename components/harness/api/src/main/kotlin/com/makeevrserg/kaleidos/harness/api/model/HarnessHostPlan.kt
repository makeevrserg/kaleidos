package com.makeevrserg.kaleidos.harness.api.model

import com.makeevrserg.kaleidos.host.api.model.DevServerKind

/**
 * The module the preview page is generated into.
 *
 * @param devServerPort port the webpack dev server is told to listen on; null for Kobweb, whose port
 * comes from `.kobweb/conf.yaml`
 * @param excludedSourcePaths entry points of the module itself, left out of the compilation because the
 * generated page brings its own `main`
 */
data class HarnessHostPlan(
    val gradlePath: String,
    val directory: String,
    val rootProjectPath: String,
    val kind: DevServerKind,
    val devServerPort: Int?,
    val excludedSourcePaths: List<String>
) {
    companion object {
        const val TITLE = "Kaleidos"
        const val WEBPACK_FILE_NAME = "kaleidos.html"
        const val WEBPACK_BUNDLE_NAME = "kaleidos.js"
        const val KOBWEB_ROUTE = "/kaleidos"
    }
}
