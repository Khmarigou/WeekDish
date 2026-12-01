package com.khmarigou.weekdish.feature.recipes.edit

data class RecipeEditUiState(
    val isLoading: Boolean = false,
    val imageUri: String? = null,
    val isImportingImage: Boolean = false,
    val showImageError: Boolean = false,
    /** Set when the camera must be opened to write into this uri; cleared once launched. */
    val cameraTargetUri: String? = null,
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
