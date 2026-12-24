package app.grapheneos.camera.domain.capture.mapper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import java.io.ByteArrayOutputStream
import javax.inject.Inject

internal interface PhotoToneMapper {
    /** Returns the original buffer when the scene or image format calls for no adjustment. */
    fun map(jpeg: ByteArray, quality: Int): ByteArray

    /** Operates on the mutable region that the cropper is already going to encode. */
    fun cropTransform(jpeg: ByteArray): ((Bitmap) -> Unit)?
}

internal class PhotoToneMapperImpl @Inject constructor() : PhotoToneMapper {
    override fun map(jpeg: ByteArray, quality: Int): ByteArray {
        val curve = selectCurve(jpeg)
        return curve?.let { render(jpeg = jpeg, quality = quality, curve = it) } ?: jpeg
    }

    override fun cropTransform(jpeg: ByteArray): ((Bitmap) -> Unit)? {
        return when {
            isSupported(jpeg) -> ::adjustCrop
            else -> null
        }
    }

    private fun adjustCrop(bitmap: Bitmap) {
        if (bitmap.colorSpace?.isSrgb != true || hasGainMap(bitmap) ||
            bitmap.width.toLong() * bitmap.height > MAX_PIXELS
        ) {
            return
        }

        val width = (bitmap.width / SAMPLE_SIZE).coerceAtLeast(1)
        val height = (bitmap.height / SAMPLE_SIZE).coerceAtLeast(1)
        val sample = bitmap.scale(width = width, height = height)
        if (sample !== bitmap) {
            val curve = sample.usePixels { analyze(this) }
            if (curve != null) applyCurve(bitmap = bitmap, curve = curve)
        }
    }

    private fun selectCurve(jpeg: ByteArray): PhotoToneCurve? {
        if (!isSupported(jpeg)) return null

        val options = BitmapFactory.Options().apply { inSampleSize = SAMPLE_SIZE }
        val sample = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
        return sample?.usePixels { analyze(this) }
    }

    private fun analyze(sample: Bitmap): PhotoToneCurve? {
        val pixels = IntArray(sample.width * sample.height)
        sample.getPixels(pixels, 0, sample.width, 0, 0, sample.width, sample.height)
        return PhotoToneCurve.select(pixels = pixels, width = sample.width)
    }

    private fun hasGainMap(bitmap: Bitmap): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && bitmap.hasGainmap()
    }

    private fun hasEndMarker(jpeg: ByteArray): Boolean {
        val end = jpeg.indexOfLast { it != 0.toByte() }
        return end > 0 && jpeg[end - 1] == 0xff.toByte() && jpeg[end] == 0xd9.toByte()
    }

    private fun isSupported(jpeg: ByteArray): Boolean {
        // BitmapFactory can silently fill in a truncated camera JPEG with gray.
        if (!hasEndMarker(jpeg)) return false
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, bounds)
        return bounds.outMimeType == "image/jpeg" &&
            bounds.outWidth.toLong() * bounds.outHeight in 1..MAX_PIXELS &&
            bounds.outColorSpace?.isSrgb == true
    }

    private fun render(jpeg: ByteArray, quality: Int, curve: PhotoToneCurve): ByteArray? {
        val options = BitmapFactory.Options().apply { inMutable = true }
        val bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
        return bitmap?.usePixels {
            if (hasGainMap(this)) {
                return@usePixels null
            }

            applyCurve(bitmap = this, curve = curve)
            val output = ByteArrayOutputStream(jpeg.size)
            when {
                compress(Bitmap.CompressFormat.JPEG, quality, output) -> output.toByteArray()
                else -> null
            }
        }
    }

    private fun applyCurve(bitmap: Bitmap, curve: PhotoToneCurve) {
        val paint = Paint().apply {
            colorFilter = ColorMatrixColorFilter(curve.matrix())
            if (curve.kind == PhotoToneCurve.Kind.BACKLIT) blendMode = BlendMode.SCREEN
        }
        val destination = Canvas(bitmap)
        // Keep a strip of original pixels for blending instead of a second full-size bitmap.
        createBitmap(width = bitmap.width, height = ROWS).usePixels {
            val stripe = Canvas(this)
            for (top in 0 until bitmap.height step ROWS) {
                stripe.drawBitmap(bitmap, 0f, -top.toFloat(), null)
                destination.drawBitmap(this, 0f, top.toFloat(), paint)
            }
        }
    }

    private inline fun <T> Bitmap.usePixels(block: Bitmap.() -> T): T {
        try {
            return block()
        } finally {
            recycle()
        }
    }

    private companion object {
        private const val SAMPLE_SIZE = 32
        private const val MAX_PIXELS = 13_000_000L
        private const val ROWS = 128
    }
}
