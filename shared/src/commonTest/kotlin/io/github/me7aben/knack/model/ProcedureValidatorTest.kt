package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProcedureValidatorTest {
    private fun errorsFor(vararg steps: Step) = ProcedureValidator.validate(Fixtures.procedure(steps.toList()))

    private fun assertOneErrorOn(
        stepId: String,
        errors: List<ValidationError>,
        what: String = "",
    ) {
        assertEquals(1, errors.size, "$what errors: $errors")
        assertEquals(stepId, errors.single().stepId)
    }

    @Test
    fun sampleProcedureIsValid() {
        assertEquals(emptyList(), ProcedureValidator.validate(Fixtures.procedure()))
    }

    @Test
    fun rejectsOtherSchemaVersions() {
        val errors = ProcedureValidator.validate(Fixtures.procedure().copy(schemaVersion = 2))
        assertEquals(listOf(null), errors.map { it.stepId })
    }

    @Test
    fun rejectsEmptyProcedures() {
        assertEquals(1, errorsFor().size)
    }

    @Test
    fun rejectsDuplicateStepIds() {
        assertTrue(errorsFor(Fixtures.order, Fixtures.order).isNotEmpty())
    }

    @Test
    fun orderMustBeAPermutationOfTheItems() {
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(correctOrder = listOf("a", "b"))))
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(correctOrder = listOf("a", "b", "z"))))
    }

    @Test
    fun tapZoneAnswersMustExist() {
        assertOneErrorOn("tap", errorsFor(Fixtures.tapZone.copy(correctZoneIds = setOf("missing"))))
        assertOneErrorOn("tap", errorsFor(Fixtures.tapZone.copy(correctZoneIds = emptySet())))
    }

    @Test
    fun tapSequenceAnswersMustExist() {
        assertOneErrorOn("sequence", errorsFor(Fixtures.tapSequence.copy(correctSequence = listOf("n1", "nx"))))
        assertOneErrorOn("sequence", errorsFor(Fixtures.tapSequence.copy(correctSequence = emptyList())))
    }

    @Test
    fun everyPieceMustBePlacedOnAnExistingTarget() {
        assertOneErrorOn("drag", errorsFor(Fixtures.dragToTarget.copy(placement = mapOf("joint1" to "good"))))
        assertOneErrorOn(
            "drag",
            errorsFor(Fixtures.dragToTarget.copy(placement = mapOf("joint1" to "good", "joint2" to "bin"))),
        )
    }

    @Test
    fun setValueTargetMustBeInRange() {
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(target = 2000.0)))
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(min = 1000.0, max = 0.0, target = 500.0)))
        assertOneErrorOn("value", errorsFor(Fixtures.setValue.copy(tolerance = -1.0)))
    }

    @Test
    fun holdWindowMustBeInsideTheGauge() {
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(windowStart = 0.9f, windowEnd = 0.7f)))
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(windowEnd = 1.2f)))
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(fillMillis = 0)))
    }

    @Test
    fun checklistNeedsItems() {
        assertOneErrorOn("check", errorsFor(Fixtures.checklist.copy(items = emptyList())))
    }

    @Test
    fun knownScenesAreAccepted() {
        val plug =
            Fixtures.order.copy(
                scene = Scenes.RJ45_PLUG,
                items = eightItems,
                correctOrder = eightItems.map { it.id },
            )
        assertEquals(emptyList(), errorsFor(plug, Fixtures.hold.copy(scene = Scenes.CRIMPER)))
        assertEquals(emptyList(), errorsFor(Fixtures.setValue.copy(scene = Scenes.CABLE_STRIP)))
        assertEquals(emptyList(), errorsFor(Fixtures.setValue.copy(scene = Scenes.CABLE_TRIM)))
    }

    @Test
    fun unknownScenesAreRejectedForTheirStepType() {
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(scene = "breadboard")))
        assertOneErrorOn("hold", errorsFor(Fixtures.hold.copy(scene = "breadboard")))
        assertOneErrorOn(
            "order",
            errorsFor(Fixtures.order.copy(scene = Scenes.CRIMPER)),
            "a hold scene on an order step",
        )
        assertOneErrorOn(
            "hold",
            errorsFor(Fixtures.hold.copy(scene = Scenes.RJ45_PLUG)),
            "an order scene on a hold step",
        )
        assertOneErrorOn(
            Fixtures.setValue.id,
            errorsFor(Fixtures.setValue.copy(scene = Scenes.CRIMPER)),
            "a hold scene on a set-value step",
        )
    }

    @Test
    fun thePlugSceneNeedsEightWires() {
        assertOneErrorOn("order", errorsFor(Fixtures.order.copy(scene = Scenes.RJ45_PLUG)))
    }

    @Test
    fun theBreadboardSceneFitsTapZoneAndDragToTargetSteps() {
        assertEquals(
            emptyList(),
            errorsFor(
                Fixtures.tapZone.copy(scene = Scenes.BREADBOARD),
                Fixtures.dragToTarget.copy(scene = Scenes.BREADBOARD),
            ),
        )
        assertOneErrorOn("tap", errorsFor(Fixtures.tapZone.copy(scene = Scenes.CRIMPER)))
        assertOneErrorOn("drag", errorsFor(Fixtures.dragToTarget.copy(scene = "pegboard")))
    }

    private fun codesFor(vararg steps: Step) = errorsFor(*steps).map { it.code }

    @Test
    fun everyProblemHasAStableCodeAndItsArguments() {
        val schema = ProcedureValidator.validate(Fixtures.procedure().copy(schemaVersion = 2)).single()
        assertEquals(ValidationCode.UnsupportedSchema, schema.code)
        assertEquals(listOf("2", Procedure.SCHEMA_VERSION.toString()), schema.args)
        assertEquals(listOf(ValidationCode.NoSteps), codesFor())
        val duplicate = errorsFor(Fixtures.order, Fixtures.order).first { it.stepId == null }
        assertEquals(ValidationCode.DuplicateStepIds, duplicate.code)
        assertEquals(listOf("order"), duplicate.args)
        assertEquals(
            listOf(ValidationCode.OrderNotPermutation),
            codesFor(Fixtures.order.copy(correctOrder = listOf("a", "b"))),
        )
        assertEquals(listOf(ValidationCode.NoCorrectZone), codesFor(Fixtures.tapZone.copy(correctZoneIds = emptySet())))
        val zone = errorsFor(Fixtures.tapSequence.copy(correctSequence = listOf("n1", "nx"))).single()
        assertEquals(ValidationCode.UnknownZoneIds to listOf("nx"), zone.code to zone.args)
        assertEquals(
            listOf(ValidationCode.UnplacedPieces),
            codesFor(Fixtures.dragToTarget.copy(placement = mapOf("joint1" to "good"))),
        )
        assertEquals(
            listOf(ValidationCode.MinNotBelowMax),
            codesFor(Fixtures.setValue.copy(min = 1000.0, max = 0.0, target = 500.0)),
        )
        val target = errorsFor(Fixtures.setValue.copy(target = 2000.0)).single()
        assertEquals(ValidationCode.TargetOutOfRange, target.code)
        assertEquals(listOf("2000.0", Fixtures.setValue.min.toString(), Fixtures.setValue.max.toString()), target.args)
        assertEquals(listOf(ValidationCode.NegativeTolerance), codesFor(Fixtures.setValue.copy(tolerance = -1.0)))
        assertEquals(listOf(ValidationCode.FillNotPositive), codesFor(Fixtures.hold.copy(fillMillis = 0)))
        assertEquals(listOf(ValidationCode.WindowOutsideGauge), codesFor(Fixtures.hold.copy(windowEnd = 1.2f)))
        assertEquals(
            listOf(ValidationCode.WindowStartNotBelowEnd),
            codesFor(Fixtures.hold.copy(windowStart = 0.9f, windowEnd = 0.7f)),
        )
        assertEquals(listOf(ValidationCode.EmptyChecklist), codesFor(Fixtures.checklist.copy(items = emptyList())))
    }

    @Test
    fun sceneProblemsNameTheStepTypeAndTheScene() {
        val unknown = errorsFor(Fixtures.hold.copy(scene = "breadboard")).single()
        assertEquals(ValidationCode.UnknownScene, unknown.code)
        assertEquals(listOf("hold", "breadboard"), unknown.args.take(2))
        assertTrue(Scenes.CRIMPER in unknown.args[2])
        val plug = errorsFor(Fixtures.order.copy(scene = Scenes.RJ45_PLUG)).single()
        assertEquals(ValidationCode.SceneItemCount, plug.code)
        assertEquals(
            listOf(
                Scenes.RJ45_PLUG,
                Scenes.RJ45_PLUG_SLOTS.toString(),
                Fixtures.order.items.size
                    .toString(),
            ),
            plug.args,
        )
    }

    private val eightItems = (1..Scenes.RJ45_PLUG_SLOTS).map { Fixtures.choice("w$it") }
}
