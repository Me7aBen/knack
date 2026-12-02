package io.github.me7aben.knack.editor

import kotlin.test.Test
import kotlin.test.assertTrue

/** The editor checks the text on every key, so every half-typed state must give an answer, never a crash. */
class KitDraftTypingTest {
    @Test
    fun everyHalfTypedTemplateIsCheckedWithoutCrashing() {
        val text = KitDraft.template
        val failures =
            (0..text.length).mapNotNull { end ->
                val partial = text.take(end)
                runCatching { KitDraft.check(partial) }.exceptionOrNull()?.let { end to it }
            }
        assertTrue(failures.isEmpty(), "crashed at ${failures.take(3).map { (end, e) -> "$end: $e" }}")
    }

    @Test
    fun everyCharacterRemovedIsCheckedWithoutCrashing() {
        val text = KitDraft.template
        val failures =
            text.indices.mapNotNull { at ->
                val edited = text.removeRange(at, at + 1)
                runCatching { KitDraft.check(edited) }.exceptionOrNull()?.let { at to it }
            }
        assertTrue(failures.isEmpty(), "crashed at ${failures.take(3).map { (at, e) -> "$at: $e" }}")
    }
}
