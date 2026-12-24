package app.grapheneos.camera.data.camera.model

data class CameraExposure(
    val compensationIndex: Int,
    val compensationRange: IntRange,
    val compensationStep: Float,
    val isCompensationSupported: Boolean,
    val isTemporary: Boolean = false,
) {

    fun isCompensated(): Boolean {
        return compensationIndex != 0
    }

    fun isManual(): Boolean {
        return isCompensated() && !isTemporary
    }

    fun isAdjustable(): Boolean {
        return isCompensationSupported && compensationRange.first < compensationRange.last &&
            compensationStep.isFinite() && compensationStep > 0f
    }
}
