package app.grapheneos.camera.ui.camerascreen

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingTimerPlacementTest {

    @Test
    fun aCentredPunchHole_pushesTheTimerBelowIt() {
        assertEquals(120f, clearance(Rect(left = 500f, top = 40f, right = 580f, bottom = 120f)))
    }

    @Test
    fun aCutoutReachingIntoTheTimersSpan_pushesTheTimerBelowIt() {
        assertEquals(90f, clearance(Rect(left = 650f, top = 0f, right = 760f, bottom = 90f)))
    }

    @Test
    fun aCornerPunchHole_leavesTheTimerWhereItWas() {
        assertEquals(0f, clearance(Rect(left = 60f, top = 40f, right = 140f, bottom = 120f)))
    }

    @Test
    fun noCutout_leavesTheTimerWhereItWas() {
        assertEquals(0f, clearance(Rect.Zero))
    }

    private fun clearance(cutout: Rect): Float {
        return timerCutoutClearance(
            cutout = cutout,
            areaWidth = 1080f,
            timerHalfWidth = 150f,
        )
    }
}
