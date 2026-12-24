package app.grapheneos.camera.domain.capture.mapper

internal class PhotoToneCurve private constructor(
    val kind: Kind,
    val strength: Float = 1f,
) {
    enum class Kind {
        BACKLIT,
        RED_LIGHT,
        GREEN_LIGHT,
        BLUE_LIGHT,
    }

    fun matrix(): FloatArray {
        return when (kind) {
            Kind.BACKLIT -> shadowLift(strength)
            Kind.RED_LIGHT -> rollOff(red = PEAK_WEIGHT)
            Kind.GREEN_LIGHT -> rollOff(green = PEAK_WEIGHT)
            Kind.BLUE_LIGHT -> rollOff(blue = PEAK_WEIGHT)
        }
    }

    companion object {
        private const val RED = 0.2126f
        private const val GREEN = 0.7152f
        private const val BLUE = 0.0722f
        private const val GAIN = 0.24f
        private const val FADE = -2.4f
        private const val HIGHLIGHT_LIMIT = 185f

        // With SCREEN blending, each channel gains in proportion to its remaining headroom.
        // The alpha row fades the lift to zero by luma 185.
        private fun shadowLift(strength: Float): FloatArray {
            val gain = GAIN * strength
            return floatArrayOf(
                gain, 0f, 0f, 0f, 0f,
                0f, gain, 0f, 0f, 0f,
                0f, 0f, gain, 0f, 0f,
                RED * FADE, GREEN * FADE, BLUE * FADE, 0f, -HIGHLIGHT_LIMIT * FADE,
            )
        }

        private const val PEAK_WEIGHT = 0.45f
        private const val OTHER_WEIGHT = -PEAK_WEIGHT / 4
        private const val KNEE = 201f

        // Mix at most 9.5% equal-luma gray into the dominant light, excluding neutral whites.
        private fun rollOff(
            red: Float = OTHER_WEIGHT,
            green: Float = OTHER_WEIGHT,
            blue: Float = OTHER_WEIGHT,
        ): FloatArray {
            return floatArrayOf(
                RED, GREEN, BLUE, 0f, 0f,
                RED, GREEN, BLUE, 0f, 0f,
                RED, GREEN, BLUE, 0f, 0f,
                red, green, blue, 0f, -KNEE * PEAK_WEIGHT,
            )
        }

        fun select(pixels: IntArray, width: Int): PhotoToneCurve? {
            val centerColumns = center(width)
            val centerRows = center(pixels.size / width)
            val scene = Scene()
            for (index in pixels.indices) {
                scene.count(
                    pixel = pixels[index],
                    central = index % width in centerColumns && index / width in centerRows,
                )
            }
            return scene.curve(
                size = pixels.size,
                centerSize = centerColumns.count() * centerRows.count(),
            )
        }

        private fun center(length: Int): IntRange {
            val border = length / CENTER_DIVISOR
            return border until length - border
        }

        private const val CENTER_DIVISOR = 4
    }

    private class Scene {
        private var centerShadows = 0
        private var whites = 0
        private var bright = 0
        private var highlights = 0
        private var dark = 0
        private var redPeaks = 0
        private var greenPeaks = 0
        private var bluePeaks = 0

        fun count(pixel: Int, central: Boolean) {
            val red = pixel shr RED_SHIFT and CHANNEL_MASK
            val green = pixel shr GREEN_SHIFT and CHANNEL_MASK
            val blue = pixel and CHANNEL_MASK
            val level = (RED * red + GREEN * green + BLUE * blue).toInt()
            val peak = maxOf(red, green, blue)
            val minimum = minOf(red, green, blue)
            val second = red + green + blue - peak - minimum
            if (level < DARK_LIMIT) dark++
            if (central && level in SHADOW_LEVELS) centerShadows++
            if (level >= BRIGHT_THRESHOLD) bright++
            if (level >= HIGHLIGHT_THRESHOLD) highlights++
            if (minimum >= WHITE_THRESHOLD) whites++
            if (peak >= SATURATED_PEAK && second < SECOND_CHANNEL_LIMIT) {
                when (peak) {
                    red -> redPeaks++
                    green -> greenPeaks++
                    else -> bluePeaks++
                }
            }
        }

        fun curve(size: Int, centerSize: Int): PhotoToneCurve? {
            val peaks = maxOf(redPeaks, greenPeaks, bluePeaks)
            val strongColor = dark >= size * MIN_DARK_FRACTION &&
                peaks >= size * MIN_SATURATED_FRACTION
            return when {
                strongColor -> {
                    val kind = when (peaks) {
                        redPeaks -> Kind.RED_LIGHT
                        greenPeaks -> Kind.GREEN_LIGHT
                        else -> Kind.BLUE_LIGHT
                    }
                    PhotoToneCurve(kind)
                }

                else -> backlight(size = size, centerSize = centerSize)
            }
        }

        private fun backlight(size: Int, centerSize: Int): PhotoToneCurve? {
            // A window can stay below white even with the foreground in shade.
            val window = minOf(
                bright / (size * BRIGHT_FRACTION),
                highlights / (size * HIGHLIGHT_FRACTION),
            )
            val background = maxOf(window, whites / (size * HIGHLIGHT_FRACTION))
            val foreground = centerShadows / (centerSize * CENTER_SHADOW_FRACTION)

            // Taper near the boundary so small framing changes don't switch the whole lift on.
            val coverage = minOf(background, foreground)
            val strength = ((coverage - FADE_START) / (1f - FADE_START)).coerceIn(0f, 1f)
            return when {
                strength < MIN_LIFT_STRENGTH -> null
                else -> PhotoToneCurve(kind = Kind.BACKLIT, strength = strength)
            }
        }

        private companion object {
            private const val CHANNEL_MASK = 0xff
            private const val RED_SHIFT = 16
            private const val GREEN_SHIFT = 8
            private const val DARK_LIMIT = 64
            private const val BRIGHT_THRESHOLD = 150
            private const val HIGHLIGHT_THRESHOLD = 220
            private const val WHITE_THRESHOLD = 244
            private const val SATURATED_PEAK = 245
            private const val SECOND_CHANNEL_LIMIT = 110
            private val SHADOW_LEVELS = 28..119

            private const val HIGHLIGHT_FRACTION = 0.04f
            private const val BRIGHT_FRACTION = 0.20f
            private const val CENTER_SHADOW_FRACTION = 0.33f
            private const val FADE_START = 0.8f
            private const val MIN_LIFT_STRENGTH = 0.2f
            private const val MIN_SATURATED_FRACTION = 0.005
            private const val MIN_DARK_FRACTION = 0.5
        }
    }
}
