package app.grapheneos.camera.domain.capture.coordinator

import app.grapheneos.camera.di.core.ApplicationScope
import app.grapheneos.camera.di.core.DefaultDispatcher
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

interface CapturedImagePipeline {

    suspend fun enqueueExtraction(extraction: suspend () -> Unit)

    suspend fun enqueueWrite(write: suspend () -> Unit)

    suspend fun enqueueThumbnail(thumbnail: suspend () -> Unit)
}

internal class CapturedImagePipelineImpl @Inject constructor(
    @ApplicationScope applicationScope: CoroutineScope,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : CapturedImagePipeline {

    private val extractions = Channel<suspend () -> Unit>(capacity = STAGE_CAPACITY)
    private val writes = Channel<suspend () -> Unit>(capacity = STAGE_CAPACITY)
    private val thumbnails = Channel<suspend () -> Unit>(capacity = STAGE_CAPACITY)

    init {
        listOf(
            extractions,
            writes,
            thumbnails,
        ).forEach { stage ->
            applicationScope.launch(defaultDispatcher) {
                for (work in stage) {
                    work()
                }
            }
        }
    }

    override suspend fun enqueueExtraction(extraction: suspend () -> Unit) {
        extractions.send(extraction)
    }

    override suspend fun enqueueWrite(write: suspend () -> Unit) {
        writes.send(write)
    }

    override suspend fun enqueueThumbnail(thumbnail: suspend () -> Unit) {
        thumbnails.send(thumbnail)
    }

    private companion object {
        const val STAGE_CAPACITY = 1
    }
}
