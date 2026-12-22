package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.motion.FADE_IN
import app.grapheneos.camera.ui.components.motion.FADE_OUT
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconButtonColors
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButton
import app.grapheneos.camera.ui.components.overlayiconbutton.OverlayIconToggleButtonColors
import app.grapheneos.camera.ui.core.preview.CameraPreviewColumn
import app.grapheneos.camera.ui.core.theme.cameraColors

private val HORIZONTAL_PADDING = 16.dp

/**
 * The row under the mode tabs: quick settings at the start, which a recording cannot use. At the
 * end, the button that sends the last capture to a nearby device, or the microphone toggle while
 * a recording with sound runs.
 */
@Composable
internal fun ViewfinderBottomRow(
    isVideoMode: Boolean,
    showsMuteToggle: Boolean,
    isMuted: Boolean,
    showsNearbyShare: Boolean,
    onQuickSettingsClick: () -> Unit,
    onMuteToggleClick: () -> Unit,
    onNearbyShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HORIZONTAL_PADDING),
    ) {
        AnimatedVisibility(
            visible = !showsMuteToggle,
            enter = FADE_IN,
            exit = FADE_OUT,
        ) {
            QuickSettingsButton(
                isVideoMode = isVideoMode,
                onClick = onQuickSettingsClick,
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Box {
            androidx.compose.animation.AnimatedVisibility(
                visible = showsNearbyShare && !showsMuteToggle,
                enter = FADE_IN,
                exit = FADE_OUT,
            ) {
                NearbyShareButton(onClick = onNearbyShareClick)
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = showsMuteToggle,
                enter = FADE_IN,
                exit = FADE_OUT,
            ) {
                MuteToggle(
                    isMuted = isMuted,
                    onClick = onMuteToggleClick,
                )
            }
        }
    }
}

@Composable
private fun QuickSettingsButton(
    isVideoMode: Boolean,
    onClick: () -> Unit,
) {
    val description = when {
        isVideoMode -> stringResource(R.string.quick_settings_video_title)
        else -> stringResource(R.string.quick_settings_photo_title)
    }

    OverlayIconButton(
        onClick = onClick,
        icon = Icons.Outlined.Tune,
        modifier = Modifier.semantics { contentDescription = description },
        colors = controlColors(),
    )
}

@Composable
private fun NearbyShareButton(onClick: () -> Unit) {
    val description = stringResource(R.string.send_nearby)

    OverlayIconButton(
        onClick = onClick,
        icon = Icons.Outlined.WifiTethering,
        modifier = Modifier.semantics { contentDescription = description },
        colors = controlColors(),
    )
}

@Composable
private fun MuteToggle(
    isMuted: Boolean,
    onClick: () -> Unit,
) {
    val description = when {
        isMuted -> stringResource(R.string.unmute_audio)
        else -> stringResource(R.string.mute_audio)
    }

    OverlayIconToggleButton(
        checked = isMuted,
        onCheckedChange = { onClick() },
        icon = Icons.Outlined.Mic,
        checkedIcon = Icons.Outlined.MicOff,
        modifier = Modifier.semantics { contentDescription = description },
        colors = OverlayIconToggleButtonColors.fromTheme().copy(buttonColors = controlColors()),
    )
}

@Composable
private fun controlColors(): OverlayIconButtonColors {
    val cameraColors = MaterialTheme.cameraColors

    return OverlayIconButtonColors(
        containerColor = cameraColors.controlContainer,
        contentColor = cameraColors.onControlContainer,
    )
}

@PreviewLightDark
@Composable
private fun ViewfinderBottomRowPreview() {
    CameraPreviewColumn {
        ViewfinderBottomRow(
            isVideoMode = true,
            showsMuteToggle = false,
            isMuted = false,
            showsNearbyShare = true,
            onQuickSettingsClick = {},
            onMuteToggleClick = {},
            onNearbyShareClick = {},
        )
        ViewfinderBottomRow(
            isVideoMode = true,
            showsMuteToggle = true,
            isMuted = false,
            showsNearbyShare = true,
            onQuickSettingsClick = {},
            onMuteToggleClick = {},
            onNearbyShareClick = {},
        )
        ViewfinderBottomRow(
            isVideoMode = true,
            showsMuteToggle = true,
            isMuted = true,
            showsNearbyShare = false,
            onQuickSettingsClick = {},
            onMuteToggleClick = {},
            onNearbyShareClick = {},
        )
    }
}
