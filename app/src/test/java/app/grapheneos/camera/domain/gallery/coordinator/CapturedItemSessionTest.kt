package app.grapheneos.camera.domain.gallery.coordinator

import android.net.Uri
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.data.media.repository.CapturedItemRepository
import app.grapheneos.camera.domain.gallery.mapper.VisibleCaptureMapperImpl
import app.grapheneos.camera.testutil.cameraEntryPoint
import io.mockk.coEvery
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CapturedItemSessionTest {

    private val stored = CapturedItem(
        type = CapturedItemType.IMAGE,
        dateString = "20260920_120000_000",
        uri = Uri.parse("content://media/external/images/media/1"),
    )
    private val repository = mockk<CapturedItemRepository>(relaxUnitFun = true)

    @Test
    fun construction_doesNotReadTheLastPhoto() {
        runTest {
            coEvery { repository.migrateStoredCaptures() } returns null
            every { repository.lastCapturedItem } returns flowOf(stored)
            val session = session()

            verify(exactly = 0) { repository.lastCapturedItem }
            assertNull(session.lastCapturedItem)
            session.prepare()
            assertEquals(stored, session.lastCapturedItem)
        }
    }

    @Test
    fun aCaptureDuringStartup_survivesALateStorageRead() {
        runTest {
            val started = CompletableDeferred<Unit>()
            val resume = CompletableDeferred<Unit>()
            coEvery { repository.migrateStoredCaptures() } returns null
            every { repository.lastCapturedItem } returns flow {
                started.complete(Unit)
                resume.await()
                emit(stored)
            }
            val session = session()
            val job = backgroundScope.launch(StandardTestDispatcher(testScheduler)) {
                session.prepare()
                session.trackLastCapturedItem()
            }
            started.await()
            val fresh = stored.copy(uri = Uri.parse("content://media/external/images/media/2"))
            session.recordCapturedItem(fresh)
            resume.complete(Unit)
            job.join()

            assertEquals(fresh, session.lastCapturedItem)
        }
    }

    @Test
    fun aSecureSession_neverReadsTheOwnersMedia() {
        runTest {
            val session = session(secure = true)
            session.prepare()
            session.trackLastCapturedItem()

            assertNull(session.lastCapturedItem)
            confirmVerified(repository)
        }
    }

    private fun session(secure: Boolean = false): CapturedItemSession {
        val entryPoint = cameraEntryPoint(isSecureSession = secure)
        return CapturedItemSessionImpl(
            capturedItemRepository = repository,
            visibleCaptureMapper = VisibleCaptureMapperImpl(entryPoint),
            entryPoint = entryPoint,
        )
    }
}
