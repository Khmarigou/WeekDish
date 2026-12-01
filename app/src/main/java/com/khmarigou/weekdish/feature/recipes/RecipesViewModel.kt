package com.khmarigou.weekdish.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecipesViewModel(
    recipeRepository: RecipeRepository,
    private val webRecipeImporter: WebRecipeImporter,
    private val pendingImportStore: PendingRecipeImportStore,
    private val settingsRepository: AppSettingsRepository
) : ViewModel() {

    private data class ImportDialogState(
        val showDialog: Boolean = false,
        val url: String = "",
        val isImporting: Boolean = false,
        val error: ImportFailureReason? = null,
        val readyToPreview: Boolean = false
    )

    private val searchQuery = MutableStateFlow("")
    private val selectedTag = MutableStateFlow<String?>(null)
    private val importState = MutableStateFlow(ImportDialogState())

    val uiState: StateFlow<RecipesUiState> = combine(
        recipeRepository.observeRecipes(),
        recipeRepository.observeAllTags(),
        searchQuery,
        selectedTag,
        combine(importState, settingsRepository.observeSettings().map { it.recipeViewMode }, ::Pair)
    ) { allRecipes, tags, query, activeTag, (import, viewMode) ->
        val normalizedQuery = query.trim().lowercase()
        val filtered = allRecipes.filter { recipe ->
            val matchesTag = activeTag == null || recipe.tags.any {
                it.equals(activeTag, ignoreCase = true)
            }
            val matchesQuery = normalizedQuery.isEmpty() ||
                recipe.title.lowercase().contains(normalizedQuery) ||
                recipe.ingredients.any {
                    it.ingredient.name.lowercase().contains(normalizedQuery)
                }
            matchesTag && matchesQuery
        }

        RecipesUiState(
            recipes = filtered,
            availableTags = tags,
            searchQuery = query,
            selectedTag = activeTag,
            hasAnyRecipes = allRecipes.isNotEmpty(),
            viewMode = viewMode,
            showImportDialog = import.showDialog,
            importUrl = import.url,
            isImporting = import.isImporting,
            importError = import.error,
            navigateToImportedPreview = import.readyToPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(isLoading = true)
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onTagSelected(tag: String?) {
        selectedTag.value = if (selectedTag.value.equals(tag, ignoreCase = true)) null else tag
    }

    fun onOpenImportDialog() {
        importState.value = ImportDialogState(showDialog = true)
    }

    fun onDismissImportDialog() {
        if (!importState.value.isImporting) {
            importState.value = ImportDialogState(showDialog = false)
        }
    }

    fun onImportUrlChange(url: String) {
        importState.update { it.copy(url = url, error = null) }
    }

    fun onSubmitImport() {
        val current = importState.value
        if (current.isImporting) return

        importState.update { it.copy(isImporting = true, error = null) }
        viewModelScope.launch {
            when (val result = webRecipeImporter.importFromUrl(current.url)) {
                is RecipeImportResult.Success -> {
                    pendingImportStore.set(result.draft)
                    importState.value = ImportDialogState(
                        showDialog = false,
                        readyToPreview = true
                    )
                }
                is RecipeImportResult.Failure -> {
                    importState.update {
                        it.copy(isImporting = false, error = result.reason)
                    }
                }
            }
        }
    }

    fun onToggleViewMode() {
        val next = when (uiState.value.viewMode) {
            RecipeViewMode.GRID -> RecipeViewMode.LIST
            RecipeViewMode.LIST -> RecipeViewMode.GRID
        }
        viewModelScope.launch {
            try {
                settingsRepository.setRecipeViewMode(next)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keeping the current layout is an acceptable fallback; nothing to tell the user.
            }
        }
    }

    fun onImportPreviewNavigated() {
        importState.update { it.copy(readyToPreview = false) }
    }
}
