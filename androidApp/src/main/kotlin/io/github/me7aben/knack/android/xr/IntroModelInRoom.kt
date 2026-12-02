package io.github.me7aben.knack.android.xr

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.xr.compose.subspace.ExperimentalSpatialGltfModelApi
import androidx.xr.compose.subspace.SpatialGltfModel
import androidx.xr.compose.subspace.SpatialGltfModelSource
import androidx.xr.compose.subspace.SubspaceComposable
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.offset
import androidx.xr.compose.subspace.layout.rotate
import androidx.xr.compose.subspace.layout.size
import androidx.xr.compose.subspace.rememberSpatialGltfModelState
import java.nio.file.Paths

// Beside the panel's right edge (the panel is 1280 dp wide), a little closer to the learner, so it
// stands against the room and never covers the app.
private val ModelSize = 340.dp
private val ModelRight = 770.dp
private val ModelDown = 40.dp
private val ModelForward = 60.dp
private const val TURN_MILLIS = 24_000
private const val FULL_TURN = 360f

/**
 * The intro's real 3D model (`assets/models/<name>.glb`), standing in the room next to the app's
 * panel while the intro shows: it turns slowly on its own and the learner can grab it and move it.
 * The points are still opened on the panel. If the model cannot be loaded nothing is shown.
 */
@OptIn(ExperimentalSpatialGltfModelApi::class)
@Composable
@SubspaceComposable
internal fun IntroModelInRoom(name: String) {
    val state = rememberSpatialGltfModelState(SpatialGltfModelSource.fromPath(Paths.get("models", "$name.glb")))
    val yaw by rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing)),
    )
    SpatialGltfModel(
        state = state,
        modifier =
            SubspaceModifier
                .offset(x = ModelRight, y = -ModelDown, z = ModelForward)
                .size(ModelSize)
                .movable()
                .rotate(yaw = yaw),
    )
}
