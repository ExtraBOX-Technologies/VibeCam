package app.grapheneos.camera.data.camera.model

/**
 * @param lensZoomRatios where each lens behind the camera takes over, ascending; empty when the
 * camera does not describe its lenses
 */
data class CameraZoom(
    val zoomRatio: Float,
    val linearZoom: Float,
    val minZoomRatio: Float,
    val maxZoomRatio: Float,
    val lensZoomRatios: List<Float> = emptyList(),
) {

    fun isAdjustable(): Boolean {
        return minZoomRatio > 0f && maxZoomRatio.isFinite() && minZoomRatio < maxZoomRatio
    }
}
