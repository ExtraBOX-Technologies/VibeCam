package app.grapheneos.camera.ui.common.components

import android.graphics.Rect as WindowRect
import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalView

/**
 * The display's top cutout in [coordinates]' space, or [Rect.Zero] when there is none.
 *
 * Kept current for as long as the caller stays composed: a cutout can change under a running
 * activity, as when a foldable moves to its other screen, and a layout whose own bounds did not
 * change is not placed again to notice.
 */
@Composable
internal fun rememberTopCutout(coordinates: LayoutCoordinates?): Rect {
    val view = LocalView.current
    var windowCutout by remember(view) { mutableStateOf(topCutoutInWindow(view)) }

    DisposableEffect(view) {
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            windowCutout = topCutoutInWindow(view)
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }

    return localCutout(
        windowCutout = windowCutout,
        coordinates = coordinates,
    )
}

private fun topCutoutInWindow(view: View): WindowRect? {
    return view.rootWindowInsets
        ?.displayCutout
        ?.boundingRectTop
        ?.takeUnless { it.isEmpty }
}

private fun localCutout(
    windowCutout: WindowRect?,
    coordinates: LayoutCoordinates?,
): Rect {
    return when {
        windowCutout == null || coordinates == null || !coordinates.isAttached -> Rect.Zero
        else -> Rect(
            offset = coordinates.windowToLocal(
                Offset(
                    x = windowCutout.left.toFloat(),
                    y = windowCutout.top.toFloat(),
                ),
            ),
            size = Size(
                width = windowCutout.width().toFloat(),
                height = windowCutout.height().toFloat(),
            ),
        )
    }
}
