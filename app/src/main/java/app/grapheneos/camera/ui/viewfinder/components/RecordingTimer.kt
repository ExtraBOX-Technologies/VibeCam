package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.components.timerchip.TimerChip
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.viewfinder.screen.model.ui.RecordingUiModel
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun RecordingTimer(
    recording: RecordingUiModel,
    modifier: Modifier = Modifier,
) {
    val pausedLabel = stringResource(R.string.recording_paused)

    TimerChip(
        elapsed = recording.elapsed,
        modifier = modifier,
        label = pausedLabel.takeIf { recording.isPaused },
        isLive = !recording.isPaused,
    )
}

@PreviewLightDark
@Composable
private fun RecordingTimerPreview() {
    CameraPreviewTheme {
        RecordingTimer(
            recording = RecordingUiModel(
                isActive = true,
                isPaused = true,
                timerVisible = true,
                elapsed = 12.seconds,
            ),
        )
    }
}
