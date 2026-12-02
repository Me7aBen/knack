package io.github.me7aben.knack.ui.intro

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.intro_drag_hint
import io.github.me7aben.knack.resources.intro_loading
import io.github.me7aben.knack.resources.intro_model_view
import io.github.me7aben.knack.resources.intro_turn_left
import io.github.me7aben.knack.resources.intro_turn_right
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/**
 * The model on a turntable, square: drag sideways to turn it, and tap a numbered marker to open that
 * point. Markers show only where the point faces the learner in the picture on screen.
 */
@Composable
internal fun TurntableViewer(
    intro: Intro,
    images: TurntableImages,
    state: TurntableState,
    tour: IntroTour,
    language: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val table = images.turntable
    val frame = table?.frameAt(state.position) ?: 0
    LaunchedEffect(table != null) { if (table != null) state.swingHint() }
    val turnLeft = stringResource(Res.string.intro_turn_left)
    val turnRight = stringResource(Res.string.intro_turn_right)
    BoxWithConstraints(
        modifier
            .aspectRatio(1f)
            .semantics {
                customActions =
                    listOf(
                        CustomAccessibilityAction(turnLeft) { true.also { state.turnBy(-QUARTER) } },
                        CustomAccessibilityAction(turnRight) { true.also { state.turnBy(QUARTER) } },
                    )
            }.pointerInput(state) { dragToTurn(state, FrameDrag.toPx()) },
    ) {
        val side = maxWidth
        TurntablePlate()
        images.pictureFor(frame)?.let { picture ->
            val degrees = frame * FULL_TURN / (table?.size ?: 1)
            Image(
                picture,
                contentDescription = stringResource(Res.string.intro_model_view, degrees),
                modifier = Modifier.fillMaxSize().testTag("intro-model"),
                contentScale = ContentScale.Fit,
            )
        } ?: Text(
            stringResource(Res.string.intro_loading),
            style = KnackTheme.type.help,
            color = KnackTheme.bench.help,
            modifier = Modifier.align(Alignment.Center),
        )
        if (table != null && images.pictureFor(frame) != null) {
            intro.hotspots.forEach { hotspot ->
                val spot = table.spot(frame, hotspot.id) ?: return@forEach
                HotspotMarker(
                    number = tour.numberOf(hotspot.id),
                    label = hotspot.label.forLanguage(language),
                    seen = hotspot.id in tour.seen,
                    selected = hotspot.id == tour.selected,
                    onClick = { onOpen(hotspot.id) },
                    modifier =
                        Modifier
                            .offset(side * spot.x - MarkerTouch / 2, side * spot.y - MarkerTouch / 2)
                            .testTag("intro-spot-${hotspot.id}"),
                )
            }
        }
        AnimatedVisibility(
            table != null && !state.touched,
            Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
            exit = fadeOut(),
        ) {
            DragHint()
        }
    }
}

/** Turns with a horizontal drag, and keeps the finger's speed when it lets go. */
private suspend fun PointerInputScope.dragToTurn(
    state: TurntableState,
    pixelsPerFrame: Float,
) {
    val tracker = VelocityTracker()
    detectHorizontalDragGestures(
        onDragStart = {
            tracker.resetTracking()
            state.grab()
        },
        onDragEnd = { state.release(tracker.calculateVelocity().x / pixelsPerFrame) },
        onDragCancel = { state.release(0f) },
    ) { change, dx ->
        tracker.addPosition(change.uptimeMillis, change.position)
        change.consume()
        state.dragBy(dx / pixelsPerFrame)
    }
}

/** The round plate the model stands on: a soft shadow on the mat. */
@Composable
private fun TurntablePlate() {
    val bench = KnackTheme.bench
    Canvas(Modifier.fillMaxSize()) {
        val width = size.width * PLATE_WIDTH
        val height = width * PLATE_FLATNESS
        drawOval(
            bench.card,
            Offset((size.width - width) / 2, size.height * PLATE_TOP),
            Size(width, height),
        )
    }
}

@Composable
private fun DragHint() {
    val bench = KnackTheme.bench
    Text(
        "←  " + stringResource(Res.string.intro_drag_hint) + "  →",
        style = KnackTheme.type.smallBold,
        color = bench.title,
        modifier =
            Modifier
                .testTag("intro-drag-hint")
                .background(bench.card, HintShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** How far a finger moves to turn the model by one frame (10 degrees). */
private val FrameDrag: Dp = 14.dp

/** A quarter of a turn, for the buttons and the screen reader's actions. */
private const val QUARTER = 9
private const val FULL_TURN = 360
private const val PLATE_WIDTH = 0.78f
private const val PLATE_FLATNESS = 0.22f
private const val PLATE_TOP = 0.80f
private val HintShape = RoundedCornerShape(10.dp)
