package com.khmarigou.weekdish.feature.settings

import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeAppSettingsRepository(initial: AppSettings = AppSettings()) : AppSettingsRepository {
    val settings = MutableStateFlow(initial)

    override fun observeSettings(): Flow<AppSettings> = settings

    override suspend fun setThemeMode(mode: ThemeMode) = settings.update { it.copy(themeMode = mode) }

    override suspend fun setDynamicColor(enabled: Boolean) = settings.update { it.copy(dynamicColor = enabled) }

    override suspend fun setDefaultServings(servings: Int) = settings.update { it.copy(defaultServings = servings) }

    override suspend fun setRecipeViewMode(mode: RecipeViewMode) = settings.update { it.copy(recipeViewMode = mode) }

    override suspend fun setRecipeSearchSites(sites: List<String>) =
        settings.update { it.copy(customRecipeSearchSites = sites.distinct()) }

    override suspend fun resetRecipeSearchSites() =
        settings.update { it.copy(customRecipeSearchSites = null) }

    override suspend fun setTabVisible(tab: OptionalTab, visible: Boolean) =
        settings.update { it.copy(hiddenTabs = if (visible) it.hiddenTabs - tab else it.hiddenTabs + tab) }
}
