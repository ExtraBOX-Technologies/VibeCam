package app.grapheneos.camera.ui.camerascreen

import androidx.compose.ui.geometry.Rect

/**
 * How far down the recording timer, centred across [areaWidth], must start to clear [cutout]:
 * the cutout's bottom edge when it reaches into the timer's horizontal span, otherwise zero, so a
 * corner cutout leaves the timer where it was.
 */
internal fun timerCutoutClearance(
    cutout: Rect,
    areaWidth: Float,
    timerHalfWidth: Float,
): Float {
    val center = areaWidth / 2f
    val overlapsTimer = cutout.left < center + timerHalfWidth &&
        cutout.right > center - timerHalfWidth

    return when {
        cutout.isEmpty || !overlapsTimer -> 0f
        else -> cutout.bottom.coerceAtLeast(0f)
    }
}
