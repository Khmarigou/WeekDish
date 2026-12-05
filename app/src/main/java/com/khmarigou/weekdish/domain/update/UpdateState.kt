package com.khmarigou.weekdish.domain.update

import java.time.Duration
import java.time.Instant

/** Newer version found for the app. [downloadUrl] is the file itself when the source has one. */
data class AvailableUpdate(
    val version: String,
    val releasePageUrl: String,
    val downloadUrl: String? = null
)

/**
 * What the UI shows about updates. A source that installs updates itself (a store) will add its own steps here,
 * such as a download in progress or an update ready to install.
 */
sealed interface UpdateState {
    data object None : UpdateState

    /** [seen] once the user opened the settings for this version: the badge on the settings button then goes. */
    data class Available(val update: AvailableUpdate, val seen: Boolean) : UpdateState
}

object UpdateCheckPolicy {
    /** At most one request a day, at app launch. */
    val CHECK_INTERVAL: Duration = Duration.ofHours(24)

    fun isCheckDue(lastCheck: Instant?, now: Instant): Boolean =
        lastCheck == null || !now.isBefore(lastCheck.plus(CHECK_INTERVAL)) || now.isBefore(lastCheck)

    /** The update stops showing by itself once the installed version has caught up. */
    fun stateFor(installedVersion: String, latest: AvailableUpdate?, seenVersion: String?): UpdateState {
        if (latest == null) return UpdateState.None
        val installed = AppVersion.parse(installedVersion) ?: return UpdateState.None
        val available = AppVersion.parse(latest.version) ?: return UpdateState.None
        if (available <= installed) return UpdateState.None
        return UpdateState.Available(latest, seen = seenVersion == latest.version)
    }
}
