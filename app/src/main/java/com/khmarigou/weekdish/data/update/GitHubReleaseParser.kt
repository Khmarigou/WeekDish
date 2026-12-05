package com.khmarigou.weekdish.data.update

import com.khmarigou.weekdish.domain.update.AvailableUpdate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Reads the answer of the GitHub API for the latest release of the repository. */
object GitHubReleaseParser {

    private val json = Json { ignoreUnknownKeys = true }

    /** Null when the answer is not a usable release. */
    fun parse(body: String): AvailableUpdate? {
        val release = try {
            json.decodeFromString<GitHubRelease>(body)
        } catch (_: SerializationException) {
            return null
        } catch (_: IllegalArgumentException) {
            return null
        }
        if (release.draft || release.prerelease || release.tagName.isBlank() || release.htmlUrl.isBlank()) return null
        return AvailableUpdate(
            version = release.tagName.trim().removePrefix("v").removePrefix("V"),
            releasePageUrl = release.htmlUrl,
            downloadUrl = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }?.downloadUrl
        )
    }

    @Serializable
    private data class GitHubRelease(
        @SerialName("tag_name") val tagName: String = "",
        @SerialName("html_url") val htmlUrl: String = "",
        val draft: Boolean = false,
        val prerelease: Boolean = false,
        val assets: List<GitHubAsset> = emptyList()
    )

    @Serializable
    private data class GitHubAsset(
        val name: String = "",
        @SerialName("browser_download_url") val downloadUrl: String? = null
    )
}
