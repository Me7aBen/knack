package io.github.me7aben.knack.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Width of the ink outline around every drawn object. */
val InkWidth = Bench.Ink

private const val PAPER_SHADOW_ALPHA = 0.28f
private const val DISABLED_ALPHA = 0.45f
private val BarButtonLine = 2.dp
private val BarIcon = 20.dp
private val HintLip = 4.dp
private const val COIN_GROOVE_INSET = 3
private const val BULB_FRACTION = 0.42f

/**
 * A paper card with an ink outline and a hard, offset shadow (the bench is lit from the top left;
 * shadows are never blurred).
 */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    outline: Color = KnackTheme.bench.ink,
    outlineWidth: Dp = InkWidth,
    shape: Shape = MaterialTheme.shapes.medium,
    color: Color = KnackTheme.bench.paper,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .drawBehind {
                val outlineShape = shape.createOutline(size, layoutDirection, this)
                val offset = Bench.PaperShadow.toPx()
                drawContext.transform.translate(offset, offset)
                drawOutline(outlineShape, Color.Black.copy(alpha = PAPER_SHADOW_ALPHA))
                drawContext.transform.translate(-offset, -offset)
            }.background(color, shape)
            .border(outlineWidth, outline, shape),
    ) {
        CompositionLocalProvider(LocalContentColor provides KnackTheme.bench.onPaper) { content() }
    }
}

/** A see-through card laid on the mat, for grouped information, with a thin light outline. */
@Composable
fun BenchPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val bench = KnackTheme.bench
    val shape = MaterialTheme.shapes.large
    Box(
        modifier
            .background(bench.card, shape)
            .border(Bench.CardOutline, bench.cardLine, shape)
            .padding(horizontal = Bench.CardPaddingX, vertical = Bench.CardPaddingY),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) { content() }
    }
}

/** The main button: a brass pill, 64 dp tall, with a darker lip under it that sinks when pressed. */
@Composable
fun BrassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val bench = KnackTheme.bench
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // The face sinks onto its lip while pressed; the lip stays where it is.
    Row(
        modifier
            .padding(bottom = Bench.ButtonLip)
            .defaultMinSize(minHeight = Bench.ButtonHeight)
            .graphicsLayer {
                alpha = if (enabled) 1f else DISABLED_ALPHA
                translationY = if (pressed) Bench.ButtonLip.toPx() else 0f
            }.clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .drawBehind {
                val lip = Bench.ButtonLip.toPx()
                val ink = InkWidth.toPx()
                val half = ink / 2
                val radius = CornerRadius(size.height / 2)
                val shift = if (pressed) 0f else lip
                drawRoundRect(bench.brassShadow, Offset(0f, shift), size, radius)
                drawRoundRect(bench.brassButton, cornerRadius = radius)
                drawRoundRect(
                    bench.ink,
                    Offset(half, half),
                    Size(size.width - ink, size.height - ink),
                    CornerRadius(size.height / 2 - half),
                    style = Stroke(ink),
                )
            }.padding(horizontal = 22.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides bench.onBrass) {
            leading?.invoke()
            Text(text, style = KnackTheme.type.button, color = bench.onBrass, textAlign = TextAlign.Center)
            trailing?.invoke()
        }
    }
}

/** The secondary button: an outlined pill on the mat. */
@Composable
fun BenchOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = KnackTheme.bench.ghostLine,
    textColor: Color = KnackTheme.bench.title,
    content: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier
            .defaultMinSize(minHeight = Bench.ButtonHeight)
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA }
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .border(InkWidth, color, CircleShape)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides color) {
            content?.invoke(this)
            Text(text, style = KnackTheme.type.button, color = textColor, textAlign = TextAlign.Center)
        }
    }
}

/** A square dark button for the top bar (close, sound). [icon] draws in the given color. */
@Composable
fun RoundBenchButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    icon: DrawScope.(Color) -> Unit,
) {
    val bench = KnackTheme.bench
    val shape = RoundedCornerShape(Bench.BarButtonRadius)
    Box(
        modifier
            .size(Bench.BarHeight)
            .clip(shape)
            .background(bench.card)
            .border(BarButtonLine, bench.cardLine, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(BarIcon)) { icon(bench.title) }
    }
}

