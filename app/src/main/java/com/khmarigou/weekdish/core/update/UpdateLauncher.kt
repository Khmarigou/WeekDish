package com.khmarigou.weekdish.core.update

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.net.toUri
import com.khmarigou.weekdish.domain.update.AvailableUpdate

/**
 * Starts the update shown by the UI. Takes the activity because a store flow needs one; the GitHub version only
 * opens a link.
 */
fun interface UpdateLauncher {
    fun launch(activity: Activity, update: AvailableUpdate)
}

/** Opens the APK in the browser, which downloads it; the release page when the release has no APK. */
class BrowserUpdateLauncher : UpdateLauncher {
    override fun launch(activity: Activity, update: AvailableUpdate) {
        val intent = Intent(Intent.ACTION_VIEW, (update.downloadUrl ?: update.releasePageUrl).toUri())
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // No browser on the phone: nothing else can open the link.
        }
    }
}
