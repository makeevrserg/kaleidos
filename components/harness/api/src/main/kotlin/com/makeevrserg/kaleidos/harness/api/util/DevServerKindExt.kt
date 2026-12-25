package com.makeevrserg.kaleidos.harness.api.util

import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan
import com.makeevrserg.kaleidos.host.api.model.DevServerKind

fun DevServerKind.previewPagePath(): String {
    return when (this) {
        DevServerKind.KOBWEB -> HarnessHostPlan.KOBWEB_ROUTE
        DevServerKind.WEBPACK -> "/${HarnessHostPlan.WEBPACK_FILE_NAME}"
    }
}
