package io.github.me7aben.knack.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** A brass switch with an ink outline, for settings. */
@Composable
fun BenchSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val bench = KnackTheme.bench
    val position by animateFloatAsState(if (checked) 1f else 0f)
    Canvas(
        modifier
            .size(width = SwitchWidth, height = SwitchHeight)
            .clip(CircleShape)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        val line = InkWidth.toPx()
        val half = line / 2
        val radius = CornerRadius(size.height / 2 - half)
        val inner = Size(size.width - line, size.height - line)
        drawRoundRect(if (checked) bench.brassButton else bench.card, Offset(half, half), inner, radius)
        drawRoundRect(
            if (checked) bench.ink else bench.ghostLine,
            Offset(half, half),
            inner,
            radius,
            style = Stroke(line),
        )
        val knob = SwitchKnob.toPx() / 2
        val inset = line + SwitchKnobGap.toPx() + knob
        val x = inset + (size.width - inset * 2) * position
        drawCircle(bench.paper, knob, Offset(x, size.height / 2))
        if (checked) drawCircle(bench.ink, knob, Offset(x, size.height / 2), style = Stroke(2.dp.toPx()))
    }
}

private val SwitchWidth = 58.dp
private val SwitchHeight = 34.dp
private val SwitchKnob = 22.dp
private val SwitchKnobGap = 3.dp

/** Two or more short choices side by side, e.g. EN / ES. */
@Composable
fun <T> BenchSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionTag: (T) -> String? = { null },
) {
    val bench = KnackTheme.bench
    val shape = RoundedCornerShape(12.dp)
    Row(modifier.clip(shape).border(InkWidth, bench.ink, shape).padding(InkWidth)) {
        options.forEach { (value, label) ->
            val on = value == selected
            Box(
                Modifier
                    .background(if (on) bench.brassButton else bench.card)
                    .selectable(on, role = Role.RadioButton) { onSelect(value) }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 14.dp)
                    .then(optionTag(value)?.let { Modifier.testTag(it) } ?: Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = KnackTheme.type.label, color = if (on) bench.onBrass else bench.title)
            }
        }
    }
}

/** One destination of the bottom bar. */
data class NavItem<T>(
    val key: T,
    val label: String,
)

/** How wide the row of tabs can get. */
private val NavTabsMaxWidth = 560.dp

/** The bottom bar of the phone screens: plain words, the current one in brass. */
@Composable
fun <T> BenchNavBar(
    items: List<NavItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    // The bar spans the screen; the tabs stay together in the middle, so on a wide screen they do not
    // drift to the far edges.
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Bench.NavHeight)
            .background(NavBackground),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.widthIn(max = NavTabsMaxWidth).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { item ->
                val on = item.key == selected
                Box(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onSelect(item.key) }
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 16.dp)
                        .testTag("nav-${item.key}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        item.label,
                        style = KnackTheme.type.smallBold,
                        color = if (on) bench.brassButton else bench.help,
                    )
                }
            }
        }
    }
}

private val NavBackground = Color(0xBF0A0E0D)
