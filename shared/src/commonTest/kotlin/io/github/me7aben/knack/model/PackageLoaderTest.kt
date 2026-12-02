package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PackageLoaderTest {
    private val json = Json

    private fun encode(procedure: Procedure) = json.encodeToString(Procedure.serializer(), procedure)

    private val withImages =
        Fixtures.procedure(
            listOf(
                Fixtures.tapZone.copy(image = "images/plug.jpg"),
                Fixtures.order.copy(items = Fixtures.order.items.map { it.copy(image = "images/${it.id}.png") }),
            ),
        )
    private val allImages = setOf("images/plug.jpg", "images/a.png", "images/b.png", "images/c.png")

    @Test
    fun loadsAValidPackage() {
        val result = PackageLoader.load(encode(withImages), allImages + PackageLoader.PROCEDURE_FILE)
        assertEquals(LoadResult.Loaded(withImages), result)
    }

    @Test
    fun reportsMissingImagesWithTheirStep() {
        val result = PackageLoader.load(encode(withImages), allImages - "images/b.png")
        assertIs<LoadResult.Invalid>(result)
        assertEquals(listOf("order"), result.errors.map { it.stepId })
        assertTrue("images/b.png" in result.errors.single().message)
        assertEquals(ValidationCode.MissingImage, result.errors.single().code)
        assertEquals(listOf("images/b.png"), result.errors.single().args)
    }

    @Test
    fun rejectsImagePathsOutsideTheImagesFolder() {
        val sneaky = Fixtures.procedure(listOf(Fixtures.tapZone.copy(image = "images/../../secret")))
        val result = PackageLoader.load(encode(sneaky), setOf("images/../../secret"))
        assertIs<LoadResult.Invalid>(result)
        assertEquals(ValidationCode.ImageOutsideFolder, result.errors.single().code)
        assertEquals(listOf(PackageLoader.IMAGES_DIR, "images/../../secret"), result.errors.single().args)
    }

    @Test
    fun brokenJsonIsAnErrorNotACrash() {
        val result = PackageLoader.load("{ not json", emptySet())
        assertIs<LoadResult.Invalid>(result)
        assertEquals(null, result.errors.single().stepId)
        assertEquals(ValidationCode.UnreadableFile, result.errors.single().code)
        assertEquals(
            PackageLoader.PROCEDURE_FILE,
            result.errors
                .single()
                .args
                .first(),
        )
    }

    @Test
    fun unknownStepTypeIsAnError() {
        val text =
            """
            {"schemaVersion":1,"id":"p","title":{"en":"P"},"summary":{"en":"S"},
             "steps":[{"type":"teleport","id":"t","instruction":{"en":"Go"}}]}
            """.trimIndent()
        assertIs<LoadResult.Invalid>(PackageLoader.load(text, emptySet()))
    }

    @Test
    fun validationErrorsAreReportedToo() {
        val bad = Fixtures.procedure(listOf(Fixtures.setValue.copy(target = 5_000.0)))
        val result = PackageLoader.load(encode(bad), emptySet())
        assertIs<LoadResult.Invalid>(result)
        assertEquals(listOf("value"), result.errors.map { it.stepId })
    }

    @Test
    fun unknownFieldsFromNewerAuthoringToolsAreIgnored() {
        val text =
            """
            {"schemaVersion":1,"id":"p","title":{"en":"P"},"summary":{"en":"S"},"author":"someone",
             "steps":[{"type":"checklist","id":"c","instruction":{"en":"Check"},"items":[{"id":"x","label":{"en":"X"}}]}]}
            """.trimIndent()
        assertIs<LoadResult.Loaded>(PackageLoader.load(text, emptySet()))
    }
}
