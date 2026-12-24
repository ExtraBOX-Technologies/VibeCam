package app.grapheneos.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.grapheneos.camera.data.camera.model.CapturedJpeg
import app.grapheneos.camera.data.camera.model.CapturedJpegCropRect
import app.grapheneos.camera.data.camera.session.JpegExtractorImpl
import app.grapheneos.camera.domain.capture.mapper.PhotoToneMapperImpl
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhotoToneMapperRegressionTest {

    private val mapper = PhotoToneMapperImpl()

    @Test
    fun noTrigger_preservesOriginalJpegBuffer() {
        val jpeg = fixture(background = SHADE, strip = GRAY)
        assertSame(jpeg, mapper.map(jpeg = jpeg, quality = QUALITY))
    }

    @Test
    fun backlight_liftsShadowsAcrossStripsAndKeepsWhite() {
        val jpeg = fixture(background = SHADE, strip = Color.WHITE)
        val result = decode(mapper.map(jpeg = jpeg, quality = QUALITY))
        try {
            assertEquals(WIDTH, result.width)
            assertEquals(HEIGHT, result.height)
            assertTrue(Color.red(result.getPixel(0, 0)) >= 250)
            for (row in listOf(70, 126, 129, HEIGHT - 1)) {
                val pixel = result.getPixel(WIDTH / 2, row)
                assertTrue(Color.red(pixel) in 128..144)
                assertTrue(Color.green(pixel) in 86..98)
                assertTrue(Color.blue(pixel) in 58..69)
            }
        } finally {
            result.recycle()
        }
    }

    @Test
    fun blueLight_softensThePeakWithoutNeutralizingTheScene() {
        val jpeg = fixture(background = DARK, strip = Color.BLUE)
        val result = decode(mapper.map(jpeg = jpeg, quality = QUALITY))
        try {
            val blue = result.getPixel(WIDTH / 2, 20)
            assertTrue(Color.blue(blue) in 225..243)
            assertTrue(Color.green(blue) < 10)
            val neutral = result.getPixel(WIDTH / 2, HEIGHT - 1)
            assertTrue(Color.red(neutral) in 29..35)
            assertTrue(Color.green(neutral) in 29..35)
            assertTrue(Color.blue(neutral) in 29..35)
        } finally {
            result.recycle()
        }
    }

    @Test
    fun wideCrop_isCorrectedDuringItsOnlyEncode() {
        val jpeg = CapturedJpeg(
            jpegBytes = fixture(background = SHADE, strip = Color.WHITE),
            cropRect = CapturedJpegCropRect(left = 0, top = 0, right = WIDTH, bottom = WIDE_HEIGHT),
            orientationDegrees = 0,
            shouldUseExifOrientation = false,
            isUltraHdr = false,
        )
        val result = decode(
            JpegExtractorImpl().crop(
                jpeg = jpeg,
                jpegQuality = QUALITY,
                transform = mapper.cropTransform(jpeg.jpegBytes),
            ),
        )
        try {
            assertEquals(WIDTH, result.width)
            assertEquals(WIDE_HEIGHT, result.height)
            assertTrue(Color.green(result.getPixel(WIDTH / 2, WIDE_HEIGHT / 2)) in 86..98)
        } finally {
            result.recycle()
        }
    }

    @Test
    fun backlight_doesNotClipASaturatedPatch() {
        val jpeg = fixture(background = SHADE, strip = Color.WHITE, patch = Color.rgb(22, 32, 234))
        val result = decode(mapper.map(jpeg = jpeg, quality = QUALITY))
        try {
            assertTrue(Color.blue(result.getPixel(10, HEIGHT - 10)) in 230..245)
            assertTrue(Color.green(result.getPixel(WIDTH / 2, HEIGHT / 2)) in 86..98)
        } finally {
            result.recycle()
        }
    }

    private fun fixture(background: Int, strip: Int, patch: Int = background): ByteArray {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            bitmap.eraseColor(background)
            val paint = Paint().apply { color = strip }
            val canvas = Canvas(bitmap)
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), 48f, paint)
            paint.color = patch
            canvas.drawRect(0f, HEIGHT - 64f, 64f, HEIGHT.toFloat(), paint)
            val output = ByteArrayOutputStream()
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, output))
            return output.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private fun decode(jpeg: ByteArray): Bitmap {
        return requireNotNull(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size))
    }

    private companion object {
        const val WIDTH = 512
        const val HEIGHT = 351
        const val WIDE_HEIGHT = 288
        const val QUALITY = 95
        val SHADE = Color.rgb(118, 80, 54)
        val GRAY = Color.rgb(160, 160, 160)
        val DARK = Color.rgb(32, 32, 32)
    }
}
