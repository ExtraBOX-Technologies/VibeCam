package app.grapheneos.camera.data.camera.model

import org.junit.Assert.assertEquals
import org.junit.Test

class TapLightTest {
    private val exposure = CameraExposure(
        compensationIndex = 0,
        compensationRange = -12..12,
        compensationStep = 1f / 6,
        isCompensationSupported = true,
    )

    @Test
    fun shadedBoxAndBrightWindow_requestOppositeAdjustments() {
        val pixels = windowAndBox()
        val box = TapLight.measure(pixels = pixels, x = 0.5f, y = 0.5f)
        val window = TapLight.measure(pixels = pixels, x = 0f, y = 0f)

        assertEquals(9, box.compensationIndex(exposure))
        assertEquals(-5, window.compensationIndex(exposure))
    }

    @Test
    fun uniformLightAndWellExposedMidtones_keepNativeMetering() {
        val pixels = IntArray(SIZE * SIZE) { SHADE }
        val dark = TapLight.measure(pixels = pixels, x = 1f, y = 1f)
        assertEquals(0, dark.compensationIndex(exposure))

        val neutral = TapLight.measure(pixels = windowAndBox(NEUTRAL), x = 0.5f, y = 0.5f)
        assertEquals(0, neutral.compensationIndex(exposure))
    }

    @Test
    fun respectsTheDevicesStepRangeAndSupportedModes() {
        val box = TapLight.measure(pixels = windowAndBox(), x = 0.5f, y = 0.5f)
        assertEquals(3, box.compensationIndex(exposure.copy(compensationStep = 0.5f)))
        assertEquals(2, box.compensationIndex(exposure.copy(compensationRange = -2..2)))
        assertEquals(0, box.compensationIndex(exposure.copy(isCompensationSupported = false)))
        assertEquals(0, box.compensationIndex(exposure.copy(compensationStep = Float.NaN)))
    }

    private fun windowAndBox(subject: Int = SHADE): IntArray {
        return IntArray(SIZE * SIZE) { index ->
            when {
                index < SIZE * SIZE / 4 -> WINDOW
                else -> subject
            }
        }
    }

    private companion object {
        const val SIZE = TapLight.SAMPLE_SIZE
        const val WINDOW = 0xf0f0f0
        const val SHADE = 0x1e1e1e
        const val NEUTRAL = 0x808080
    }
}
