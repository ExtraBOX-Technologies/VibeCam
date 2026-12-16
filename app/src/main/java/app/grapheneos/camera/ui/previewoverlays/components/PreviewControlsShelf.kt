package app.grapheneos.camera.ui.previewoverlays.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme
import app.grapheneos.camera.ui.core.theme.cameraColors

// Where a 4:3 preview ends: the black below it is the band every taller preview has to match,
// so the controls sit on a band that starts at the same height in every mode.
private const val SHELF_ASPECT_RATIO = 4f / 3f

/**
 * Darkens the part of a preview taller than 4:3 that runs under the shutter row, so the controls
 * there sit on the same band as below a 4:3 preview instead of floating over the picture. Draws
 * nothing when the preview is 4:3 or shorter.
 */
@Composable
internal fun PreviewControlsShelf(
    previewBounds: DpRect,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        val top = previewControlsShelfTop(previewBounds = previewBounds)
        val height = previewBounds.bottom - top

        if (height > 0.dp) {
            Box(
                modifier = Modifier
                    .offset(
                        x = previewBounds.left,
                        y = top,
                    )
                    .size(
                        width = previewBounds.right - previewBounds.left,
                        height = height,
                    )
                    .background(color = MaterialTheme.cameraColors.overlayScrim),
            )
        }
    }
}

/** The height, from the top of the overlay, at which the shelf under the controls begins. */
internal fun previewControlsShelfTop(previewBounds: DpRect): Dp {
    val width = previewBounds.right - previewBounds.left

    return previewBounds.top + width * SHELF_ASPECT_RATIO
}

@PreviewLightDark
@Composable
private fun PreviewControlsShelfPreview() {
    CameraPreviewTheme {
        PreviewControlsShelf(
            previewBounds = DpRect(
                left = 0.dp,
                top = 0.dp,
                right = 200.dp,
                bottom = 356.dp,
            ),
            modifier = Modifier.size(
                width = 200.dp,
                height = 360.dp,
            ),
        )
    }
}
