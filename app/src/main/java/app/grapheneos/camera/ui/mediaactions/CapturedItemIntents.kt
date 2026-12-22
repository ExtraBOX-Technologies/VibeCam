package app.grapheneos.camera.ui.mediaactions

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import androidx.annotation.StringRes
import app.grapheneos.camera.R
import app.grapheneos.camera.data.media.model.CapturedItem
import javax.inject.Inject

internal interface CapturedItemIntents {

    @StringRes
    fun share(
        activity: Activity,
        item: CapturedItem,
    ): Int?

    /** Opens Vibe Photos' list of nearby devices to send [item] to. */
    fun shareNearby(
        activity: Activity,
        item: CapturedItem,
    ): NearbyShareResult

    @StringRes
    fun edit(
        activity: Activity,
        item: CapturedItem,
        useDefaultEditor: Boolean,
    ): Int?

    @StringRes
    fun useAs(
        activity: Activity,
        item: CapturedItem,
    ): Int?
}

internal class CapturedItemIntentsImpl @Inject constructor() : CapturedItemIntents {

    // Some OEM builds grant the shared uri to the target inside startActivity(), which throws a
    // SecurityException when this app has itself lost access to the item (e.g. it was deleted
    // externally, or its persisted uri came from a restored backup). Returns the error message to
    // show, or null on success
    @StringRes
    override fun share(
        activity: Activity,
        item: CapturedItem,
    ): Int? {
        return try {
            val title = activity.getString(R.string.share_image)
            val chooser = Intent.createChooser(sendIntent(item), title)

            activity.startActivity(chooser)
            null
        } catch (e: SecurityException) {
            Log.e(TAG, "unable to share ${item.uiName()}", e)
            R.string.unable_to_share_media
        }
    }

    override fun shareNearby(
        activity: Activity,
        item: CapturedItem,
    ): NearbyShareResult {
        return try {
            val isOpened = VIBE_PHOTOS_PACKAGES.any { packageName ->
                startIfInstalled(
                    activity = activity,
                    intent = sendIntent(item).setPackage(packageName),
                )
            }

            when {
                isOpened -> NearbyShareResult.OPENED
                else -> NearbyShareResult.APP_MISSING
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "unable to share ${item.uiName()} nearby", e)
            NearbyShareResult.FAILED
        }
    }

    // Starting an app works without declaring it in the manifest's queries, unlike looking it up.
    private fun startIfInstalled(
        activity: Activity,
        intent: Intent,
    ): Boolean {
        return try {
            activity.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.i(TAG, "${intent.`package`} is not available", e)
            false
        }
    }

    private fun sendIntent(item: CapturedItem): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, item.uri)
            setDataAndType(item.uri, item.mimeType())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    // The uri grant for a directly started editor is computed inside startActivity() on all Android
    // versions (and inside the chooser start on the OEM builds mentioned above), failing the same way
    // when the item is no longer accessible. Returns the error message to show, or null on success
    @StringRes
    override fun edit(
        activity: Activity,
        item: CapturedItem,
        useDefaultEditor: Boolean,
    ): Int? {
        val intent = Intent(Intent.ACTION_EDIT).apply {
            setDataAndType(item.uri, item.mimeType())
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return try {
            if (useDefaultEditor) {
                activity.startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, activity.getString(R.string.edit_image))

                chooser.putExtra(Intent.EXTRA_AUTO_LAUNCH_SINGLE_CHOICE, false)
                activity.startActivity(chooser)
            }
            null
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "no editor is available", e)
            R.string.no_editor_app_error
        } catch (e: SecurityException) {
            Log.e(TAG, "unable to edit ${item.uiName()}", e)
            R.string.unable_to_edit_media
        }
    }

    // Fails like sharing when the item is no longer accessible. Returns the error message to show, or
    // null on success
    @StringRes
    override fun useAs(
        activity: Activity,
        item: CapturedItem,
    ): Int? {
        val intent = Intent(Intent.ACTION_ATTACH_DATA).apply {
            setDataAndType(item.uri, item.mimeType())
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        return try {
            activity.startActivity(
                Intent.createChooser(intent, activity.getString(R.string.use_as)),
            )
            null
        } catch (e: SecurityException) {
            Log.e(TAG, "unable to use ${item.uiName()} as something else", e)
            R.string.unable_to_use_media
        }
    }

    private companion object {
        private const val TAG = "CapturedItemIntents"

        private val VIBE_PHOTOS_PACKAGES = listOf(
            "tech.extrabox.vibephotos",
            "tech.extrabox.vibephotos.dev",
        )
    }
}
