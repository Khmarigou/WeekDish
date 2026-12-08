package com.khmarigou.weekdish.domain.recipeimport

import com.khmarigou.weekdish.core.recipetext.FreeTextRecipeParser
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.flow.first

/** Reads a recipe from free text with the help of the user's own ingredients and default servings. */
class RecipeTextReader(
    private val recipeRepository: RecipeRepository,
    private val settingsRepository: AppSettingsRepository
) {
    suspend fun read(text: String, suggestedTitle: String?): ImportedRecipeDraft? {
        val knownIngredients = recipeRepository.observeRecipes().first()
            .flatMap { recipe -> recipe.ingredients.map { it.ingredient.name } }
            .toSet()
        val defaultServings = settingsRepository.observeSettings().first().defaultServings
        return FreeTextRecipeParser.parse(
            text = text,
            suggestedTitle = suggestedTitle,
            knownIngredients = knownIngredients,
            defaultServings = defaultServings
        )
    }
}
