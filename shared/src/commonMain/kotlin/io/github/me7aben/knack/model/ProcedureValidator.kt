package io.github.me7aben.knack.model

import kotlin.jvm.JvmName

/**
 * What is wrong with a procedure, as a stable code. The UI words it in the app's language from the
 * code and [ValidationError.args]; the English [ValidationError.message] is for logs and tests.
 */
enum class ValidationCode {
    /** args: found version, expected version. */
    UnsupportedSchema,
    NoSteps,

    /** args: the repeated ids, comma-separated. */
    DuplicateStepIds,
    OrderNotPermutation,

    /** args: step type (as in the JSON), scene, known scenes comma-separated. */
    UnknownScene,

    /** args: scene, slots needed, items found. */
    SceneItemCount,
    NoCorrectZone,

    /** args: the unknown ids, comma-separated. */
    UnknownZoneIds,

    /** args: the pieces without a target, comma-separated. */
    UnplacedPieces,

    /** args: the unknown ids, comma-separated. */
    UnknownPieceIds,

    /** args: the unknown ids, comma-separated. */
    UnknownTargetIds,
    MinNotBelowMax,

    /** args: target, min, max. */
    TargetOutOfRange,
    NegativeTolerance,
    FillNotPositive,
    WindowOutsideGauge,
    WindowStartNotBelowEnd,
    EmptyChecklist,

    /** args: scene, targets needed, targets found. */
    SceneTargetCount,

    /** args: scene, fewest pieces, most pieces, pieces found. */
    ScenePieceCount,

    /** A match step must pair every piece with a different target, and have no target left over. */
    MatchNotOneToOne,

    /** args: fewest options, most options, options found. */
    OptionCount,
    NoCorrectOption,

    /** args: the unknown ids, comma-separated. */
    UnknownOptionIds,

    /** Every option of a choose step is right, so there is nothing to choose. */
    NoWrongOption,

    /** args: fewest points, most points, points found. */
    ExplorePointCount,

    /** args: the repeated ids, comma-separated. */
    DuplicatePointIds,

    /** args: the point id that is outside the drawing (x or y not in 0..1). */
    PointOutsideDrawing,

    /** args: the point id whose name or explanation is blank. */
    EmptyPointText,

    /** args: model, known models comma-separated. */
    UnknownIntroModel,

    /** args: the unknown ids comma-separated, model. */
    UnknownHotspotIds,

    /** args: the repeated ids, comma-separated. */
    DuplicateHotspotIds,

    /** args: fewest points, most points, points found. */
    IntroHotspotCount,

    /** args: the point id whose name or explanation is blank, or "text" for the intro's own text. */
    EmptyIntroText,

    /** args: file name, the decoder's own (English) reason. */
    UnreadableFile,

    /** args: images folder, path. */
    ImageOutsideFolder,

    /** args: path. */
    MissingImage,

    /** No code: only [ValidationError.message] says what happened. */
    Other,
}

/**
 * A problem found in a procedure, with the step it belongs to (null for the whole procedure), its
 * [code] and the [args] that fill the code's text.
 */
data class ValidationError(
    val stepId: String?,
    val message: String,
    val code: ValidationCode = ValidationCode.Other,
    val args: List<String> = emptyList(),
)

/**
 * Checks a decoded procedure before the app uses it. Returns every problem found, or an empty list,
 * so an author fixing a package sees all mistakes at once instead of one per run.
 *
 * Rules (see ProcedureValidatorTest):
 * - schemaVersion must be [Procedure.SCHEMA_VERSION]
 * - at least one step; step ids are unique
 * - Order: correctOrder is a permutation of the item ids; a scene must be one of [Scenes.forOrder],
 *   and [Scenes.RJ45_PLUG] needs exactly [Scenes.RJ45_PLUG_SLOTS] items
 * - TapZone: correctZoneIds is not empty and only uses existing zones; a scene must be one of [Scenes.forTapZone]
 * - TapSequence: correctSequence is not empty and only uses existing zones
 * - DragToTarget: every piece is placed, on an existing target; a scene must be one of [Scenes.forDragToTarget]
 * - DragToTarget on [Scenes.SWIPE]: exactly [Scenes.SWIPE_PILES] targets and [Scenes.swipeCards] pieces
 * - DragToTarget on [Scenes.MATCH]: [Scenes.matchPairs] pieces, as many targets, each target used once
 * - Choose: [QuestionRules.chooseOptions] options; correctOptionIds is not empty, only uses existing options and
 *   leaves at least one wrong option
 * - SetValue: min < max, target inside min..max, tolerance >= 0
 * - SetValue: a scene must be one of [Scenes.forSetValue]
 * - Hold: fillMillis > 0 and 0 <= windowStart < windowEnd <= 1; a scene must be one of [Scenes.forHold]
 * - Checklist: at least one item
 * - Intro (optional): see [IntroRules]
 */
