package io.github.me7aben.knack.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.plug_cable_print
import io.github.me7aben.knack.resources.plug_pin_empty
import io.github.me7aben.knack.resources.plug_pin_state
import io.github.me7aben.knack.resources.plug_place
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.VerdictFeedback
import io.github.me7aben.knack.ui.interaction.isMistake
import io.github.me7aben.knack.ui.interaction.shake
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.kit.PlugGeometry as G

/** A wire being dragged: which one, where the finger is (design units) and the slot it came from. */
internal data class WireDrag(
    val wire: String,
    val touch: Offset,
    val fromSlot: Int?,
)

/** What the plug's touch is doing right now, read by the drawing. */
@Stable
internal class PlugTouch {
    var drag by mutableStateOf<WireDrag?>(null)
    var selected by mutableStateOf<String?>(null)

    /** Tap-to-place while the finger is down: the selected wire and the slot it would go to. */
    var preview by mutableStateOf<Pair<String, Int>?>(null)

    /** [SceneTouch.LIFT_DP] in pixels, set once the density is known. */
    var liftPx by mutableFloatStateOf(0f)

    /** The wire and slot the ghost shows: where a drag would land, or the tap-to-place preview. */
    fun ghost(scale: Float): Pair<String, Int>? =
        drag?.let { d -> G.dropSlotAt(SceneTouch.lifted(d.touch, liftPx, scale))?.let { d.wire to it } } ?: preview
}

/**
 * The RJ45 plug seen from above: put each loose wire into a slot, pin 1 on the left. Drag a wire's
 * tip (it rides above the finger, and a ghost shows the slot it will land in), or tap a wire and
 * then a slot. A seated wire can be dragged to another slot (the wires swap) or out again, and a
 * long press takes it out. While a wire is picked up or selected, every empty slot glows.
 * [slots] holds the wire id in each slot (null = empty) and every change goes to
 * [onSlotsChange]; the caller decides when the order is checked.
 *
 * After a check, [slotMarks] marks slots (orange outline and a "!" triangle for a common mistake)
 * and [checked] draws a tick on the other seated slots. [highlightSlot] is the slot a hint points at.
 * [wires] gives the label and colors of each wire, in the order they wait on the fan.
 */
