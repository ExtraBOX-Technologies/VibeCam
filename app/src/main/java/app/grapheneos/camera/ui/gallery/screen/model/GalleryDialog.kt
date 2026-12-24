package app.grapheneos.camera.ui.gallery.screen.model

import app.grapheneos.camera.data.media.model.CapturedItem

internal sealed interface GalleryDialog {

    data class DeleteConfirmation(
        val item: CapturedItem,
    ) : GalleryDialog

    data object PlaybackSpeed : GalleryDialog
}
