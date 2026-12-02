package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KitEditsTest {
    private val template = assertNotNull(KitEdits.read(KitDraft.template))

    @Test
    fun aKitReadAndWrittenBackIsStillTheSameKit() {
        val again = KitEdits.read(KitEdits.write(template))
        assertEquals(template, again)
        assertIs<DraftCheck.Ready>(KitDraft.check(KitEdits.write(template)))
    }

    @Test
    fun textThatIsNotAKitReadsAsNull() {
        assertNull(KitEdits.read("{ \"steps\": "))
        assertNull(KitEdits.read("hello"))
    }

    @Test
    fun editingInSpanishKeepsTheEnglishText() {
        val edited = KitEdits.setTitle(template, "es", "Mi kit de prueba")
        assertEquals("Mi kit de prueba", edited.title.es)
        assertEquals(template.title.en, edited.title.en)
    }

    @Test
    fun theListOfAnOrderStepIsItsRightOrder() {
        val order = template.steps.filterIsInstance<Step.Order>().first()
        val moved = assertIs<Step.Order>(StepEdits.moveItem(order, 0, 1))
        assertEquals(listOf("mark", "measure", "cut"), moved.correctOrder)
        val added = assertIs<Step.Order>(StepEdits.addItem(moved, "Check"))
        assertEquals(4, added.items.size)
        assertEquals(StepEdits.items(added)?.last()?.id, added.correctOrder.last())
        val removed = assertIs<Step.Order>(StepEdits.removeItem(added, 0))
        assertEquals(listOf("measure", "cut", added.correctOrder.last()), removed.correctOrder)
    }

    @Test
    fun anOrderStepNeverStartsSolved() {
        val order = template.steps.filterIsInstance<Step.Order>().first()
        val edited = assertIs<Step.Order>(StepEdits.addItem(order, "Check"))
        assertTrue(edited.items.map { it.id } != edited.correctOrder, "the tiles are stored mixed")
        assertEquals(
            edited.correctOrder,
            StepEdits.items(edited)?.map { it.id },
            "the editor still lists the right order",
        )
    }

    @Test
    fun aBlankHintRemovesIt() {
        val order = template.steps.filterIsInstance<Step.Order>().first()
        assertNull(StepEdits.setHint(order, "es", "  ").hint)
        val checklist = template.steps.filterIsInstance<Step.Checklist>().first()
        assertEquals("Nueva pista", StepEdits.setHint(checklist, "es", "Nueva pista").hint?.es)
    }

    @Test
    fun stepsMoveAndGoAndAddedStepsGetFreshIds() {
        val moved = KitEdits.moveStep(template, 2, -1)
        assertEquals(listOf("prepare", "voltage", "sequence"), moved.steps.map { it.id })
        assertEquals(template, KitEdits.moveStep(template, 0, -1), "moving past the edge changes nothing")
        val fewer = KitEdits.removeStep(template, 0)
        assertEquals(2, fewer.steps.size)
        val more =
            KitEdits.addStep(
                KitEdits.addStep(template, NewStep.Checklist, "Check", "One"),
                NewStep.Hold,
                "Hold",
                "",
            )
        assertEquals(listOf("step-1", "step-2"), more.steps.takeLast(2).map { it.id })
    }

    @Test
    fun everyKindOfNewStepMakesAKitThePhonesAccept() {
        NewStep.entries.forEach { kind ->
            val kit = KitEdits.addStep(template, kind, "Do it", "First thing")
            val check = KitDraft.check(KitEdits.write(kit))
            assertIs<DraftCheck.Ready>(check, "$kind: $check")
        }
    }

    @Test
    fun valuesCanBeChangedOneAtATime() {
        val value = template.steps.filterIsInstance<Step.SetValue>().first()
        val changed = StepEdits.setValues(value, target = 9.0, unit = "")
        assertEquals(9.0, changed.target)
        assertEquals(value.max, changed.max)
        assertNull(changed.unit)
        assertEquals("V", StepEdits.setValues(value, target = 1.0).unit)
    }

    @Test
    fun theAssistantsExampleIsAKitThePhonesAccept() {
        val prompt = KitPrompt.build("")
        val example =
            prompt.substring(prompt.indexOf("JSON SHAPE")).let {
                KitPrompt.extractJson(it.substringBefore("=== SOURCE"))
            }
        assertIs<DraftCheck.Ready>(KitDraft.check(assertNotNull(example)))
    }

    @Test
    fun theKitComesOutOfAChatReply() {
        val reply = "Here is your kit:\n```json\n${KitDraft.template}\n```\nTell me if you want changes."
        assertEquals(KitDraft.template, KitPrompt.extractJson(reply))
        assertNull(KitPrompt.extractJson("Sorry, I need the manual first."))
    }

    @Test
    fun theMaterialGoesAtTheEndOfTheInstructions() {
        val prompt = KitPrompt.build("Paso 1: apagar la fuente.")
        assertTrue(prompt.trimEnd().endsWith("Paso 1: apagar la fuente.\n=== END ==="))
    }
}
