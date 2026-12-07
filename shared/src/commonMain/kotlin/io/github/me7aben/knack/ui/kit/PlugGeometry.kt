package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Where everything sits in the RJ45 plug scene, in design units (a 390 × 600 drawing scaled to fit).
 * Pure functions, so slot placement and hit-testing are tested without drawing anything.
 *
 * The plug is seen from above with pin 1 on the left; the cable jacket sits below it and the loose
 * wires fan out of it, each with a tip the learner drags into a slot.
 */
object PlugGeometry {
    val DesignSize = Size(390f, 600f)
    const val SLOTS = 8

    private const val FIRST_SLOT_X = 58f
    private const val SLOT_PITCH = 39f
    const val SLOT_TOP = 46f
    const val SLOT_BOTTOM = 226f
    const val SLOT_HALF_WIDTH = 15f
    val Body = Rect(34f, 20f, 356f, 256f)
    val Jacket = Offset(195f, 556f)

    /** How far (horizontally) a dropped tip may be from a slot and still snap into it. */
    const val MAGNET = 40f

    /** Below the plug, how far a dropped tip may be and still snap into a slot. */
    private const val MAGNET_BELOW = 40f

    /** How far beside a channel a press still picks up its wire. */
    private const val PICK_MARGIN = 3f

    /** The touch radius of a loose wire's tip, bigger than the drawn tip so a finger finds it. */
    const val TIP_TOUCH_RADIUS = 26f

    private const val FAN_CENTER_X = 195f
    private const val FAN_CENTER_Y = 470f
    private const val FAN_RADIUS_X = 150f
    private const val FAN_RADIUS_Y = 130f
    private const val FAN_SPREAD_DEGREES = 124f
    private const val HALF_TURN_DEGREES = 180f

    /** The x of slot [index] (0 is pin 1). */
    fun slotX(index: Int): Float = FIRST_SLOT_X + index * SLOT_PITCH

    /** The channel of slot [index], where a seated wire is drawn. */
    fun slotRect(index: Int): Rect =
        Rect(slotX(index) - SLOT_HALF_WIDTH, SLOT_TOP, slotX(index) + SLOT_HALF_WIDTH, SLOT_BOTTOM)

    /** Where a wire in slot [index] ends: the bottom of its channel. */
    fun slotEntry(index: Int): Offset = Offset(slotX(index), SLOT_BOTTOM)

    /**
     * Where the [position]-th of [count] loose wires waits, on an arc above the jacket so every tip is
     * reachable and none hides another.
     */
    fun fanTip(
        position: Int,
        count: Int = SLOTS,
    ): Offset {
        val step = if (count > 1) FAN_SPREAD_DEGREES / (count - 1) else 0f
        val degrees = -FAN_SPREAD_DEGREES / 2 + position * step
        val radians = degrees * PI.toFloat() / HALF_TURN_DEGREES
        return Offset(FAN_CENTER_X + sin(radians) * FAN_RADIUS_X, FAN_CENTER_Y - cos(radians) * FAN_RADIUS_Y)
    }

    /** The seated slot a press at [point] picks up, or null. */
    fun seatedSlotAt(
        point: Offset,
        slots: List<String?>,
    ): Int? =
        slots.indices.firstOrNull { i ->
            slots[i] != null &&
                abs(point.x - slotX(i)) < SLOT_HALF_WIDTH + PICK_MARGIN &&
                point.y in SLOT_TOP..SLOT_BOTTOM
        }

    /** The loose wire whose tip is under [point], closest first, or null. */
    fun tipAt(
        point: Offset,
        tips: Map<String, Offset>,
    ): String? =
        tips
            .filterValues { (it - point).getDistance() <= TIP_TOUCH_RADIUS }
            .minByOrNull { (_, tip) -> (tip - point).getDistanceSquared() }
            ?.key

    /**
     * The slot a tip dropped (or a tap made) at [point] snaps into: the nearest slot by x within
     * [magnet], as long as it is not far below the plug. Occupied slots count too; the caller swaps
     * the wires.
     */
    fun dropSlotAt(
        point: Offset,
        magnet: Float = MAGNET,
    ): Int? =
        (0..<SLOTS)
            .minBy { abs(point.x - slotX(it)) }
            .takeIf {
                abs(point.x - slotX(it)) <= magnet &&
                    point.y in Body.top - magnet..SLOT_BOTTOM + maxOf(MAGNET_BELOW, magnet)
            }

    /**
     * Drops [wire] into [slot]. The wire leaves its old slot; a wire already in [slot] moves to that
     * old slot, or back to the loose fan when [wire] came from it.
     */
    fun place(
        slots: List<String?>,
        wire: String,
        slot: Int,
    ): List<String?> {
        val from = slots.indexOf(wire)
        val displaced = slots[slot]
        return slots.toMutableList().apply {
            if (from >= 0) this[from] = displaced.takeIf { it != wire }
            this[slot] = wire
        }
    }

    /** Takes [wire] out of its slot, back to the loose fan. */
    fun remove(
        slots: List<String?>,
        wire: String,
    ): List<String?> = slots.map { if (it == wire) null else it }

    /** The first slot that does not hold its expected wire yet, for the hint; null when all are right. */
    fun nextSlotToFix(
        slots: List<String?>,
        correct: List<String>,
    ): Int? = correct.indices.firstOrNull { slots.getOrNull(it) != correct[it] }

    /** The transform that fits the design into [size]: scale and top-left offset, centered. */
    fun fit(size: Size): Pair<Float, Offset> {
        val scale = minOf(size.width / DesignSize.width, size.height / DesignSize.height)
        val offset = Offset((size.width - DesignSize.width * scale) / 2, (size.height - DesignSize.height * scale) / 2)
        return scale to offset
    }
}
