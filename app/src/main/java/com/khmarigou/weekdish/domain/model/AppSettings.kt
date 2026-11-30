package com.khmarigou.weekdish.domain.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Layout of the recipes tab: large image cards in two columns, or a compact one-line list. */
enum class RecipeViewMode { GRID, LIST }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Material You colors from the wallpaper (Android 12+); otherwise the app's own palette. */
    val dynamicColor: Boolean = true,
    /** Servings used by a week of the planner that has no setting of its own yet. */
    val defaultServings: Int = WeekPlan.DEFAULT_SERVINGS,
    val recipeViewMode: RecipeViewMode = RecipeViewMode.GRID
)
