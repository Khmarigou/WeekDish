package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeViewMode

/** [imported] recipes saved from the received files, [unreadable] files that held no recipe. */
data class FilesImportSummary(val imported: Int, val unreadable: Int)

/** The selected recipes as [format]: one `.weekdish` file each, or a single PDF holding them all. */
data class SelectionShare(val format: ShareFormat, val fileUris: List<String>)

data class RecipesUiState(
    val isLoading: Boolean = false,
    val recipes: List<Recipe> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val searchQuery: String = "",
    val selectedTag: String? = null,
    /** Recipes the search runs through: those of the selected tag, or all of them. */
    val searchableCount: Int = 0,
    val hasAnyRecipes: Boolean = false,
    val viewMode: RecipeViewMode = RecipeViewMode.GRID,
    val showImportDialog: Boolean = false,
    val importUrl: String = "",
    val isImporting: Boolean = false,
    val importError: ImportFailureReason? = null,
    val navigateToImportedPreview: Boolean = false,
    val isImportingFile: Boolean = false,
    val showFileImportError: Boolean = false,
    val showTextImportDialog: Boolean = false,
    val importText: String = "",
    val isAnalyzingText: Boolean = false,
    val textImportNotRecognized: Boolean = false,
    /** Recipes picked with a long press, among those shown; not empty means the list is in selection mode. */
    val selectedRecipeIds: Set<Long> = emptySet(),
    val showDeleteSelectionDialog: Boolean = false,
    /** Recipes just deleted from the selection, reported once to the screen. */
    val deletedRecipeIds: Set<Long>? = null,
    val showDeleteSelectionError: Boolean = false,
    val isPreparingSelectionShare: Boolean = false,
    /** Files made from the selected recipes, ready to hand to the share sheet or the print screen once. */
    val selectionShare: SelectionShare? = null,
    /** What the selection failed to be shared as, reported once. */
    val selectionShareError: ShareFormat? = null,
    val showSelectionPdfSaved: Boolean = false,
    /** Outcome of several files received at once, reported once. */
    val filesImportSummary: FilesImportSummary? = null
) {
    val isSelectionMode: Boolean get() = selectedRecipeIds.isNotEmpty()
}
