package app.grapheneos.camera.ui.viewfinder.screen.model.state

import kotlin.time.Duration

data class ViewfinderCaptureState(
    val result: ViewfinderCaptureResult? = null,
    val isShutterHeld: Boolean = false,
    val isTakingPicture: Boolean = false,
    /** The shutter was pressed again before the camera was done with the picture being taken. */
    val isNextPictureRequested: Boolean = false,
    val isSavingPicture: Boolean = false,
    /** Pictures taken but not stored yet, so the last captured item is still an older one. */
    val unsavedPictures: Int = 0,
    val selfTimerRemaining: Duration? = null,
) {

    fun hasResult(): Boolean {
        return result != null
    }

    fun isSelfTimerRunning(): Boolean {
        return selfTimerRemaining != null
    }
}
