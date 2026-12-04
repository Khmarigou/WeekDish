package com.khmarigou.weekdish.domain.recipeimport

import java.net.URI

/** Decides what to do with a link shared or typed by the user. */
object RecipeLinks {

    private val urlRegex = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    /** A browser or an app sharing a page sends its link, at most with a short sentence around it. */
    private const val MAX_WORDS_AROUND_LINK = 20

    /**
     * Sites that hide their posts behind a login and give no recipe data to read: importing their links
     * cannot work, so the user is told to copy the text of the post instead.
     */
    private val socialNetworkDomains = listOf(
        "instagram.com", "facebook.com", "fb.com", "fb.watch", "tiktok.com", "threads.net", "threads.com",
        "x.com", "twitter.com", "snapchat.com", "youtube.com", "youtu.be"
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
        val withScheme = if (url.contains("://")) url.trim() else "https://${url.trim()}"
        val host = runCatching { URI(withScheme).host }.getOrNull()?.lowercase()?.removePrefix("www.") ?: return false
        return socialNetworkDomains.any { host == it || host.endsWith(".$it") }
    }
}