/** The hint button: a brass coin with a light bulb and a caption under it. */
@Composable
fun HintButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val bench = KnackTheme.bench
    // No rectangular ripple: the coin itself goes down onto its lip while pressed, like a real button.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED_ALPHA }
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Canvas(Modifier.size(width = Bench.HintCoin, height = Bench.HintCoin + HintLip)) {
            val r = size.width / 2
            val top = if (pressed) HintLip.toPx() else 0f
            drawCircle(bench.brassShadow, r, Offset(r, r + HintLip.toPx()))
            drawCircle(bench.ink, r, Offset(r, r + top))
            drawCircle(bench.brassButton, r - InkWidth.toPx(), Offset(r, r + top))
            val groove = r - InkWidth.toPx() * COIN_GROOVE_INSET
            drawCircle(bench.brassShadow, groove, Offset(r, r + top), style = Stroke(2.dp.toPx()))
            drawBulb(Offset(r, r + top), size.width * BULB_FRACTION, Color.White, bench.ink)
        }
        Text(label, style = KnackTheme.type.smallBold, color = bench.title)
    }
}

/** The filled red badge with a shield for a critical step or a critical mistake. */
@Composable
fun CriticalBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    val feedback = KnackTheme.feedback
    val shape = RoundedCornerShape(Bench.BadgeRadius)
    Row(
        modifier
            .background(feedback.critical, shape)
            .border(2.dp, KnackTheme.bench.ink, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Canvas(Modifier.size(14.dp)) { drawShield(feedback.onCritical, feedback.critical) }
        Text(text, style = KnackTheme.type.smallBold, color = feedback.onCritical)
    }
}

/** A small rounded tag, e.g. "8 steps" or "−2". */
@Composable
fun BenchChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = KnackTheme.bench.help,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text,
        style = KnackTheme.type.smallBold,
        color = if (filled) KnackTheme.bench.ink else color,
        modifier =
            modifier
                .then(if (filled) Modifier.background(color, shape) else Modifier.border(1.5.dp, color, shape))
                .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** A section label on the mat: bold, sentence case, the help color. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = KnackTheme.type.label, color = KnackTheme.bench.help, modifier = modifier)
}

/**
 * The steps of a practice as short bars: done ones brass, the current one paper with a brass ring,
 * the rest faint. A critical step's bar has a red ring.
 */
@Composable
fun StepBeads(
    total: Int,
    current: Int,
    modifier: Modifier = Modifier,
    critical: Set<Int> = emptySet(),
    contentDescription: String? = null,
) {
    val bench = KnackTheme.bench
    val red = KnackTheme.feedback.critical
    // A finished bead fills left to right; with reduced motion it simply appears.
    val filled by animateFloatAsState(
        current.toFloat(),
        if (prefersReducedMotion()) snap() else tween(BEAD_FILL_MILLIS),
    )
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription?.let { this.contentDescription = it } },
        horizontalArrangement = Arrangement.spacedBy(Bench.PillGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(total) { i ->
            Canvas(Modifier.width(Bench.PillWidth).height(Bench.PillHeight)) {
                val radius = CornerRadius(size.height / 2)
                val base = if (i == current) bench.paper else bench.title.copy(alpha = FAINT_PILL_ALPHA)
                drawRoundRect(base, cornerRadius = radius)
                val done = (filled - i).coerceIn(0f, 1f)
                if (done > 0f) {
                    clipRect(right = size.width * done) { drawRoundRect(bench.brassButton, cornerRadius = radius) }
                }
                val ring =
                    when {
                        i in critical -> red
                        i == current -> bench.brassButton
                        else -> null
                    }
                ring?.let { drawRoundRect(it, cornerRadius = radius, style = Stroke(2.dp.toPx())) }
            }
        }
    }
}

private const val FAINT_PILL_ALPHA = 0.22f

private const val BEAD_FILL_MILLIS = 450
