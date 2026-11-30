package com.khmarigou.weekdish.domain.model

data class ImportedRecipeDraft(
    val title: String,
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val tags: List<String> = emptyList(),
    val rawIngredientLines: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val imageUri: String? = null,
    val sourceUrl: String
)

enum class ImportFailureReason {
    INVALID_URL,
    NETWORK_ERROR,
    NO_RECIPE_FOUND
}

sealed interface RecipeImportResult {
    data class Success(val draft: ImportedRecipeDraft) : RecipeImportResult
    data class Failure(val reason: ImportFailureReason) : RecipeImportResult
}
