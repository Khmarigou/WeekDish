package com.khmarigou.weekdish.domain.model

data class ImportedRecipeDraft(
    val title: String,
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val rawIngredientLines: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    /** Photos of the steps, by index in [steps]: only recipes received from another WeekDish user have some. */
    val stepImageUris: Map<Int, String> = emptyMap(),
    val imageUri: String? = null,
    val sourceUrl: String? = null,
    /** Only filled for recipes received from another WeekDish user: web imports leave tagging to the user. */
    val tags: List<String> = emptyList()
)

enum class ImportFailureReason {
    INVALID_URL,
    NETWORK_ERROR,
    /** The site answered with an error status (blocked, missing page...). */
    HTTP_ERROR,
    /** TLS failed, typically because the device date is wrong. */
    SECURE_CONNECTION_ERROR,
    NO_RECIPE_FOUND,
    /** Threads, X… or a post that could not be read (private, changed page): the text has to be copied instead. */
    SOCIAL_NETWORK,
    /** The text of the video or post was read, but holds no recipe. */
    NO_RECIPE_IN_VIDEO
}

sealed interface RecipeImportResult {
    data class Success(val draft: ImportedRecipeDraft) : RecipeImportResult
    data class Failure(val reason: ImportFailureReason) : RecipeImportResult
}
