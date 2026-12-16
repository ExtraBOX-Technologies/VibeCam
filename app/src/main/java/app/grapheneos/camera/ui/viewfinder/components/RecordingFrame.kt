package app.grapheneos.camera.ui.viewfinder.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors

private val FRAME_WIDTH = 3.dp

@Composable
internal fun RecordingFrame(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.border(
            width = FRAME_WIDTH,
            color = MaterialTheme.cameraColors.recording,
        ),
    )
}

@PreviewLightDark
@Composable
private fun RecordingFramePreview() {
    CameraPreviewTheme {
        RecordingFrame(modifier = Modifier.size(width = 120.dp, height = 160.dp))
    }
}
