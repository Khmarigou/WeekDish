package com.khmarigou.weekdish.domain.model

import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import java.util.Locale

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Layout of the recipes tab: large image cards in two columns, or a compact one-line list. */
enum class RecipeViewMode { GRID, LIST }

/** Main tabs the user can hide; the recipes tab is always shown. */
enum class OptionalTab { PLANNER, SHOPPING, PANTRY }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You colors from the wallpaper (Android 12+); otherwise the app's own palette. */
    val dynamicColor: Boolean = true,
    /** Servings used by a week of the planner that has no setting of its own yet. */
    val defaultServings: Int = WeekPlan.DEFAULT_SERVINGS,
    val recipeViewMode: RecipeViewMode = RecipeViewMode.GRID,
    /**
     * Sites chosen by the user for the web recipe search (empty means the whole web), or null when never edited:
     * the defaults of the app language then apply, see [recipeSearchSites].
     */
    val customRecipeSearchSites: List<String>? = null,
    val hiddenTabs: Set<OptionalTab> = emptySet()
) {
    fun isTabVisible(tab: OptionalTab): Boolean = tab !in hiddenTabs

    /** Sites the web recipe search is restricted to, for the app [language]. */
    fun recipeSearchSites(language: String = Locale.getDefault().language): List<String> =
        customRecipeSearchSites ?: RecipeWebSearch.defaultSites(language)
}
