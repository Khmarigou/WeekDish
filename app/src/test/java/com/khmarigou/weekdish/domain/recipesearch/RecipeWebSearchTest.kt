package com.khmarigou.weekdish.domain.recipesearch

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder

class RecipeWebSearchTest {

    private fun decodedQuery(url: String): String =
        URLDecoder.decode(url.substringAfter("q=").substringBefore("&"), Charsets.UTF_8.name())

    @Test
    fun `search is restricted to the given sites and encoded`() {
        val url = RecipeWebSearch.buildSearchUrl("  crêpes & sucre ", listOf("marmiton.org", "750g.com", "marmiton.org"))

        assertTrue(url.startsWith("https://www.google.com/search?q="))
        assertTrue(url.endsWith("&hl=fr"))
        assertFalse(url.contains(" "))
        assertEquals("crêpes & sucre (site:marmiton.org OR site:750g.com)", decodedQuery(url))
    }

    @Test
    fun `an empty site list searches the whole web`() {
        assertEquals("gratin", decodedQuery(RecipeWebSearch.buildSearchUrl("gratin", emptyList())))
    }

    @Test
    fun `sites typed by the user are reduced to a bare domain`() {
        assertEquals("marmiton.org", RecipeWebSearch.normalizeSite("https://www.Marmiton.org/recettes/"))
        assertEquals("cuisine.journaldesfemmes.fr", RecipeWebSearch.normalizeSite(" cuisine.journaldesfemmes.fr "))
        assertEquals("750g.com", RecipeWebSearch.normalizeSite("750g.com:443/path?x=1"))
        assertNull(RecipeWebSearch.normalizeSite(""))
        assertNull(RecipeWebSearch.normalizeSite("pas un site"))
        assertNull(RecipeWebSearch.normalizeSite("localhost"))
    }

    @Test
    fun `google pages are recognised as search pages`() {
        assertTrue(RecipeWebSearch.isSearchEnginePage("https://www.google.com/search?q=x"))
        assertTrue(RecipeWebSearch.isSearchEnginePage("https://consent.google.fr/ml?continue=x"))
        assertTrue(RecipeWebSearch.isSearchEnginePage("pas une url"))
        assertFalse(RecipeWebSearch.isSearchEnginePage("https://www.marmiton.org/recettes/recette_crepes.aspx"))
    }

    @Test
    fun `default sites are valid domains`() {
        RecipeWebSearch.FRENCH_SITES.forEach { assertEquals(it, RecipeWebSearch.normalizeSite(it)) }
    }

    @Test
    fun `default sites and search language follow the app language`() {
        assertEquals(RecipeWebSearch.ENGLISH_SITES, RecipeWebSearch.defaultSites("en"))
        assertEquals(RecipeWebSearch.FRENCH_SITES, RecipeWebSearch.defaultSites("fr"))
        assertEquals(RecipeWebSearch.FRENCH_SITES, RecipeWebSearch.defaultSites("de"))
        RecipeWebSearch.ENGLISH_SITES.forEach { assertEquals(it, RecipeWebSearch.normalizeSite(it)) }
        assertTrue(RecipeWebSearch.buildSearchUrl("pancakes", emptyList(), language = "en").endsWith("&hl=en"))
        assertTrue(RecipeWebSearch.buildSearchUrl("crêpes", emptyList(), language = "fr").endsWith("&hl=fr"))
    }
}
