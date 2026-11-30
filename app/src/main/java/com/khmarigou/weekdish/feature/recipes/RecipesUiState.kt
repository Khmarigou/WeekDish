package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.Recipe

data class RecipesUiState(
    val recipes: List<Recipe> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedTag: String? = null,
    val hasAnyRecipes: Boolean = false,
    val showImportDialog: Boolean = false,
    val importUrl: String = "",
    val isImporting: Boolean = false,
    val importError: ImportFailureReason? = null,
    val navigateToImportedPreview: Boolean = false
)
