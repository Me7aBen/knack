package io.github.me7aben.knack.intro

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.math.abs

/** Where a marked point is on one frame: [x] and [y] are fractions of the frame from its top left. */
@Serializable
data class FrameSpot(
    val x: Float,
    val y: Float,
    val visible: Boolean,
)

/** One picture of the turntable and where each point of the model shows on it. */
@Serializable
data class TurntableFrame(
    val frame: Int,
    val hotspots: Map<String, FrameSpot>,
)

/**
 * A bundled 3D model as a turntable: pictures of it turning a full circle, frame 0 seen from the front,
 * and on each picture the position of every marked point. Turning right shows the next frames.
 */
class Turntable(
    val frames: List<TurntableFrame>,
) {
    val size: Int get() = frames.size

    /** The frame for a turn of [position] frames from the front (any number, wrapped around the circle). */
    fun frameAt(position: Int): Int = if (size == 0) 0 else position.mod(size)

    /** Where [hotspot] shows on [frame], or null when it is hidden behind the model there. */
    fun spot(
        frame: Int,
        hotspot: String,
    ): FrameSpot? =
        frames
            .getOrNull(frameAt(frame))
            ?.hotspots
            ?.get(hotspot)
            ?.takeIf { it.visible }

    /**
     * The turn, counted from [from], that shows [hotspot] most squarely: the frame deepest inside the
     * arc of frames that show it, the closest one on a tie. Null if no frame shows it.
     */
    fun bestView(
        hotspot: String,
        from: Int,
    ): Int? {
        val showing = (0 until size).filter { spot(it, hotspot) != null }
        if (showing.isEmpty()) return null
        val depth = showing.associateWith { frame -> depthInside(frame) { spot(it, hotspot) != null } }
        val deepest = depth.values.max()
        return showing
            .filter { depth[it] == deepest }
            .map { from + shortestTurn(frameAt(from), it) }
            .minBy { abs(it - from) }
    }

    /** How many frames either way [frame] stays inside the frames where [shows] holds. */
    private fun depthInside(
        frame: Int,
        shows: (Int) -> Boolean,
    ): Int = (1..size / 2).firstOrNull { !shows(frame + it) || !shows(frame - it) } ?: size

    /** How many frames [to] is from [from] going the short way round: negative to the left. */
    fun shortestTurn(
        from: Int,
        to: Int,
    ): Int {
        val ahead = (to - from).mod(size.coerceAtLeast(1))
        return if (ahead <= size / 2) ahead else ahead - size
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** The model's folder among the app's files; frames are `turntable_00.webp`, `turntable_01.webp`… */
        fun folder(model: String): String = "files/models/$model"

        fun framePath(
            model: String,
            frame: Int,
        ): String = "${folder(model)}/turntable_${frame.toString().padStart(2, '0')}.webp"

        fun spotsPath(model: String): String = "${folder(model)}/turntable_hotspots.json"

        /** The turntable in [text] (`turntable_hotspots.json`), frames in order, or null if it cannot be read. */
        fun parse(text: String): Turntable? =
            try {
                Turntable(json.decodeFromString<List<TurntableFrame>>(text).sortedBy { it.frame })
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
