package com.khmarigou.weekdish.data.update

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.khmarigou.weekdish.domain.repository.UpdateRepository
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import com.khmarigou.weekdish.domain.update.UpdateCheckPolicy
import com.khmarigou.weekdish.domain.update.UpdateState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Clock
import java.time.Instant

/**
 * Updates of the APK published on GitHub: the latest release of the repository is read once a day and the
 * button opens its APK in the browser, which downloads it; Android then installs it over the app (same key).
 */
class GitHubUpdateRepository(
    private val httpClient: OkHttpClient,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock,
    private val installedVersion: String,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : UpdateRepository {

    override val isSupported: Boolean = true

    override fun observeState(): Flow<UpdateState> = dataStore.data
        .map { preferences ->
            if (!preferences.checkEnabled) {
                UpdateState.None
            } else {
                UpdateCheckPolicy.stateFor(installedVersion, preferences.latest, preferences[SEEN_VERSION])
            }
        }
        .distinctUntilChanged()

    override fun observeCheckEnabled(): Flow<Boolean> = dataStore.data.map { it.checkEnabled }.distinctUntilChanged()

    override suspend fun setCheckEnabled(enabled: Boolean) {
        dataStore.edit { it[CHECK_ENABLED] = enabled }
    }

    override suspend fun markSeen(version: String) {
        dataStore.edit { it[SEEN_VERSION] = version }
    }

    override suspend fun checkIfDue() {
        val preferences = dataStore.data.first()
        val now = clock.instant()
        val lastCheck = preferences[LAST_CHECK]?.let(Instant::ofEpochMilli)
        if (!preferences.checkEnabled || !UpdateCheckPolicy.isCheckDue(lastCheck, now)) return

        val answer = fetchLatestRelease() ?: return
        dataStore.edit { edited ->
            edited[LAST_CHECK] = now.toEpochMilli()
            // A repository without a usable release keeps what was found before.
            answer.update?.let { edited.write(it) }
        }
    }

    /** Null on a network failure, so that the next launch tries again. */
    private suspend fun fetchLatestRelease(): Answer? = withContext(ioDispatcher) {
        val request = Request.Builder()
            .url(LATEST_RELEASE_URL)
            .header("Accept", "application/vnd.github+json")
            .build()
        try {
            httpClient.newCall(request).execute().use { response ->
                // 404: no release published yet. Other errors (rate limit...) also wait for the next day.
                Answer(if (response.isSuccessful) GitHubReleaseParser.parse(response.body.string()) else null)
            }
        } catch (_: IOException) {
            null
        }
    }

    private class Answer(val update: AvailableUpdate?)

    private val Preferences.checkEnabled: Boolean get() = this[CHECK_ENABLED] ?: true

    private val Preferences.latest: AvailableUpdate?
        get() {
            val version = this[LATEST_VERSION] ?: return null
            val page = this[LATEST_PAGE_URL] ?: return null
            return AvailableUpdate(version, page, this[LATEST_DOWNLOAD_URL])
        }

    private fun MutablePreferences.write(update: AvailableUpdate) {
        this[LATEST_VERSION] = update.version
        this[LATEST_PAGE_URL] = update.releasePageUrl
        val download = update.downloadUrl
        if (download != null) this[LATEST_DOWNLOAD_URL] = download else remove(LATEST_DOWNLOAD_URL)
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/Khmarigou/WeekDish/releases/latest"
        val CHECK_ENABLED = booleanPreferencesKey("update_check_enabled")
        val LAST_CHECK = longPreferencesKey("update_last_check")
        val LATEST_VERSION = stringPreferencesKey("update_latest_version")
        val LATEST_PAGE_URL = stringPreferencesKey("update_latest_page_url")
        val LATEST_DOWNLOAD_URL = stringPreferencesKey("update_latest_download_url")
        val SEEN_VERSION = stringPreferencesKey("update_seen_version")
    }
}
