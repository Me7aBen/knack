package io.github.me7aben.knack.model

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The outcome of loading an experience package. */
sealed interface LoadResult {
    data class Loaded(
        val procedure: Procedure,
    ) : LoadResult

    /** The package cannot be used. Every problem is listed, with the step it belongs to. */
    data class Invalid(
        val errors: List<ValidationError>,
    ) : LoadResult
}

/**
 * Turns the content of an experience package into a [Procedure], or explains why it cannot.
 * It does not read files itself: the caller passes `procedure.json` and the list of files in the
 * package (bundled resources, an unzipped download…), so the same code works on every platform.
 */
object PackageLoader {
    const val PROCEDURE_FILE = "procedure.json"
    const val IMAGES_DIR = "images/"

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Decodes [procedureJson], validates it with [ProcedureValidator] and checks that every image it
     * references is one of [files] (paths relative to the package root, like `images/plug.jpg`).
     */
    fun load(
        procedureJson: String,
        files: Set<String>,
    ): LoadResult {
        val procedure =
            decode(procedureJson).getOrElse { e ->
                val reason = e.message.orEmpty()
                return LoadResult.Invalid(
                    listOf(
                        ValidationError(
                            null,
                            "$PROCEDURE_FILE cannot be read: $reason",
                            ValidationCode.UnreadableFile,
                            listOf(PROCEDURE_FILE, reason),
                        ),
                    ),
                )
            }
        val errors = ProcedureValidator.validate(procedure) + imageErrors(procedure, files)
        return if (errors.isEmpty()) LoadResult.Loaded(procedure) else LoadResult.Invalid(errors)
    }

    /** Only format errors become a failure; anything else is a bug and should crash loudly. */
    private fun decode(text: String): Result<Procedure> =
        try {
            Result.success(json.decodeFromString<Procedure>(text))
        } catch (e: SerializationException) {
            Result.failure(e)
        } catch (e: IllegalArgumentException) {
            Result.failure(e)
        }

    /** Images that are missing, or whose path tries to leave the images folder. */
    private fun imageErrors(
        procedure: Procedure,
        files: Set<String>,
    ): List<ValidationError> =
        procedure.steps.flatMap { step ->
            step.images().mapNotNull { path ->
                val outside = !path.startsWith(IMAGES_DIR) || ".." in path
                when {
                    outside ->
                        ValidationError(
                            step.id,
                            "image path must be inside $IMAGES_DIR: $path",
                            ValidationCode.ImageOutsideFolder,
                            listOf(IMAGES_DIR, path),
                        )
                    path !in files ->
                        ValidationError(step.id, "missing image: $path", ValidationCode.MissingImage, listOf(path))
                    else -> null
                }
            }
        }

    private fun Step.images(): List<String> {
        val own = listOfNotNull(image)
        val choices =
            when (this) {
                is Step.Order -> items
                is Step.DragToTarget -> pieces + targets
                is Step.Checklist -> items
                is Step.Choose -> options
                else -> emptyList()
            }
        return own + choices.mapNotNull { it.image }
    }
}
