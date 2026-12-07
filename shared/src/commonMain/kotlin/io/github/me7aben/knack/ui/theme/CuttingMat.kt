package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp

private val TickEvery = 8.dp
private val ShortTick = 4.dp
private val LongTick = 8.dp

/**
 * Draws the cutting mat behind the content: the mat color, a thin grid line every 16 dp, a stronger
 * one every 80 dp and fine ruler ticks along the top edge.
 */
internal fun Modifier.cuttingMat(colors: BenchColors): Modifier =
    drawBehind {
        drawRect(colors.mat)
        val line = 1.dp.toPx()
        val minor = Bench.GridMinor.toPx()
        var i = 1
        while (i * minor < maxOf(size.width, size.height)) {
            val color = if (i % Bench.GRID_MAJOR_EVERY == 0) colors.gridMajor else colors.grid
            val at = i * minor
            if (at < size.width) drawLine(color, Offset(at, 0f), Offset(at, size.height), line)
            if (at < size.height) drawLine(color, Offset(0f, at), Offset(size.width, at), line)
            i++
        }
        val step = TickEvery.toPx()
        val ticksPerMajor = (Bench.GridMinor * Bench.GRID_MAJOR_EVERY / TickEvery).toInt()
        var t = 0
        while (t * step < size.width) {
            val length = if (t % ticksPerMajor == 0) LongTick else ShortTick
            drawLine(colors.ruler, Offset(t * step, 0f), Offset(t * step, length.toPx()), line)
            t++
        }
    }

/** Start padding of a screen on the mat. */
val ScreenStart = Bench.Gutter

/** A screen laid on the cutting mat. */
@Composable
fun CuttingMat(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.cuttingMat(KnackTheme.bench)) {
        CompositionLocalProvider(LocalContentColor provides KnackTheme.bench.title) { content() }
    }
}
