package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraInfo
import app.grapheneos.camera.data.camera.mapper.LensDataStatusMapper
import app.grapheneos.camera.data.camera.mapper.LensZoomRatioMapper
import app.grapheneos.camera.data.camera.model.CameraLensReport
import app.grapheneos.camera.data.camera.model.CameraZoom
import app.grapheneos.camera.data.camera.repository.LensReportRepository
import javax.inject.Inject

/**
 * Reads the lenses behind a camera, works out where each takes over and whether the data can be
 * trusted, and leaves the report where the settings screen can find it. Returns the ratios to
 * offer as zoom presets: none when the data does not add up.
 */
interface CameraLensInspector {
    fun inspect(
        cameraInfo: CameraInfo,
        zoom: CameraZoom,
    ): List<Float>
}

internal class CameraLensInspectorImpl @Inject constructor(
    private val cameraLensSource: CameraLensSource,
    private val lensZoomRatioMapper: LensZoomRatioMapper,
    private val lensDataStatusMapper: LensDataStatusMapper,
    private val lensReportRepository: LensReportRepository,
) : CameraLensInspector {

    override fun inspect(
        cameraInfo: CameraInfo,
        zoom: CameraZoom,
    ): List<Float> {
        val lenses = cameraLensSource.lensesOf(cameraInfo = cameraInfo)
        val zoomRatios = lenses?.let { lensZoomRatioMapper.map(lenses = it) }.orEmpty()
        val report = CameraLensReport(
            lenses = lenses,
            zoom = zoom,
            zoomRatios = zoomRatios,
            status = lensDataStatusMapper.map(
                lenses = lenses,
                zoomRatios = zoomRatios,
                zoom = zoom,
            ),
        )

        lensReportRepository.publish(report = report)

        return report.stopRatios
    }
}
