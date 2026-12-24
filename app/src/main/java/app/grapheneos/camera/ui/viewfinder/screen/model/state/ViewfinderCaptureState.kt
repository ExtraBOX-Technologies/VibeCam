package app.grapheneos.camera.ui.viewfinder.screen.model.state

import app.grapheneos.camera.data.media.model.CapturedItem
import kotlin.time.Duration
import kotlinx.coroutines.Deferred

data class ViewfinderCaptureState(
    val result: ViewfinderCaptureResult? = null,
    val isShutterHeld: Boolean = false,
    val isTakingPicture: Boolean = false,
    /** The shutter was pressed again before the camera was done with the picture being taken. */
    val isNextPictureRequested: Boolean = false,
    val isSavingPicture: Boolean = false,
    /** In shutter order. Each save resolves to its own item, or null on failure. */
    val pendingPictures: List<Deferred<CapturedItem?>> = emptyList(),
    val selfTimerRemaining: Duration? = null,
) {

    val unsavedPictures: Int
        get() = pendingPictures.size

    fun hasResult(): Boolean {
        return result != null
    }

    fun isSelfTimerRunning(): Boolean {
        return selfTimerRemaining != null
    }
}
