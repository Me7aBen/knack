package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints

/**
 * [text] whole, in the largest of [styles] (largest first) that fits the room it is given: every
 * word on its line without being split, and every line inside the height. When none fits, the
 * smallest style is used.
 */
@Composable
fun FitText(
    text: String,
    styles: List<TextStyle>,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val style =
            remember(text, styles, width, height) {
                val words = text.split(' ', '\n').filter { it.isNotEmpty() }
                styles.firstOrNull { style ->
                    val longest = words.maxOfOrNull { measurer.measure(it, style, maxLines = 1).size.width } ?: 0
                    val laidOut = measurer.measure(text, style, constraints = Constraints(maxWidth = width))
                    longest <= width && (height == Constraints.Infinity || laidOut.size.height <= height)
                } ?: styles.last()
            }
        Text(text, style = style, color = color, textAlign = textAlign)
    }
}
