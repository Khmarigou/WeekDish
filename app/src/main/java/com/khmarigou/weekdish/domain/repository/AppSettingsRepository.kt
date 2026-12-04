package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    fun observeSettings(): Flow<AppSettings>

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setDynamicColor(enabled: Boolean)

    suspend fun setDefaultServings(servings: Int)

    suspend fun setRecipeViewMode(mode: RecipeViewMode)

    suspend fun setRecipeSearchSites(sites: List<String>)

    /** Back to the default sites, which then follow the app language again. */
    suspend fun resetRecipeSearchSites()

    suspend fun setTabVisible(tab: OptionalTab, visible: Boolean)
}
