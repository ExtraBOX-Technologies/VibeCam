package app.grapheneos.camera.ui.gallery.screen.delegate

import android.net.Uri
import app.grapheneos.camera.data.media.model.CapturedItem
import app.grapheneos.camera.data.media.model.CapturedItemType
import app.grapheneos.camera.domain.gallery.model.CapturedItemRestoring
import app.grapheneos.camera.domain.gallery.model.CapturedItemTrashing
import app.grapheneos.camera.domain.gallery.usecase.DeleteCapturedItem
import app.grapheneos.camera.domain.gallery.usecase.RestoreCapturedItem
import app.grapheneos.camera.domain.gallery.usecase.TrashCapturedItem
import app.grapheneos.camera.ui.gallery.screen.GalleryStateHolder
import app.grapheneos.camera.ui.gallery.screen.model.GalleryDialog
import app.grapheneos.camera.ui.gallery.screen.model.GalleryState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GalleryDeletionDelegateTest {

    private val photo = CapturedItem(
        type = CapturedItemType.IMAGE,
        dateString = "20231015_120000_000",
        uri = Uri.parse("content://media/external/images/media/1"),
    )
    private val other = photo.copy(uri = Uri.parse("content://media/external/images/media/2"))
    private val holder = GalleryStateHolder(GalleryState(items = listOf(photo, other)))
    private val trash = mockk<TrashCapturedItem>()
    private val restore = mockk<RestoreCapturedItem>()
    private val delete = mockk<DeleteCapturedItem>()

    @Test
    fun aRefreshReplacingTheTarget_dismissesConfirmationAndIgnoresALateTap() {
        runTest {
            coEvery { trash(photo) } returns CapturedItemTrashing.NotTrashable
            val delegate = delegate()
            delegate.delete()
            assertEquals(GalleryDialog.DeleteConfirmation(photo), holder.state.value.dialog)

            holder.update { state -> state.withItems(listOf(other)) }
            assertNull(holder.state.value.dialog)
            delegate.confirm()

            coVerify(exactly = 0) { delete(any()) }
        }
    }

    @Test
    fun aRefreshDuringTrashCheck_doesNotAskToDeleteTheReplacement() {
        runTest {
            coEvery { trash(photo) } coAnswers {
                holder.update { state -> state.withItems(listOf(other)) }
                CapturedItemTrashing.NotTrashable
            }
            val delegate = delegate()
            delegate.delete()
            assertNull(holder.state.value.dialog)
            delegate.confirm()
            coVerify(exactly = 0) { delete(any()) }
        }
    }

    @Test
    fun undo_whenStorageAlreadyListedThePhoto_selectsItsExistingPage() {
        runTest {
            coEvery { trash(photo) } returns CapturedItemTrashing.Trashed
            coEvery { restore(photo) } coAnswers {
                holder.update { state -> state.withItems(listOf(other, photo)) }
                CapturedItemRestoring.Restored
            }
            val delegate = delegate()
            delegate.delete()
            assertEquals(listOf(other), holder.state.value.items)
            delegate.undo()

            val state = holder.state.value
            assertEquals(listOf(other, photo), state.items)
            assertEquals(1, state.currentIndex)
            assertEquals(1, state.settledIndex)
        }
    }

    private fun TestScope.delegate(): GalleryDeletionDelegate {
        val delegate = GalleryDeletionDelegateImpl(
            trashCapturedItem = trash,
            restoreCapturedItem = restore,
            deleteTrashedItem = mockk(),
            deleteCapturedItem = delete,
            applicationScope = backgroundScope,
            defaultDispatcher = StandardTestDispatcher(testScheduler),
        )
        delegate.bind(holder)
        return delegate
    }
}
