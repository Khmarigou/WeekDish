package com.khmarigou.weekdish.domain.model

/** A tag the user can give to recipes, and how many recipes carry it (0 for a tag nothing uses yet). */
data class RecipeTag(val name: String, val recipeCount: Int = 0)
