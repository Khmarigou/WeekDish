package com.khmarigou.weekdish.domain.recipesearch

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** Builds web searches restricted to a list of recipe sites. Pure Kotlin, no Android dependency. */
object RecipeWebSearch {

    /** Well-known French-language recipe sites, used until the user edits the list. */
    val FRENCH_SITES: List<String> = listOf(
        "marmiton.org",
        "750g.com",
        "cuisineaz.com",
        "cuisine.journaldesfemmes.fr",
        "ptitchef.com",
        "ricardocuisine.com"
    )

    /** Well-known English-language recipe sites, all checked to import through their schema.org data. */
    val ENGLISH_SITES: List<String> = listOf(
        "allrecipes.com",
        "bbcgoodfood.com",
        "seriouseats.com",
        "simplyrecipes.com",
        "loveandlemons.com",
        "bonappetit.com"
    )

    /** Default sites for the app [language] ("fr", "en"...); French for any other language, like the interface. */
    fun defaultSites(language: String = Locale.getDefault().language): List<String> =
        if (language == ENGLISH) ENGLISH_SITES else FRENCH_SITES

    private const val ENGLISH = "en"

    private const val SEARCH_BASE_URL = "https://www.google.com/search"
    private val domainRegex = Regex("^(?=.{4,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$")

    /**
     * Reduces what the user typed ("https://www.Marmiton.org/recettes/") to a bare domain
     * ("marmiton.org"), or null when it is not a usable domain.
     */
    fun normalizeSite(raw: String): String? {
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        if (trimmed.isEmpty()) return null
        val withScheme = if ("://" in trimmed) trimmed else "https://$trimmed"
        val host = runCatching { URI(withScheme).host }.getOrNull() ?: return null
        val domain = host.removePrefix("www.")
        return domain.takeIf { domainRegex.matches(it) }
    }

    /** Google results for [query] in the app [language], limited to [sites] when the list is not empty. */
    fun buildSearchUrl(query: String, sites: List<String>, language: String = Locale.getDefault().language): String {
        val siteFilter = sites.distinct().joinToString(separator = " OR ") { "site:$it" }
        val fullQuery = if (siteFilter.isEmpty()) query.trim() else "${query.trim()} ($siteFilter)"
        return "$SEARCH_BASE_URL?q=${URLEncoder.encode(fullQuery, Charsets.UTF_8.name())}&hl=${if (language == ENGLISH) ENGLISH else "fr"}"
    }

    /** True for search engine pages, where importing a recipe makes no sense. */
    fun isSearchEnginePage(url: String): Boolean {
        val host = runCatching { URI(url).host }.getOrNull()?.lowercase(Locale.ROOT) ?: return true
        return host == "google.com" || host.endsWith(".google.com") ||
            host.matches(Regex("(.+\\.)?google\\.[a-z.]{2,6}")) ||
            host.endsWith("gstatic.com")
    }
}
