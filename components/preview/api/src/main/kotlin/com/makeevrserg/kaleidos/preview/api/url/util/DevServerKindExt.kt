package com.makeevrserg.kaleidos.preview.api.url.util

import com.makeevrserg.kaleidos.harness.api.util.previewPagePath
import com.makeevrserg.kaleidos.host.api.model.DevServerKind
import com.makeevrserg.kaleidos.preview.api.feature.model.PreviewFunction

internal fun DevServerKind.buildPreviewUrl(
    baseUrl: String,
    previews: List<PreviewFunction>,
    focusedFqn: String?
): String {
    val previewParameter = "preview"
    val fqnSeparator = ","
    val pathSeparator = '/'
    val joinedFqns = previews.joinToString(fqnSeparator) { preview -> preview.fqn.urlEncoded() }
    val origin = baseUrl.trimEnd(pathSeparator)
    val pageUrl = "$origin${previewPagePath()}?$previewParameter=$joinedFqns"
    if (focusedFqn == null) return pageUrl
    return "$pageUrl#${focusedFqn.urlEncoded()}"
}
