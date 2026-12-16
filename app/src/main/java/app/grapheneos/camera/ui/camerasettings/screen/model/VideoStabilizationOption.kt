package app.grapheneos.camera.ui.camerasettings.screen.model

import androidx.annotation.StringRes
import app.grapheneos.camera.R

internal enum class VideoStabilizationOption(
    val enabled: Boolean,
    val strong: Boolean,
    @StringRes val label: Int,
) {
    OFF(
        enabled = false,
        strong = false,
        label = R.string.camera_settings_video_stabilization_off,
    ),
    STANDARD(
        enabled = true,
        strong = false,
        label = R.string.camera_settings_video_stabilization_standard,
    ),
    STRONG(
        enabled = true,
        strong = true,
        label = R.string.camera_settings_video_stabilization_strong,
    ),
    ;

    companion object {
        fun of(
            enabled: Boolean,
            strong: Boolean,
        ): VideoStabilizationOption {
            return when {
                !enabled -> OFF
                strong -> STRONG
                else -> STANDARD
            }
        }
    }
}
