package app.grapheneos.camera.ui.viewfinder.screen.delegate

import android.net.Uri
import app.grapheneos.camera.data.core.model.CameraMode
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.domain.capture.model.CapturedImageEvent
import app.grapheneos.camera.domain.capture.model.ImageSaverException
import app.grapheneos.camera.domain.capture.usecase.CaptureImage
import app.grapheneos.camera.testutil.viewfinderStateHolder
import app.grapheneos.camera.ui.viewfinder.screen.ViewfinderHost
import app.grapheneos.camera.ui.viewfinder.screen.model.input.ThumbnailSize
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewfinderPendingCaptureTest {

    private val holder = viewfinderStateHolder(mode = CameraMode.CAMERA)
    private val captures = mutableListOf<(CapturedImageEvent) -> Unit>()
    private val accepted = CompletableDeferred<Unit>()
    private val photo = CapturedItem(
        type = CapturedItemType.IMAGE,
        dateString = "20260920_120000_000",
        uri = Uri.EMPTY,
    )

    @Test
    fun aPicture_countsAsUnsavedFromTheShutterUntilItIsStored() {
        runTest {
            val delegate = delegate()

            delegate.takePicture()
            accepted.complete(Unit)
            assertEquals(1, holder.state.value.capture.unsavedPictures)

            captures.single()(CapturedImageEvent.Saved(photo))
            assertEquals(0, holder.state.value.capture.unsavedPictures)
        }
    }

    @Test
    fun aPictureThatFails_isNoLongerUnsaved() {
        runTest {
            val delegate = delegate()
            delegate.takePicture()
            captures.single()(
                CapturedImageEvent.SaveFailed(
                    cause = ImageSaverException(ImageSaverException.Place.FILE_WRITE),
                    alreadyReported = false,
                ),
            )
            assertEquals(0, holder.state.value.capture.unsavedPictures)
        }
    }

    @Test
    fun aSaveAfterScreenDestruction_settlesOnlyItsOwnRequest() {
        runTest {
            val delegate = delegate()
            delegate.takePicture()
            delegate.takePicture()
            val pending = holder.state.value.capture.pendingPictures
            assertEquals(2, pending.size)
            assertEquals(1, captures.size)
            accepted.complete(Unit)
            assertEquals(2, captures.size)

            delegate.onScreenDestroyed()
            captures.first()(CapturedImageEvent.Saved(photo))
            assertEquals(1, holder.state.value.capture.unsavedPictures)
            assertEquals(photo, pending.first().await())

            captures.last()(
                CapturedImageEvent.SaveFailed(
                    cause = ImageSaverException(ImageSaverException.Place.FILE_WRITE),
                    alreadyReported = true,
                ),
            )
            assertEquals(0, holder.state.value.capture.unsavedPictures)
            assertNull(pending.last().await())
        }
    }

    @Test
    fun cancellationWhileTheQueueIsFull_neverAsksForAnotherImage() {
        runTest {
            val delegate = delegate()
            delegate.takePicture()
            delegate.takePicture()
            val cancelled = holder.state.value.capture.pendingPictures.last()
            delegate.cancelPictureCapture()
            accepted.complete(Unit)

            assertEquals(1, captures.size)
            assertNull(cancelled.await())
            captures.single()(CapturedImageEvent.Saved(photo))
            assertEquals(0, holder.state.value.capture.unsavedPictures)
        }
    }

    private fun TestScope.delegate(): ViewfinderCaptureDelegate {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val captureImage = mockk<CaptureImage>()
        coEvery { captureImage(any(), any(), capture(captures)) } coAnswers {
            captures.last()(CapturedImageEvent.Captured)
            accepted.await()
        }
        val repository = mockk<CapturedItemRepository>(relaxed = true) {
            every { storageLocation } returns flowOf(CapturedItemRepository.MEDIA_STORE_LOCATION)
        }
        val delegate = ViewfinderCaptureDelegateImpl(
            captureImage = captureImage,
            capturePreviewImage = mockk(),
            storeCapturedPreview = mockk(),
            capturedItemRepository = repository,
            notifyPictureSaveFailed = mockk(relaxed = true),
            playCameraSound = mockk(relaxed = true),
            blinkTimerLight = mockk(),
            applicationScope = backgroundScope,
            mainDispatcher = dispatcher,
            defaultDispatcher = dispatcher,
        )
        delegate.bind(scope = backgroundScope, stateHolder = holder)
        delegate.onScreenCreated(
            ViewfinderHost(
                previewTarget = mockk(relaxed = true),
                previewFrames = mockk(relaxed = true),
                thumbnailSize = ThumbnailSize(width = 1, height = 1),
            ),
        )
        return delegate
    }
}
