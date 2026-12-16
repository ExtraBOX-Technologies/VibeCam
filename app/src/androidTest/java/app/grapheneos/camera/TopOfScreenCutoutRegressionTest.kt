package app.grapheneos.camera

import android.Manifest
import android.content.Intent
import android.graphics.Rect
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.provider.MediaStore
import android.view.View
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import app.grapheneos.camera.ui.activities.CaptureActivity
import app.grapheneos.camera.ui.activities.MainActivity
import app.grapheneos.camera.ui.activities.VideoOnlyActivity
import app.grapheneos.camera.ui.common.TunePlayer
import app.grapheneos.camera.ui.viewfinder.screen.model.ViewfinderAction.RecordingAction
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.just
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The band above the preview is where a phone's camera cutout is, and everything the app puts
 * there must stay clear of it: on a Pixel 10 Pro the recording timer sat over the punch hole, and
 * under a corner punch hole the status bar's HD chip did. Each test applies one of the emulator's
 * simulated cutouts; on a device without that simulation it is skipped.
 */
@RunWith(AndroidJUnit4::class)
class TopOfScreenCutoutRegressionTest {

    @get:Rule
    val grantPermissions: GrantPermissionRule = GrantPermissionRule.grant(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
    )

    @get:Rule
    val screenAwake = ScreenAwakeRule()

    @get:Rule
    val composeRule = createEmptyComposeRule()

    @After
    fun removeSimulatedCutout() {
        CUTOUTS.forEach { shell("cmd overlay disable $OVERLAY_PREFIX$it") }
    }