object ProcedureValidator {
    fun validate(procedure: Procedure): List<ValidationError> =
        buildList {
            if (procedure.schemaVersion != Procedure.SCHEMA_VERSION) {
                val found = procedure.schemaVersion
                add(
                    ValidationError(
                        null,
                        "schemaVersion $found is not supported (expected ${Procedure.SCHEMA_VERSION})",
                        ValidationCode.UnsupportedSchema,
                        listOf(found.toString(), Procedure.SCHEMA_VERSION.toString()),
                    ),
                )
            }
            if (procedure.steps.isEmpty()) {
                add(ValidationError(null, "the procedure has no steps", ValidationCode.NoSteps))
            }
            val duplicates =
                procedure.steps
                    .groupingBy { it.id }
                    .eachCount()
                    .filterValues { it > 1 }
                    .keys
            if (duplicates.isNotEmpty()) {
                val ids = duplicates.joinToString()
                add(ValidationError(null, "duplicate step ids: $ids", ValidationCode.DuplicateStepIds, listOf(ids)))
            }
            procedure.steps.forEach { step ->
                stepProblem(step)?.let { add(ValidationError(step.id, it.message, it.code, it.args)) }
            }
            procedure.intro?.let { addAll(IntroRules.check(it)) }
        }

    /** A problem of one step: its code, the English text and the code's arguments. */
    private class Issue(
        val code: ValidationCode,
        val message: String,
        vararg args: String,
    ) {
        val args: List<String> = args.toList()

        companion object {
            /** An issue whose one argument is a list of ids, as in "unknown zone ids: a, b". */
            fun ofIds(
                code: ValidationCode,
                what: String,
                ids: Collection<String>,
            ): Issue = ids.joinToString().let { Issue(code, "$what: $it", it) }
        }
    }

    /** The first problem of [step], or null if it is fine. One message per step keeps reports short. */
    private fun stepProblem(step: Step): Issue? =
        when (step) {
            is Step.Order -> orderProblem(step)
            is Step.TapZone ->
                zonesProblem(step.correctZoneIds, step.zones.ids())
                    ?: sceneProblem(step.scene, "tapZone", Scenes.forTapZone)
            is Step.TapSequence -> zonesProblem(step.correctSequence, step.zones.ids())
            is Step.DragToTarget -> placementProblem(step)
            is Step.SetValue -> valueProblem(step)
            is Step.Hold -> holdProblem(step)
            is Step.Checklist ->
                if (step.items.isEmpty()) Issue(ValidationCode.EmptyChecklist, "the checklist has no items") else null
            is Step.Choose -> QuestionRules.choose(step)?.let { Issue(it.code, it.message, *it.args.toTypedArray()) }
            is Step.Explore -> QuestionRules.explore(step)?.let { Issue(it.code, it.message, *it.args.toTypedArray()) }
        }

