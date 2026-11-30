package com.khmarigou.weekdish.feature.recipes.edit

data class RecipeEditUiState(
    val isLoading: Boolean = false,
    val isEditMode: Boolean = false,
    val title: String = "",
    val showTitleError: Boolean = false,
    val ingredientsText: String = "",
    val stepsText: String = "",
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeText: String = "",
    val cookTimeText: String = "",
    val selectedTags: List<String> = emptyList(),
    val existingTags: List<String> = emptyList(),
    val customTagInput: String = "",
    val isSaving: Boolean = false,
    val showSaveError: Boolean = false,
    val savedRecipeId: Long? = null
)
