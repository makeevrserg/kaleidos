@file:Suppress("FunctionNaming")

package com.makeevrserg.kaleidos.harness.api.generator.util

import com.makeevrserg.kaleidos.harness.api.model.HarnessFixtures.preview
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan.Companion.KOBWEB_ROUTE
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan.Companion.TITLE
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan.Companion.WEBPACK_BUNDLE_NAME
import com.makeevrserg.kaleidos.harness.api.model.HarnessHostPlan.Companion.WEBPACK_FILE_NAME
import com.makeevrserg.kaleidos.harness.api.model.HarnessPlan
import com.makeevrserg.kaleidos.harness.api.model.PreviewModulePlan
import com.makeevrserg.kaleidos.host.api.model.DevServerKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PreviewPageTest {

    private val uiModule = PreviewModulePlan(
        gradlePath = ":components:ui",
        directory = "/project/components/ui",
        previews = listOf(preview("com.example.CardPreview")),
        privatePreviewFiles = emptyList()
    )

    private fun plan(kind: DevServerKind, modules: List<PreviewModulePlan> = listOf(uiModule)): HarnessPlan {
        return HarnessPlan(
            host = HarnessHostPlan(
                gradlePath = ":instances:web-app",
                directory = "/project/instances/web-app",
                rootProjectPath = "/project",
                kind = kind,
                devServerPort = if (kind == DevServerKind.WEBPACK) 8301 else null,
                excludedSourcePaths = emptyList()
            ),
            modules = modules
        )
    }

    private fun fileNames(kind: DevServerKind): List<String> {
        return plan(kind).generatePreviewPage().map { file -> file.relativePath.substringAfterLast('/') }
    }

    private fun pageContent(kind: DevServerKind, modules: List<PreviewModulePlan> = listOf(uiModule)): String {
        return plan(kind, modules)
            .generatePreviewPage()
            .first { file -> file.relativePath.endsWith("PreviewPage.kt") }
            .content
    }

    @Test
    fun GIVEN_webpack_host_WHEN_create_THEN_the_page_comes_with_an_entry_point_and_a_document() {
        assertEquals(
            listOf(
                "PreviewPage.kt",
                "PreviewMain.kt",
                WEBPACK_FILE_NAME
            ),
            fileNames(DevServerKind.WEBPACK)
        )
    }

    @Test
    fun GIVEN_kobweb_host_WHEN_create_THEN_the_page_is_reached_through_a_route() {
        assertEquals(listOf("PreviewPage.kt", "KaleidosRoute.kt"), fileNames(DevServerKind.KOBWEB))

        val route = plan(DevServerKind.KOBWEB)
            .generatePreviewPage()
            .first { file -> file.relativePath.endsWith("KaleidosRoute.kt") }

        assertTrue(route.content.contains("@Page(\"${KOBWEB_ROUTE}\")"), route.content)
    }

    @Test
    fun GIVEN_webpack_host_WHEN_create_THEN_the_document_loads_the_bundle_of_the_preview() {
        val document = plan(DevServerKind.WEBPACK)
            .generatePreviewPage()
            .first { file -> file.relativePath.endsWith(WEBPACK_FILE_NAME) }

        assertEquals("resources/${WEBPACK_FILE_NAME}", document.relativePath)
        assertTrue(document.content.contains("<script src=\"${WEBPACK_BUNDLE_NAME}\">"), document.content)
    }

    @Test
    fun GIVEN_modules_with_previews_WHEN_create_THEN_the_page_asks_every_registry() {
        val content = pageContent(DevServerKind.KOBWEB)

        assertTrue(
            content.contains("    if (fqn in kaleidos.generated.m_components_ui.PreviewRegistry.fqns) {"),
            content
        )
        assertTrue(content.contains("    kaleidos.generated.m_components_ui.PreviewRegistry.fqns"), content)
    }

    /**
     * A single page application answers every path with the shell of the real site, so the IDE can only
     * tell the generated page from it by the title the page gives the document.
     */
    @Test
    fun GIVEN_any_host_WHEN_create_THEN_the_page_names_itself_in_the_document_title() {
        DevServerKind.entries.forEach { kind ->
            assertTrue(pageContent(kind).contains("document.title = PAGE_TITLE"))
            assertTrue(pageContent(kind).contains("\"${TITLE}\""))
        }
    }

    @Test
    fun GIVEN_any_host_WHEN_create_THEN_every_preview_is_a_card_with_room_around_it() {
        val page = pageContent(DevServerKind.KOBWEB)

        assertTrue(page.contains("""property("margin", "16px")"""))
        assertTrue(page.contains("""property("padding", "16px")"""))
        assertTrue(page.contains("""property("border-radius", "8px")"""))
    }

    @Test
    fun GIVEN_no_previews_at_all_WHEN_create_THEN_the_page_still_compiles() {
        val content = pageContent(DevServerKind.KOBWEB, modules = emptyList())

        assertTrue(content.contains("private val allPreviewFqns: List<String> = emptyList()"), content)
    }
}
