package app.grapheneos.camera.ui.viewfinder.components.dialog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import app.grapheneos.camera.R
import app.grapheneos.camera.ui.core.preview.CameraPreviewTheme

@Composable
internal fun VibePhotosMissingDialog(
    onInstallClick: () -> Unit,
    onOtherAppsClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.vibe_photos_missing_title)) },
        text = { Text(text = stringResource(R.string.vibe_photos_missing_message)) },
        confirmButton = {
            TextButton(onClick = onInstallClick) {
                Text(text = stringResource(R.string.vibe_photos_install))
            }
        },
        dismissButton = {
            TextButton(onClick = onOtherAppsClick) {
                Text(text = stringResource(R.string.share_with_other_apps))
            }
        },
    )
}

@PreviewLightDark
@Composable
private fun VibePhotosMissingDialogPreview() {
    CameraPreviewTheme {
        VibePhotosMissingDialog(
            onInstallClick = {},
            onOtherAppsClick = {},
            onDismiss = {},
        )
    }
}
