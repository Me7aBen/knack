package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.LocalizedText

/** [text] with its value for [language] replaced by [value]; English is kept when only Spanish is edited. */
internal fun LocalizedText.with(
    language: String,
    value: String,
): LocalizedText = if (language == "es") copy(es = value) else copy(en = value)

/** New text written in one language: the other one starts as the same words, until it is translated. */
internal fun text(value: String): LocalizedText = LocalizedText(en = value, es = value)

/** A kebab-case id from [base] that is not in [taken]. */
internal fun freshId(
    base: String,
    taken: Collection<String>,
): String = generateSequence(1) { it + 1 }.map { "$base-$it" }.first { it !in taken }

internal fun <T> List<T>.moved(
    index: Int,
    by: Int,
): List<T> {
    val to = index + by
    if (index !in indices || to !in indices) return this
    return toMutableList().apply { add(to, removeAt(index)) }
}
