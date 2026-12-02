package io.github.me7aben.knack.ui.interaction

import androidx.compose.runtime.Immutable

/** One answer of a question. */
@Immutable
data class AnswerOption(
    val id: String,
    val label: String,
)
