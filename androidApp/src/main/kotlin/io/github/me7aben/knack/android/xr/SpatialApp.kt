package io.github.me7aben.knack.android.xr

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.platform.LocalSpatialConfiguration
import androidx.xr.compose.platform.requestFullSpace
import androidx.xr.compose.platform.requestHomeSpace
import androidx.xr.compose.spatial.Orbiter
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.width
import androidx.xr.compose.unit.DpVolumeSize
import io.github.me7aben.knack.App
import io.github.me7aben.knack.android.R
import io.github.me7aben.knack.intro.IntroShowing
import kotlinx.coroutines.launch

// Roughly a landscape tablet: the practice screens stay readable without leaning in.
private val PanelWidth = 1280.dp
private val PanelHeight = 800.dp
private val PanelMinimumSize = DpVolumeSize(640.dp, 480.dp, 0.dp)

/**
 * Root of the Android app. On an XR headset in full space it shows [App] inside a movable,
 * resizable spatial panel, and while a kit's intro is open, its 3D model in the room beside it;
 * everywhere else (phones, tablets, XR home space) it shows [App] as is.
 */
@Composable
fun SpatialApp(activity: ComponentActivity) {
    val scope = rememberCoroutineScope()
    val introModel by IntroShowing.model.collectAsState()
    if (LocalSpatialCapabilities.current.isSpatialUiEnabled) {
        Subspace {
            SpatialPanel(
                modifier =
                    SubspaceModifier
                        .width(PanelWidth)
                        .height(PanelHeight)
                        .movable()
                        .resizable(minimumSize = PanelMinimumSize),
            ) {
                App()
                Orbiter(position = OrbiterPosition.TopEnd()) {
                    SpaceToggleButton(label = stringResource(R.string.xr_home_space)) {
                        scope.launch { activity.requestHomeSpace() }
                    }
                }
            }
            // After the panel, so the panel keeps its place (and the app its state) when the model comes and goes.
            introModel?.let { IntroModelInRoom(it) }
        }
    } else {
        Box {
            App()
            // Only XR headsets can switch space; phones and tablets never show this button.
            if (LocalSpatialConfiguration.current.hasXrSpatialFeature) {
                SpaceToggleButton(
                    label = stringResource(R.string.xr_full_space),
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(8.dp),
                ) {
                    scope.launch { activity.requestFullSpace() }
                }
            }
        }
    }
}

@Composable
private fun SpaceToggleButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(onClick = onClick, modifier = modifier) {
        Text(label)
    }
}
