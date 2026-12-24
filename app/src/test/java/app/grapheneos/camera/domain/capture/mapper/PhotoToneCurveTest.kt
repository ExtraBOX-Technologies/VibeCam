package app.grapheneos.camera.domain.capture.mapper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoToneCurveTest {
    @Test
    fun backlightingNeedsBothBrightWhitesAndACentralShadow() {
        val pixels = IntArray(PIXELS) { GRAY }
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))

        pixels.fill(element = WHITE, fromIndex = 0, toIndex = WIDTH)
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))

        pixels.fill(element = SHADE, fromIndex = WIDTH, toIndex = PIXELS)
        val curve = requireNotNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
        assertEquals(PhotoToneCurve.Kind.BACKLIT, curve.kind)
        assertEquals(1f, curve.strength, 0f)
    }

    @Test
    fun shadedForegroundAgainstAWindow_doesNotRequireClippedWhites() {
        val pixels = IntArray(PIXELS) { SHADE }
        pixels.fill(element = WINDOW, fromIndex = 0, toIndex = WIDTH)
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))

        pixels.fill(element = LIGHT, fromIndex = WIDTH, toIndex = PIXELS / 4)
        val curve = requireNotNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
        assertEquals(PhotoToneCurve.Kind.BACKLIT, curve.kind)
        assertEquals(1f, curve.strength, 0f)

        pixels.fill(element = GRAY, fromIndex = PIXELS / 4, toIndex = PIXELS)
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
    }

    @Test
    fun slightChangesInWindowCoverage_giveIntermediateStrengths() {
        val pixels = IntArray(PIXELS) { SHADE }
        pixels.fill(element = WHITE, fromIndex = 0, toIndex = 14)
        val first = requireNotNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
        pixels[14] = WHITE
        val second = requireNotNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))

        assertTrue(first.strength > 0f)
        assertTrue(first.strength < second.strength)
        assertTrue(second.strength < 1f)
    }

    @Test
    fun blackSilhouetteAgainstWhiteDoesNotTriggerALift() {
        val pixels = IntArray(PIXELS)
        pixels.fill(element = WHITE, fromIndex = 0, toIndex = WIDTH)

        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
    }

    @Test
    fun coloredLightNeedsBothDarkSurroundingsAndEnoughIsolatedHighlights() {
        val pixels = IntArray(PIXELS) { GRAY }
        pixels.fill(element = BLUE, fromIndex = 0, toIndex = WIDTH)
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))

        pixels.fill(element = DARK, fromIndex = WIDTH, toIndex = PIXELS)
        assertEquals(
            PhotoToneCurve.Kind.BLUE_LIGHT,
            PhotoToneCurve.select(pixels = pixels, width = WIDTH)?.kind,
        )

        pixels.fill(element = DARK, fromIndex = 1, toIndex = WIDTH)
        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
    }

    @Test
    fun redAndGreenLight_onlyTargetTheDominantPeak() {
        val pixels = IntArray(PIXELS) { DARK }
        pixels.fill(element = RED, fromIndex = 0, toIndex = WIDTH)
        assertEquals(
            PhotoToneCurve.Kind.RED_LIGHT,
            PhotoToneCurve.select(pixels = pixels, width = WIDTH)?.kind,
        )
        pixels.fill(element = GREEN, fromIndex = WIDTH, toIndex = WIDTH * 3)
        assertEquals(
            PhotoToneCurve.Kind.GREEN_LIGHT,
            PhotoToneCurve.select(pixels = pixels, width = WIDTH)?.kind,
        )
    }

    @Test
    fun lightsWithTwoBrightChannelsDoNotCountAsIsolatedHighlights() {
        val pixels = IntArray(PIXELS) { DARK }
        pixels.fill(element = CYAN, fromIndex = 0, toIndex = WIDTH)

        assertNull(PhotoToneCurve.select(pixels = pixels, width = WIDTH))
    }

    private companion object {
        const val WIDTH = 20
        const val PIXELS = WIDTH * WIDTH
        const val GRAY = 0x999999
        const val WHITE = 0xffffff
        const val WINDOW = 0xe3e3e3
        const val LIGHT = 0x9b9b9b
        const val SHADE = 0x755448
        const val RED = 0xff1010
        const val GREEN = 0x10ff10
        const val BLUE = 0x1010ff
        const val DARK = 0x160320
        const val CYAN = 0x18ffff
    }
}
