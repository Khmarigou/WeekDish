package com.khmarigou.weekdish.domain.recipeimport

import java.net.URI

/** Sites whose video pages show the description written by the author to everyone. */
enum class VideoPlatform { YOUTUBE, TIKTOK }

/** Decides what to do with a link shared or typed by the user. */
object RecipeLinks {

    private val urlRegex = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    private val instagramPostRegex = Regex("instagram[.]com/(?:[^/?#]+/)?(?:p|reel|reels|tv)/([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE)

    private val photoPostRegex = Regex("/@([^/?#]*)/photo/([0-9]+)")

    /** A browser or an app sharing a page sends its link, at most with a short sentence around it. */
    private const val MAX_WORDS_AROUND_LINK = 20

    /**
     * Sites that hide their posts behind a login and give no recipe data to read: importing their links
     * cannot work, so the user is told to copy the text of the post instead.
     */
    private val socialNetworkDomains = listOf(
        "instagram.com", "threads.net", "threads.com",
        "x.com", "twitter.com", "snapchat.com"
    )

    private val facebookDomains = listOf("facebook.com", "fb.com", "fb.watch")

    private val videoDomains = mapOf(
        "youtube.com" to VideoPlatform.YOUTUBE,
        "youtu.be" to VideoPlatform.YOUTUBE,
        "tiktok.com" to VideoPlatform.TIKTOK
    )

    /**
     * The link to import when a shared text is only a link ("https://…", or "Regarde cette recette :
     * https://…"), or null when the text itself is to be read as a recipe.
     */
    fun linkToImport(sharedText: String): String? {
        val links = urlRegex.findAll(sharedText).map { it.value.trimEnd('.', ',', ')', ';', '!', '?') }.toList()
        if (links.size != 1) return null
        val around = urlRegex.replace(sharedText, " ").trim()
        if (around.lines().count { it.isNotBlank() } > 1) return null
        val words = around.split(Regex("\\s+")).count { it.isNotBlank() }
        return links.single().takeIf { words <= MAX_WORDS_AROUND_LINK }
    }

    fun isSocialNetwork(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return socialNetworkDomains.any { host.belongsTo(it) }
    }

    /** Public Facebook posts can be read, whatever their kind: text, photo, video or reel. */
    fun isFacebook(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return facebookDomains.any { host.belongsTo(it) }
    }

    /** The video site [url] points to, or null for any other site. */
    fun videoPlatform(url: String): VideoPlatform? {
        val host = hostOf(url) ?: return null
        return videoDomains.entries.firstOrNull { host.belongsTo(it.key) }?.value
    }

    /**
     * The page of a TikTok photo post does not hold its caption, but the same post asked as a video does.
     * Returns that other address, or null when [url] is not a photo post.
     */
    fun tikTokCaptionUrl(url: String): String? {
        if (videoPlatform(url) != VideoPlatform.TIKTOK) return null
        val (account, id) = photoPostRegex.find(url)?.destructured ?: return null
        return "https://www.tiktok.com/@$account/video/$id"
    }

    /** The code of the Instagram post or reel [url] points to, or null for any other address. */
    fun instagramPostCode(url: String): String? {
        val host = hostOf(url) ?: return null
        if (!host.belongsTo("instagram.com")) return null
        return instagramPostRegex.find(url)?.groupValues?.get(1)
    }

    private fun hostOf(url: String): String? {
        val withScheme = if (url.contains("://")) url.trim() else "https://${url.trim()}"
        return runCatching { URI(withScheme).host }.getOrNull()?.lowercase()
    }

    private fun String.belongsTo(domain: String): Boolean = this == domain || endsWith(".$domain")
}
