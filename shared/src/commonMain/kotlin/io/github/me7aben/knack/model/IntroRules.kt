package io.github.me7aben.knack.model

/**
 * The rules of a procedure's [Intro], apart from [ProcedureValidator] so each stays short: the model is
 * one of [IntroModels], its points are the model's own, each named once, between
 * [IntroModels.hotspotCount] of them, and no text is blank. Problems belong to no step.
 */
internal object IntroRules {
    fun check(intro: Intro): List<ValidationError> =
        listOfNotNull(
            modelProblem(intro) ?: idsProblem(intro),
            duplicatesProblem(intro),
            countProblem(intro),
            textProblem(intro),
        )

    private fun modelProblem(intro: Intro): ValidationError? {
        if (intro.model in IntroModels.names) return null
        val known = IntroModels.names.joinToString()
        return problem(
            ValidationCode.UnknownIntroModel,
            "unknown intro model: ${intro.model} (known: $known)",
            intro.model,
            known,
        )
    }

    private fun idsProblem(intro: Intro): ValidationError? {
        val known = IntroModels.hotspots[intro.model].orEmpty()
        val unknown =
            intro.hotspots
                .map { it.id }
                .filterNot { it in known }
                .distinct()
        if (unknown.isEmpty()) return null
        val ids = unknown.joinToString()
        return problem(
            ValidationCode.UnknownHotspotIds,
            "the ${intro.model} model has no points: $ids",
            ids,
            intro.model,
        )
    }

    private fun duplicatesProblem(intro: Intro): ValidationError? {
        val repeated =
            intro.hotspots
                .groupingBy { it.id }
                .eachCount()
                .filterValues { it > 1 }
                .keys
        if (repeated.isEmpty()) return null
        val ids = repeated.joinToString()
        return problem(ValidationCode.DuplicateHotspotIds, "intro points named more than once: $ids", ids)
    }

    private fun countProblem(intro: Intro): ValidationError? {
        val range = IntroModels.hotspotCount
        val found = intro.hotspots.size
        if (found in range) return null
        return problem(
            ValidationCode.IntroHotspotCount,
            "an intro needs ${range.first} to ${range.last} points, found $found",
            range.first.toString(),
            range.last.toString(),
            found.toString(),
        )
    }

    /** The first point with a blank name or explanation, or a blank intro text. */
    private fun textProblem(intro: Intro): ValidationError? {
        val blank =
            intro.hotspots.firstOrNull { it.label.isBlank() || it.explain.isBlank() }?.id
                ?: TEXT_FIELD.takeIf { intro.text?.isBlank() == true }
                ?: return null
        return problem(ValidationCode.EmptyIntroText, "intro text is empty: $blank", blank)
    }

    /** Blank in English, or in Spanish when there is a Spanish version. */
    private fun LocalizedText.isBlank(): Boolean = en.isBlank() || es?.isBlank() == true

    private fun problem(
        code: ValidationCode,
        message: String,
        vararg args: String,
    ) = ValidationError(null, message, code, args.toList())

    private const val TEXT_FIELD = "text"
}