    private fun orderProblem(step: Step.Order): Issue? =
        when {
            step.correctOrder.sorted() != step.items.map { it.id }.sorted() ->
                Issue(ValidationCode.OrderNotPermutation, "correctOrder must list every item exactly once")
            step.scene != null && step.scene !in Scenes.forOrder -> unknownScene(step.scene, "order", Scenes.forOrder)
            step.scene == Scenes.RJ45_PLUG && step.items.size != Scenes.RJ45_PLUG_SLOTS ->
                Issue(
                    ValidationCode.SceneItemCount,
                    "scene ${Scenes.RJ45_PLUG} needs ${Scenes.RJ45_PLUG_SLOTS} items, found ${step.items.size}",
                    Scenes.RJ45_PLUG,
                    Scenes.RJ45_PLUG_SLOTS.toString(),
                    step.items.size.toString(),
                )
            else -> null
        }

    private fun sceneProblem(
        scene: String?,
        stepType: String,
        known: Set<String>,
    ): Issue? = if (scene != null && scene !in known) unknownScene(scene, stepType, known) else null

    private fun unknownScene(
        scene: String,
        stepType: String,
        known: Set<String>,
    ): Issue {
        val names = known.joinToString()
        return Issue(
            ValidationCode.UnknownScene,
            "unknown scene for a $stepType step: $scene (known: $names)",
            stepType,
            scene,
            names,
        )
    }

    private fun zonesProblem(
        answers: Collection<String>,
        known: Set<String>,
    ): Issue? {
        val unknown = answers.filterNot { it in known }
        return when {
            answers.isEmpty() -> Issue(ValidationCode.NoCorrectZone, "there is no correct zone")
            unknown.isNotEmpty() -> Issue.ofIds(ValidationCode.UnknownZoneIds, "unknown zone ids", unknown)
            else -> null
        }
    }

    private fun placementProblem(step: Step.DragToTarget): Issue? {
        val unplaced = step.pieces.ids() - step.placement.keys
        val unknownPieces = step.placement.keys - step.pieces.ids()
        val unknownTargets = step.placement.values.toSet() - step.targets.ids()
        return when {
            unplaced.isNotEmpty() -> Issue.ofIds(ValidationCode.UnplacedPieces, "pieces without a target", unplaced)
            unknownPieces.isNotEmpty() ->
                Issue.ofIds(
                    ValidationCode.UnknownPieceIds,
                    "unknown piece ids",
                    unknownPieces,
                )
            unknownTargets.isNotEmpty() ->
                Issue.ofIds(
                    ValidationCode.UnknownTargetIds,
                    "unknown target ids",
                    unknownTargets,
                )
            else ->
                sceneProblem(step.scene, "dragToTarget", Scenes.forDragToTarget)
                    ?: QuestionRules.sceneShape(step)?.let { Issue(it.code, it.message, *it.args.toTypedArray()) }
        }
    }

    private fun valueProblem(step: Step.SetValue): Issue? =
        when {
            step.min >= step.max -> Issue(ValidationCode.MinNotBelowMax, "min must be lower than max")
            step.target !in step.min..step.max ->
                Issue(
                    ValidationCode.TargetOutOfRange,
                    "target ${step.target} is outside ${step.min}..${step.max}",
                    step.target.toString(),
                    step.min.toString(),
                    step.max.toString(),
                )
            step.tolerance < 0 -> Issue(ValidationCode.NegativeTolerance, "tolerance cannot be negative")
            else -> sceneProblem(step.scene, "setValue", Scenes.forSetValue)
        }

    private fun holdProblem(step: Step.Hold): Issue? =
        when {
            step.fillMillis <= 0 -> Issue(ValidationCode.FillNotPositive, "fillMillis must be positive")
            step.windowStart < 0f || step.windowEnd > 1f ->
                Issue(ValidationCode.WindowOutsideGauge, "the release window must be inside 0..1")
            step.windowStart >= step.windowEnd ->
                Issue(ValidationCode.WindowStartNotBelowEnd, "windowStart must be lower than windowEnd")
            step.scene != null && step.scene !in Scenes.forHold -> unknownScene(step.scene, "hold", Scenes.forHold)
            else -> null
        }

    @JvmName("choiceIds")
    private fun List<Choice>.ids(): Set<String> = mapTo(mutableSetOf()) { it.id }

    @JvmName("zoneIds")
    private fun List<Zone>.ids(): Set<String> = mapTo(mutableSetOf()) { it.id }
}
