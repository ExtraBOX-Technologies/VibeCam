package app.grapheneos.camera.data.camera.model

import kotlin.math.roundToInt

class TapLight private constructor(
    internal val subject: Float,
    private val average: Float,
    private val hasHighlights: Boolean,
) {
    fun compensationIndex(exposure: CameraExposure): Int {
        if (!exposure.isAdjustable()) return 0

        val stops = when {
            subject < SHADE_LIMIT && (hasHighlights || average - subject >= MIN_CONTRAST) ->
                ((SHADE_TARGET - subject) / LEVELS_PER_STOP).coerceAtMost(MAX_LIFT)

            subject > BRIGHT_LIMIT && subject - average >= MIN_CONTRAST ->
                ((BRIGHT_TARGET - subject) / LEVELS_PER_STOP).coerceAtLeast(-MAX_REDUCTION)

            else -> 0f
        }
        return (stops / exposure.compensationStep).roundToInt().coerceIn(exposure.compensationRange)
    }

    companion object {
        const val SAMPLE_SIZE = 48

        private const val RADIUS = 2
        private const val SHADE_LIMIT = 100f
        private const val SHADE_TARGET = 120f
        private const val BRIGHT_LIMIT = 210f
        private const val BRIGHT_TARGET = 190f
        private const val MIN_CONTRAST = 36f
        private const val HIGHLIGHT_LEVEL = 185
        private const val HIGHLIGHT_FRACTION = 0.05f
        private const val LEVELS_PER_STOP = 60f
        private const val MAX_LIFT = 1.5f
        private const val MAX_REDUCTION = 1f

        private const val RED_SHIFT = 16
        private const val GREEN_SHIFT = 8
        private const val MASK = 0xff
        private const val RED = 0.2126f
        private const val GREEN = 0.7152f
        private const val BLUE = 0.0722f

        fun measure(pixels: IntArray, x: Float, y: Float): TapLight {
            val columns = neighborhood(x)
            val rows = neighborhood(y)
            var local = 0f
            var total = 0f
            var highlights = 0
            for (index in pixels.indices) {
                val pixel = pixels[index]
                val level = RED * (pixel shr RED_SHIFT and MASK) +
                    GREEN * (pixel shr GREEN_SHIFT and MASK) + BLUE * (pixel and MASK)
                total += level
                if (level >= HIGHLIGHT_LEVEL) highlights++
                if (index % SAMPLE_SIZE in columns && index / SAMPLE_SIZE in rows) local += level
            }
            return TapLight(
                subject = local / (columns.count() * rows.count()),
                average = total / pixels.size,
                hasHighlights = highlights >= HIGHLIGHT_FRACTION * pixels.size,
            )
        }

        private fun neighborhood(fraction: Float): IntRange {
            val center = (fraction * (SAMPLE_SIZE - 1)).roundToInt()
            val start = (center - RADIUS).coerceAtLeast(0)
            return start..(center + RADIUS).coerceAtMost(SAMPLE_SIZE - 1)
        }
    }
}
