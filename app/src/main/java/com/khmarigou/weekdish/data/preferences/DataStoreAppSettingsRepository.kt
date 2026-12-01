package com.khmarigou.weekdish.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class DataStoreAppSettingsRepository(
    private val dataStore: DataStore<Preferences>
) : AppSettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = dataStore.data
        .map { preferences ->
            val defaults = AppSettings()
            AppSettings(
                themeMode = preferences[THEME_MODE]
                    ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                    ?: defaults.themeMode,
                dynamicColor = preferences[DYNAMIC_COLOR] ?: defaults.dynamicColor,
                defaultServings = preferences[DEFAULT_SERVINGS]?.coerceIn(MIN_SERVINGS, MAX_SERVINGS)
                    ?: defaults.defaultServings,
                recipeViewMode = preferences[RECIPE_VIEW_MODE]
                    ?.let { runCatching { RecipeViewMode.valueOf(it) }.getOrNull() }
                    ?: defaults.recipeViewMode,
                // Absent key means "never edited": the defaults of the current app language. An empty value
                // means the user removed every site.
                recipeSearchSites = preferences[RECIPE_SEARCH_SITES]
                    ?.split(SITES_SEPARATOR)
                    ?.filter { it.isNotBlank() }
                    ?: RecipeWebSearch.defaultSites()
            )
        }
        .distinctUntilChanged()

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { it[DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setDefaultServings(servings: Int) {
        dataStore.edit { it[DEFAULT_SERVINGS] = servings.coerceIn(MIN_SERVINGS, MAX_SERVINGS) }
    }

    override suspend fun setRecipeViewMode(mode: RecipeViewMode) {
        dataStore.edit { it[RECIPE_VIEW_MODE] = mode.name }
    }

    override suspend fun setRecipeSearchSites(sites: List<String>) {
        dataStore.edit { it[RECIPE_SEARCH_SITES] = sites.distinct().joinToString(SITES_SEPARATOR) }
    }

    override suspend fun resetRecipeSearchSites() {
        dataStore.edit { it.remove(RECIPE_SEARCH_SITES) }
    }

    private companion object {
        const val SITES_SEPARATOR = "\n"
        const val MIN_SERVINGS = 1
        const val MAX_SERVINGS = 50
        val THEME_MODE = stringPreferencesKey("settings_theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("settings_dynamic_color")
        val DEFAULT_SERVINGS = intPreferencesKey("settings_default_servings")
        val RECIPE_VIEW_MODE = stringPreferencesKey("settings_recipe_view_mode")
        val RECIPE_SEARCH_SITES = stringPreferencesKey("settings_recipe_search_sites")
    }
}
