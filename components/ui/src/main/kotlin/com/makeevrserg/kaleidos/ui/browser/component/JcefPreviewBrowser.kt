package com.makeevrserg.kaleidos.ui.browser.component

import com.intellij.openapi.util.Disposer
import com.intellij.ui.jcef.JBCefBrowser
import com.makeevrserg.kaleidos.preview.api.feature.model.PageLoad
import com.makeevrserg.kaleidos.ui.browser.api.PreviewBrowser
import kotlinx.coroutines.flow.Flow
import javax.swing.JComponent

internal class JcefPreviewBrowser(
    private val jbCefBrowser: JBCefBrowser,
    private val pageObserver: BrowserPageObserver
) : PreviewBrowser {
    override val component: JComponent = jbCefBrowser.component

    override val isDevToolsSupported: Boolean = true

    override fun reload() = jbCefBrowser.cefBrowser.reload()

    override fun openDevTools() = jbCefBrowser.openDevtools()

    override fun observePages(urls: Flow<String?>): Flow<PageLoad> = pageObserver.observe(urls)

    override fun dispose() = Disposer.dispose(jbCefBrowser)
}
