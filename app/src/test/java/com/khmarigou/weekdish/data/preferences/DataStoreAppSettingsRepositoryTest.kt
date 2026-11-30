package com.khmarigou.weekdish.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * In-memory DataStore: the file-backed one cannot replace its file atomically on a Windows JVM,
 * which only affects local unit tests, not the app on Android.
 */
private class InMemoryPreferencesDataStore : DataStore<Preferences> {
    private val state = MutableStateFlow(emptyPreferences())

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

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
        assertEquals(RecipeWebSearch.DEFAULT_SITES, saved.recipeSearchSites)
        repository.setRecipeSearchSites(listOf("marmiton.org", "750g.com", "marmiton.org"))
        assertEquals(listOf("marmiton.org", "750g.com"), repository.observeSettings().first().recipeSearchSites)
        // Removing every site is remembered, not replaced by the defaults.
        repository.setRecipeSearchSites(emptyList())
        assertEquals(emptyList<String>(), repository.observeSettings().first().recipeSearchSites)

        // Both repositories share one store without stepping on each other's keys.
        assertEquals(setOf("Dessert"), excluded.observeExcludedTags().first())
    }
}
