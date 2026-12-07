package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.PackageLoader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class IntroEditsTest {
    private val kit = assertNotNull(KitEdits.read(KitDraft.template))

    @Test
    fun pickingAModelGivesAReadyIntroAndNoneRemovesIt() {
        val withIntro = IntroEdits.setModel(kit, IntroModels.MULTIMETER)
        val intro = assertNotNull(withIntro.intro)
        assertEquals(
            listOf("display", "dial", "off", "socket_10a", "socket_vohm", "socket_com"),
            intro.hotspots.map { it.id },
        )
        assertEquals(
            "Borne COM",
            intro.hotspots
                .last()
                .label.es,
        )
        assertIs<LoadResult.Loaded>(PackageLoader.load(KitEdits.write(withIntro), emptySet()), "ready for the phones")
        assertSame(withIntro, IntroEdits.setModel(withIntro, IntroModels.MULTIMETER), "the same model keeps the texts")
        assertNull(IntroEdits.setModel(withIntro, null).intro)
    }

    @Test
    fun pointsAreIncludedWithTheirWordsAndTakenOut() {
        val start = IntroEdits.setModel(kit, IntroModels.MULTIMETER)
        val more = IntroEdits.include(start, "probe_red", on = true)
        assertEquals(
            "probe_red",
            more.intro
                ?.hotspots
                ?.last()
                ?.id,
        )
        assertEquals(
            "Red lead",
            more.intro
                ?.hotspots
                ?.last()
                ?.label
                ?.en,
        )
        assertEquals(more, IntroEdits.include(more, "probe_red", on = true), "a point is only there once")
        val fewer = IntroEdits.include(more, "display", on = false)
        assertTrue(fewer.intro?.hotspots?.none { it.id == "display" } == true)
        assertEquals(kit, IntroEdits.include(kit, "display", on = true), "no intro, nothing to add to")
    }

    @Test
    fun textsAreEditedInOneLanguageAndKept() {
        val start = IntroEdits.setModel(kit, IntroModels.MULTIMETER)
        val renamed = IntroEdits.setLabel(start, "dial", "es", "Perilla")
        val dial = renamed.intro?.hotspots?.first { it.id == "dial" }
        assertEquals("Perilla", dial?.label?.es)
        assertEquals("Dial", dial?.label?.en, "editing in Spanish keeps the English text")
        val explained = IntroEdits.setExplain(renamed, "dial", "en", "Picks the range.")
        assertEquals(
            "Picks the range.",
            explained.intro
                ?.hotspots
                ?.first { it.id == "dial" }
                ?.explain
                ?.en,
        )
        val said = IntroEdits.setText(explained, "en", "Turn it first.")
        assertEquals("Turn it first.", said.intro?.text?.es, "a new text starts the same in both languages")
        assertNull(IntroEdits.setText(said, "en", " ").intro?.text)
    }

    @Test
    fun theIntroSurvivesWritingAndReadingTheKit() {
        val edited = IntroEdits.setLabel(IntroEdits.setModel(kit, IntroModels.MULTIMETER), "off", "en", "Off")
        assertEquals(edited, KitEdits.read(KitEdits.write(edited)))
        assertTrue("\"intro\"" !in KitEdits.write(kit), "a kit without an intro writes none")
    }

    @Test
    fun theAssistantKnowsTheModelsAndTheirPoints() {
        val prompt = KitPrompt.build("")
        assertTrue("\"intro\"" in prompt)
        for ((model, ids) in IntroModels.hotspots) {
            assertTrue("\"$model\"" in prompt)
            for (id in ids) assertTrue("\"$id\"" in prompt, id)
        }
    }
}