    @Test
    fun aCentredPunchHole_leavesTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "emu01")
    }

    @Test
    fun aCornerCutout_leavesTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "corner")
    }

    @Test
    fun aCornerPunchHole_leavesTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "hole")
    }

    @Test
    fun aWideNotchTopAndBottom_leavesTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "double")
    }

    @Test
    fun aTallNotch_leavesTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "tall")
    }

    @Test
    fun curvedEdges_leaveTheTopOfTheScreenClear() {
        assertTopOfTheScreenClears(cutout = "waterfall")
    }

    /** A foldable moving to its other screen changes the cutout under the running activity. */
    @Test
    fun aCutoutThatChangesWhileTheCameraIsOpen_isAvoidedToo() {
        simulateCutout(cutout = "corner")

        ActivityScenario.launch(VideoOnlyActivity::class.java).use { scenario ->
            awaitStatusBar(scenario)
            simulateCutout(cutout = "hole")
            composeRule.waitForIdle()

            assertNothingCoversTheCutout(scenario = scenario, what = "after it changed to hole")
        }
    }

    private fun assertTopOfTheScreenClears(cutout: String) {
        simulateCutout(cutout = cutout)

        val captureIntent = Intent(targetContext, CaptureActivity::class.java)
            .setAction(MediaStore.ACTION_IMAGE_CAPTURE)
        ActivityScenario.launch<CaptureActivity>(captureIntent).use { scenario ->
            waitUntil(scenario, "the cancel button is showing") {
                it.cancelButtonView.visibility == View.VISIBLE
            }
            assertNothingCoversTheCutout(scenario = scenario, what = "$cutout, capture screen")
        }

        ActivityScenario.launch(VideoOnlyActivity::class.java).use { scenario ->
            awaitStatusBar(scenario)
            assertNothingCoversTheCutout(scenario = scenario, what = "$cutout, video")

            recordBriefly(scenario) {
                assertNothingCoversTheCutout(scenario = scenario, what = "$cutout, recording")
            }
        }
    }

    private fun awaitStatusBar(scenario: ActivityScenario<VideoOnlyActivity>) {
        waitUntil(scenario, "video use case is bound") {
            cameraSession(it).videoCapture != null
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule
                .onAllNodes(hasContentDescription("Resolution", substring = true))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun recordBriefly(
        scenario: ActivityScenario<VideoOnlyActivity>,
        whileRecording: () -> Unit,
    ) {
        var capturedBefore: Uri? = null
        scenario.onActivity { activity ->
            capturedBefore = storedLastCapturedItem(activity)?.uri
            activity.tunePlayer = immediateTunePlayer()
            activity.viewfinder.onAction(RecordingAction.RecordingRequested)
        }
        try {
            waitUntil(scenario, "the timer is showing") {
                it.viewfinder.uiState.value.recording.timerVisible
            }
            composeRule.waitForIdle()
            whileRecording()
        } finally {
            scenario.onActivity {
                it.viewfinder.onAction(RecordingAction.RecordingStopRequested)
            }
            waitUntil(scenario, "recording is finalized") {
                !it.viewfinder.uiState.value.recording.isActive
            }
            deleteNewCapture(scenario = scenario, previous = capturedBefore)
        }
    }

    private fun <A : MainActivity> assertNothingCoversTheCutout(
        scenario: ActivityScenario<A>,
        what: String,
    ) {
        var cutouts = emptyList<Rect>()
        var cancelButton: Rect? = null
        scenario.onActivity { activity ->
            cutouts = activity.window.decorView.rootWindowInsets
                ?.displayCutout
                ?.boundingRects
                .orEmpty()
            cancelButton = activity.cancelButtonView
                .takeIf { it.isShown }
                ?.windowRect()
        }
        val controls = composeControls() + listOfNotNull(cancelButton)

        cutouts.forEach { cutout ->
            val covering = controls.filter { Rect.intersects(it, cutout) }
            assertTrue(
                "$what: $covering overlap the cutout at $cutout",
                covering.isEmpty(),
            )
        }
    }

    /** Everything a user reads or taps, leaving out full-screen layers such as the preview. */
    private fun composeControls(): List<Rect> {
        val screenHeight = targetContext.resources.displayMetrics.heightPixels

        return composeRule
            .onAllNodes(isReadOrTapped, useUnmergedTree = true)
            .fetchSemanticsNodes()
            .map { it.windowRect() }
            .filter { !it.isEmpty && it.height() < screenHeight / 4 }
    }

    private fun simulateCutout(cutout: String) {
        val overlay = OVERLAY_PREFIX + cutout
        assumeTrue("$overlay is not on this device", overlay in shell("cmd overlay list"))

        CUTOUTS.forEach { shell("cmd overlay disable $OVERLAY_PREFIX$it") }
        shell("cmd overlay enable $overlay")
        // The overlay is applied asynchronously, and the layout catches up after it.
        SystemClock.sleep(CUTOUT_SETTLE_MS)
    }

    private fun SemanticsNode.windowRect(): Rect {
        val bounds = boundsInWindow
        return Rect(
            bounds.left.toInt(),
            bounds.top.toInt(),
            bounds.right.toInt(),
            bounds.bottom.toInt(),
        )
    }

    private fun View.windowRect(): Rect {
        val location = IntArray(2)
        getLocationInWindow(location)
        return Rect(
            location[0],
            location[1],
            location[0] + width,
            location[1] + height,
        )
    }

    private fun immediateTunePlayer(): TunePlayer {
        return mockk(relaxed = true) {
            coEvery { playRecordingStartSound(soundEnabled = any()) } just Runs
        }
    }

    private fun deleteNewCapture(
        scenario: ActivityScenario<VideoOnlyActivity>,
        previous: Uri?,
    ) {
        runCatching {
            waitUntil(scenario, "the new capture is stored", timeoutMs = 2_000) {
                storedLastCapturedItem(it)?.uri != previous
            }
        }
        scenario.onActivity { activity ->
            storedLastCapturedItem(activity)
                ?.uri
                ?.takeIf { it != previous }
                ?.let { activity.contentResolver.delete(it, null, null) }
        }
    }

    private fun shell(command: String): String {
        val output = InstrumentationRegistry.getInstrumentation()
            .uiAutomation
            .executeShellCommand(command)
        return ParcelFileDescriptor.AutoCloseInputStream(output).use {
            it.readBytes().decodeToString()
        }
    }

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private companion object {
        const val OVERLAY_PREFIX = "com.android.internal.display.cutout.emulation."
        const val CUTOUT_SETTLE_MS = 3_000L
        val CUTOUTS = listOf("corner", "double", "hole", "tall", "emu01", "waterfall")

        val isReadOrTapped = SemanticsMatcher("is read or tapped") { node ->
            val config = node.config
            config.getOrNull(SemanticsProperties.Text).orEmpty().isNotEmpty() ||
                config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().isNotEmpty()
        }
    }
}
