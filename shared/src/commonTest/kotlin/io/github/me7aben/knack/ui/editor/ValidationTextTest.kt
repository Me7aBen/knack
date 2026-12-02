package io.github.me7aben.knack.ui.editor

import io.github.me7aben.knack.model.ValidationCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValidationTextTest {
    @Test
    fun everyCodeButOtherHasItsOwnText() {
        val coded = ValidationCode.entries - ValidationCode.Other
        val texts = coded.map { validationText(it) }
        assertEquals(
            coded.size,
            texts
                .filterNotNull()
                .map { it.key }
                .toSet()
                .size,
        )
        assertNull(validationText(ValidationCode.Other))
    }
}