@Composable
fun Rj45PlugScene(
    wires: List<OrderItem>,
    slots: List<String?>,
    onSlotsChange: (List<String?>) -> Unit,
    modifier: Modifier = Modifier,
    slotMarks: Map<Int, Mark> = emptyMap(),
    checked: Boolean = false,
    highlightSlot: Int? = null,
    enabled: Boolean = true,
) {
    val touch = remember { PlugTouch() }
    val feedback = rememberFeedback()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(slotMarks) { if (slotMarks.values.any { it.isMistake }) shakeX.shake() }
    VerdictFeedback(slotMarks.mapKeys { (slot, _) -> "slot-$slot" })

    val byId = wires.associateBy { it.id }
    val fanTips = wires.mapIndexed { i, wire -> wire.id to G.fanTip(i, wires.size) }.toMap()
    val looseTips = fanTips.filterKeys { it !in slots && it != touch.drag?.wire }
    val seat: (List<String?>) -> Unit = {
        touch.selected = null
        onSlotsChange(it)
        feedback.play(FeedbackEvent.Tick)
    }
    val text = rememberTextMeasurer(SceneText.CACHE)
    val correct = KnackTheme.feedback.correct
    val description = sceneDescription(slots, byId)
    val actions = placeActions(wires, slots, seat)
    val print = stringResource(Res.string.plug_cable_print)

    Canvas(
        modifier
            .semantics {
                contentDescription = description
                customActions = actions
            }.plugInput(enabled, touch, slots, looseTips, onTakeOut = onSlotsChange, onSeat = seat),
    ) {
        val (scale, offset) = G.fit(size)
        val dragged = touch.drag
        val ghost = touch.ghost(scale)
        val active = dragged?.wire ?: touch.preview?.first ?: touch.selected
        withTransform({
            translate(offset.x, offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            for ((i, id) in slots.withIndex()) {
                val wire = id?.let(byId::get)
                if (wire != null && id != dragged?.wire) drawWire(G.slotEntry(i), wire, lifted = false, seated = true)
            }
            val look = PlugLook(slots, byId, dragged?.wire, slotMarks, checked, highlightSlot, shakeX.value, correct)
            drawPlug(look, text, glowEmpty = active != null, selectedWire = touch.selected)
            ghost?.let { (wire, slot) -> byId[wire]?.let { drawSlotGhost(slot, it) } }
            for ((id, tip) in looseTips) {
                byId[id]?.let { drawWire(tip, it, lifted = false, seated = false, selected = id == touch.selected) }
            }
            dragged?.let { d ->
                byId[d.wire]?.let {
                    val tip = SceneTouch.lifted(d.touch, touch.liftPx, scale)
                    drawWire(tip, it, lifted = true, seated = false)
                    drawLeader(d.touch, tip)
                }
            }
            drawJacket(text, print)
        }
    }
}

/**
 * The plug's gestures. On a wire (a loose tip or a seated one): a tap selects it, a drag carries it
 * lifted above the finger into the slot under its ghost (or out of the plug), and a long press on a
 * seated wire takes it out. On the plug with a wire selected: the wire goes to the nearest slot
 * within a finger's reach of the tap, previewed by the ghost while the finger is down.
 */
@Composable
private fun Modifier.plugInput(
    enabled: Boolean,
    touch: PlugTouch,
    slots: List<String?>,
    looseTips: Map<String, Offset>,
    onTakeOut: (List<String?>) -> Unit,
    onSeat: (List<String?>) -> Unit,
): Modifier {
    val haptic = rememberHaptics()
    val currentSlots by rememberUpdatedState(slots)
    val currentTips by rememberUpdatedState(looseTips)
    val takeOut by rememberUpdatedState(onTakeOut)
    val seat by rememberUpdatedState(onSeat)
    return pointerInput(enabled) {
        if (!enabled) return@pointerInput
        touch.liftPx = SceneTouch.LIFT_DP.dp.toPx()
        val reach = SceneTouch.TOUCH_TARGET_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown()
            val (scale, offset) = G.fit(size.toSize())
            val toDesign = { p: Offset -> (p - offset) / scale }
            val point = toDesign(down.position)
            val seated = G.seatedSlotAt(point, currentSlots)
            val loose = G.tipAt(point, currentTips)
            val wire = loose ?: seated?.let { currentSlots[it] }
            if (wire == null) {
                placeSelected(
                    down,
                    touch,
                    reach / scale,
                    toDesign,
                ) { selected, slot -> seat(G.place(currentSlots, selected, slot)) }
                return@awaitEachGesture
            }
            down.consume()
            val fromSlot = if (loose == null) seated else null
            val pressed = pressOutcome(down, viewConfiguration.touchSlop, viewConfiguration.longPressTimeoutMillis)
            val at = toDesign(pressed.position)
            when {
                pressed.press == Press.Tap -> touch.selected = if (touch.selected == wire) null else wire
                pressed.press == Press.LongPress && fromSlot != null -> {
                    haptic.perform(Haptic.Selection)
                    takeOut(G.remove(currentSlots, wire))
                }
                else -> {
                    haptic.perform(Haptic.Selection)
                    val slot = dragWire(down, WireDrag(wire, at, fromSlot), touch, scale, toDesign)
                    when {
                        slot != null -> seat(G.place(currentSlots, wire, slot))
                        fromSlot != null -> takeOut(G.remove(currentSlots, wire))
                    }
                }
            }
        }
    }
}

/** With a wire selected, a tap on the plug puts it in the slot within reach ([onPlace] gets both). */
private suspend fun AwaitPointerEventScope.placeSelected(
    down: PointerInputChange,
    touch: PlugTouch,
    reach: Float,
    toDesign: (Offset) -> Offset,
    onPlace: (String, Int) -> Unit,
) {
    val selected = touch.selected ?: return
    tapSlot(down, selected, touch, reach, toDesign)?.let { onPlace(selected, it) }
}

/** Carries a wire with the finger; returns the slot under its ghost on release, or null. */
private suspend fun AwaitPointerEventScope.dragWire(
    down: PointerInputChange,
    start: WireDrag,
    touch: PlugTouch,
    scale: Float,
    toDesign: (Offset) -> Offset,
): Int? {
    touch.drag = start
    drag(down.id) { change ->
        touch.drag = touch.drag?.copy(touch = toDesign(change.position))
        change.consume()
    }
    val last = touch.drag ?: return null
    touch.drag = null
    return G.dropSlotAt(SceneTouch.lifted(last.touch, touch.liftPx, scale))
}

/** Tap-to-place with [selected] chosen: previews the slot under the finger and returns it on release. */
private suspend fun AwaitPointerEventScope.tapSlot(
    down: PointerInputChange,
    selected: String,
    touch: PlugTouch,
    reach: Float,
    toDesign: (Offset) -> Offset,
): Int? {
    var slot = G.dropSlotAt(toDesign(down.position), reach) ?: return null
    down.consume()
    touch.preview = selected to slot
    var pressed = true
    while (pressed) {
        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
        pressed = change.pressed
        if (pressed) {
            G.dropSlotAt(toDesign(change.position), reach)?.let {
                slot = it
                touch.preview = selected to it
            }
        }
        change.consume()
    }
    touch.preview = null
    return slot
}

@Composable
private fun sceneDescription(
    slots: List<String?>,
    byId: Map<String, OrderItem>,
): String {
    val empty = stringResource(Res.string.plug_pin_empty)
    return slots
        .mapIndexed { i, id -> stringResource(Res.string.plug_pin_state, i + 1, id?.let { byId[it]?.label } ?: empty) }
        .joinToString(". ")
}

/**
 * Screen-reader actions: put the first loose wire on any pin. Each action moves one wire, so a
 * screen-reader user seats all eight in order without dragging.
 */
@Composable
private fun placeActions(
    wires: List<OrderItem>,
    slots: List<String?>,
    onChange: (List<String?>) -> Unit,
): List<CustomAccessibilityAction> {
    val next = wires.firstOrNull { it.id !in slots } ?: return emptyList()
    return (0..<G.SLOTS).map { slot ->
        CustomAccessibilityAction(stringResource(Res.string.plug_place, next.label, slot + 1)) {
            onChange(G.place(slots, next.id, slot))
            true
        }
    }
}

internal fun IntSize.toSize() = Size(width.toFloat(), height.toFloat())
