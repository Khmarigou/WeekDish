package com.khmarigou.weekdish.data.preferences

import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import java.util.Locale
import org.junit.Test

class DataStoreAppSettingsRepositoryTest {

    @Test
    fun `settings default, persist and clamp servings`() = runTest {
        val dataStore = InMemoryPreferencesDataStore()
        val repository = DataStoreAppSettingsRepository(dataStore)
        val excluded = DataStorePlannerPreferencesRepository(dataStore)

        assertEquals(AppSettings(), repository.observeSettings().first())

        repository.setThemeMode(ThemeMode.DARK)
        repository.setDynamicColor(false)
        repository.setDefaultServings(120)
        repository.setRecipeViewMode(RecipeViewMode.LIST)
        excluded.setExcludedTags(setOf("Dessert"))

        val saved = repository.observeSettings().first()
        assertEquals(RecipeViewMode.LIST, saved.recipeViewMode)
        assertEquals(ThemeMode.DARK, saved.themeMode)
        assertFalse(saved.dynamicColor)
        assertEquals(50, saved.defaultServings)
        assertEquals(RecipeWebSearch.FRENCH_SITES, saved.recipeSearchSites())
        repository.setRecipeSearchSites(listOf("marmiton.org", "750g.com", "marmiton.org"))
        assertEquals(listOf("marmiton.org", "750g.com"), repository.observeSettings().first().recipeSearchSites())
        // Removing every site is remembered, not replaced by the defaults.
        repository.setRecipeSearchSites(emptyList())
        assertEquals(emptyList<String>(), repository.observeSettings().first().recipeSearchSites())

        // Both repositories share one store without stepping on each other's keys.
        assertEquals(setOf("Dessert"), excluded.observeExcludedTags().first())
    }

    @Test
    fun `unedited sites follow the app language, and reset goes back to that`() = runTest {
        val repository = DataStoreAppSettingsRepository(InMemoryPreferencesDataStore())
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            assertEquals(RecipeWebSearch.ENGLISH_SITES, repository.observeSettings().first().recipeSearchSites())

            repository.setRecipeSearchSites(listOf("food52.com"))
            Locale.setDefault(Locale.FRENCH)
            assertEquals(listOf("food52.com"), repository.observeSettings().first().recipeSearchSites())

            repository.resetRecipeSearchSites()
            assertEquals(RecipeWebSearch.FRENCH_SITES, repository.observeSettings().first().recipeSearchSites())
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `tabs are all shown by default and can be hidden then shown again`() = runTest {
        val repository = DataStoreAppSettingsRepository(InMemoryPreferencesDataStore())
        assertEquals(emptySet<OptionalTab>(), repository.observeSettings().first().hiddenTabs)

        repository.setTabVisible(OptionalTab.PANTRY, visible = false)
        repository.setTabVisible(OptionalTab.PLANNER, visible = false)
        repository.setTabVisible(OptionalTab.PLANNER, visible = true)

        val settings = repository.observeSettings().first()
        assertEquals(setOf(OptionalTab.PANTRY), settings.hiddenTabs)
        assertFalse(settings.isTabVisible(OptionalTab.PANTRY))
    }
}
