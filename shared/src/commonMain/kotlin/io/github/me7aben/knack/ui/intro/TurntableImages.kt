package io.github.me7aben.knack.ui.intro

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import io.github.me7aben.knack.intro.Turntable
import io.github.me7aben.knack.resources.Res
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.MissingResourceException
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * The pictures of a bundled model's turntable, read from the app's files: the hotspot data first,
 * then the frames from the front outwards both ways, so the first drags already have pictures.
 */
@Stable
internal class TurntableImages {
    var turntable by mutableStateOf<Turntable?>(null)
        internal set

    /** One entry per frame: null until it is decoded. */
    val frames = mutableStateListOf<ImageBitmap?>()

    /** True when the data could not be read: the intro then works from its list alone. */
    var failed by mutableStateOf(false)
        internal set

    /** The picture for [frame], or the closest one already decoded. */
    fun pictureFor(frame: Int): ImageBitmap? {
        val size = frames.size
        if (size == 0) return null
        return (0..size / 2)
            .flatMap { listOf(frame + it, frame - it) }
            .firstNotNullOfOrNull { frames[it.mod(size)] }
    }
}

/** The turntable of [model], loading in the background; [read] reads one of the app's files. */
@Composable
internal fun rememberTurntableImages(
    model: String,
    read: suspend (String) -> ByteArray = { Res.readBytes(it) },
): TurntableImages {
    val images = remember(model) { TurntableImages() }
    LaunchedEffect(images) {
        val table = readOrNull(read, Turntable.spotsPath(model))?.let { Turntable.parse(it.decodeToString()) }
        if (table == null || table.size == 0) {
            images.failed = true
            return@LaunchedEffect
        }
        images.frames.addAll(List(table.size) { null })
        images.turntable = table
        frontFirst(table.size).forEach { frame ->
            images.frames[frame] =
                withContext(Dispatchers.Default) {
                    readOrNull(read, Turntable.framePath(model, frame))?.let(::decodeOrNull)
                }
        }
    }
    return images
}

/** The bytes of [path], or null when the app has no such file. */
private suspend fun readOrNull(
    read: suspend (String) -> ByteArray,
    path: String,
): ByteArray? =
    try {
        read(path)
    } catch (_: MissingResourceException) {
        null
    }

/** The picture in [bytes], or null when it cannot be decoded. */
private fun decodeOrNull(bytes: ByteArray): ImageBitmap? =
    try {
        bytes.decodeToImageBitmap()
    } catch (_: IllegalArgumentException) {
        null
    }

/** 0, 1, last, 2, last - 1…: every frame once, the front ones first. */
internal fun frontFirst(size: Int): List<Int> =
    (0..size / 2).flatMap { listOf(it, (size - it).mod(size)) }.distinct().filter { it < size }
