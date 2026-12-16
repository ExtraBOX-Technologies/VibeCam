package app.grapheneos.camera.data.camera.session

import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import androidx.camera.core.LowLightBoostState
import androidx.lifecycle.MutableLiveData
import app.grapheneos.camera.data.camera.model.BoundCamera
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.core.model.FlashMode
import app.grapheneos.camera.data.core.model.LensFacing
import app.grapheneos.camera.testutil.MainDispatcherRule
import com.google.common.util.concurrent.SettableFuture
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.CoroutineScope
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SceneLightControlTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Suppress("ForbiddenVoid")
    private val lowLightBoostOff = SettableFuture.create<Void?>()
    private val cameraControl = mockk<CameraControl>(relaxed = true) {
        every { enableLowLightBoostAsync(true) } returns SettableFuture.create()
        every { enableLowLightBoostAsync(false) } returns lowLightBoostOff
    }
    private val lowLightBoostState = MutableLiveData(LowLightBoostState.OFF)
    private val cameraInfo = mockk<CameraInfo> {
        every { lowLightBoostState } returns this@SceneLightControlTest.lowLightBoostState
    }
    private val sceneLightControl = SceneLightControlImpl(
        mainDispatcher = mainDispatcherRule.testDispatcher,
        mainLooperDispatcher = mainDispatcherRule.testDispatcher,
        scope = CoroutineScope(mainDispatcherRule.testDispatcher),
    )

    @Test
    fun lowLightBoost_isActiveOnlyWhileTheCameraSaysItIsBrighteningTheScene() {
        attach(VIDEO_CAMERA)

        lowLightBoostState.value = LowLightBoostState.ACTIVE
        assertTrue(sceneLightControl.isLowLightBoostActive.value)

        lowLightBoostState.value = LowLightBoostState.INACTIVE
        assertFalse(sceneLightControl.isLowLightBoostActive.value)
    }

    @Test
    fun lowLightBoost_isNoLongerActiveOnceDetached() {
        attach(VIDEO_CAMERA)
        lowLightBoostState.value = LowLightBoostState.ACTIVE

        sceneLightControl.detach()
        lowLightBoostState.value = LowLightBoostState.ACTIVE

        assertFalse(sceneLightControl.isLowLightBoostActive.value)
    }

    @Test
    fun videoLight_switchesTheTorchWithoutTouchingLowLightBoost() {
        attach(VIDEO_CAMERA)

        sceneLightControl.setFlashMode(FlashMode.ON)
        sceneLightControl.setFlashMode(FlashMode.OFF)

        verifyOrder {
            cameraControl.enableTorch(true)
            cameraControl.enableTorch(false)
        }
        verify(exactly = 0) { cameraControl.enableLowLightBoostAsync(any()) }
    }

    @Test
    fun videoLight_afterLowLightBoost_waitsForTheBoostToGoOff() {
        attach(VIDEO_CAMERA)
        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)

        sceneLightControl.setFlashMode(FlashMode.ON)
        verify(exactly = 0) { cameraControl.enableTorch(any()) }
        lowLightBoostOff.set(null)

        verify(exactly = 1) { cameraControl.enableTorch(true) }
    }

    @Test
    fun videoLight_turnedOffWhileTheBoostGoesOff_staysOff() {
        attach(VIDEO_CAMERA)
        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)

        sceneLightControl.setFlashMode(FlashMode.ON)
        sceneLightControl.setFlashMode(FlashMode.OFF)
        lowLightBoostOff.set(null)

        verify(exactly = 0) { cameraControl.enableTorch(true) }
    }

    @Test
    fun videoLight_detachedWhileTheBoostGoesOff_staysOff() {
        attach(VIDEO_CAMERA)
        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)

        sceneLightControl.setFlashMode(FlashMode.ON)
        sceneLightControl.detach()
        lowLightBoostOff.set(null)

        verify(exactly = 0) { cameraControl.enableTorch(true) }
    }

    @Test
    fun lowLightBoost_isRequestedOnlyWhenItChanges() {
        attach(VIDEO_CAMERA)

        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)
        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)
        sceneLightControl.setFlashMode(FlashMode.OFF)
        sceneLightControl.setFlashMode(FlashMode.OFF)

        verify(exactly = 1) { cameraControl.enableLowLightBoostAsync(true) }
        verify(exactly = 1) { cameraControl.enableLowLightBoostAsync(false) }
    }

    @Test
    fun flashOn_inPhotoMode_leavesTheTorchAlone() {
        attach(PHOTO_CAMERA)

        sceneLightControl.setFlashMode(FlashMode.ON)

        verify(exactly = 0) { cameraControl.enableTorch(any()) }
    }

    @Test
    fun modesTheCameraDoesNotOffer_leaveTheSceneUnlit() {
        attach(VIDEO_CAMERA.copy(hasFlashUnit = false, isLowLightBoostSupported = false))

        sceneLightControl.setFlashMode(FlashMode.ON)
        sceneLightControl.setFlashMode(FlashMode.LOW_LIGHT_BOOST)

        verify(exactly = 0) { cameraControl.enableTorch(any()) }
        verify(exactly = 0) { cameraControl.enableLowLightBoostAsync(any()) }
    }

    @Test
    fun reattached_lightsTheVideoAgain() {
        attach(VIDEO_CAMERA)
        sceneLightControl.setFlashMode(FlashMode.ON)

        attach(VIDEO_CAMERA)
        sceneLightControl.setFlashMode(FlashMode.ON)

        verify(exactly = 2) { cameraControl.enableTorch(true) }
    }

    private fun attach(boundCamera: BoundCamera) {
        sceneLightControl.attach(
            control = cameraControl,
            cameraInfo = cameraInfo,
            boundCamera = boundCamera,
        )
    }

    private companion object {
        val VIDEO_CAMERA = BoundCamera(
            mode = CameraMode.VIDEO,
            isVideoMode = true,
            lensFacing = LensFacing.BACK,
            hasFlashUnit = true,
            videoQualities = emptyList(),
            isLowLightBoostSupported = true,
        )

        val PHOTO_CAMERA = VIDEO_CAMERA.copy(
            mode = CameraMode.CAMERA,
            isVideoMode = false,
        )
    }
}
