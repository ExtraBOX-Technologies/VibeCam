package app.grapheneos.camera.domain.capture.usecase

import android.graphics.Bitmap
import android.net.Uri
import app.grapheneos.camera.data.media.repository.CaptureOutputRepository
import app.grapheneos.camera.di.core.DefaultDispatcher
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

interface StoreCapturedPreview {
    suspend operator fun invoke(uri: Uri, bitmap: Bitmap): Boolean
}

internal class StoreCapturedPreviewImpl @Inject constructor(
    private val captureOutputRepository: CaptureOutputRepository,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : StoreCapturedPreview {

    override suspend fun invoke(
        uri: Uri,
        bitmap: Bitmap,
    ): Boolean {
        return withContext(defaultDispatcher) {
            val bytes = ByteArrayOutputStream()
            val isEncoded = bitmap.compress(compressFormat(uri), FULL_QUALITY, bytes)

            isEncoded && captureOutputRepository.write(
                uri = uri,
                bytes = bytes.toByteArray(),
            ).isSuccess
        }
    }

    private fun compressFormat(uri: Uri): Bitmap.CompressFormat {
        return when {
            uri.path?.endsWith(PNG_EXTENSION) == true -> Bitmap.CompressFormat.PNG
            else -> Bitmap.CompressFormat.JPEG
        }
    }

    private companion object {
        private const val FULL_QUALITY = 100
        private const val PNG_EXTENSION = ".png"
    }
}
