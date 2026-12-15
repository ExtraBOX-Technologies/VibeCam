package app.grapheneos.camera.domain.camera.mapper

import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.core.model.LensFacing
import javax.inject.Inject

internal interface ZoomPresetsMapper {

    fun map(
        zoom: CameraZoom,
        lensFacing: LensFacing,
    ): List<Float>
}

/**
 * Where each lens takes over, when the camera describes its lenses, and otherwise whole ratios. A
 * lens within a tenth of the stop before it is the same stop: a crop of the ultrawide sensor lands
 * a hair off the main lens. On the back, the widest stop is the range's own start, which lens data
 * only approximates. At most [MAX_PRESETS] fit beside each other.
 */
internal class ZoomPresetsMapperImpl @Inject constructor() : ZoomPresetsMapper {

    override fun map(
        zoom: CameraZoom,
        lensFacing: LensFacing,
    ): List<Float> {
        val candidates = when {
            zoom.lensZoomRatios.isEmpty() -> STANDARD_PRESETS
            else -> zoom.lensZoomRatios + MAIN_LENS_RATIO
        }
        val widest = when (lensFacing) {
            LensFacing.FRONT -> emptyList()
            LensFacing.BACK -> listOf(zoom.minZoomRatio)
        }

        return (widest + candidates.sorted())
            .filter { it in zoom.minZoomRatio..zoom.maxZoomRatio }
            .fold(emptyList<Float>()) { kept, preset ->
                when {
                    kept.isNotEmpty() && preset <= kept.last() * SAME_PRESET_FACTOR -> kept
                    else -> kept + snapToMainLens(preset = preset)
                }
            }
            .take(MAX_PRESETS)
            .ifEmpty { listOf(zoom.minZoomRatio) }
    }

    private fun snapToMainLens(preset: Float): Float {
        val isMainLens = preset <= MAIN_LENS_RATIO * SAME_PRESET_FACTOR &&
            preset * SAME_PRESET_FACTOR >= MAIN_LENS_RATIO

        return when {
            isMainLens -> MAIN_LENS_RATIO
            else -> preset
        }
    }

    private companion object {
        private const val MAIN_LENS_RATIO = 1f
        private const val SAME_PRESET_FACTOR = 1.1f
        private const val MAX_PRESETS = 4
        private val STANDARD_PRESETS = listOf(1f, 2f)
    }
}
