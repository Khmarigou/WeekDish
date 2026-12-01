package com.khmarigou.weekdish.feature.recipes.websearch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeWebSearchUiState(
    val query: String,
    /** Google results page to load first; null until the site list is read. */
    val searchUrl: String? = null,
    val currentUrl: String? = null,
    val isImporting: Boolean = false,
    val importError: ImportFailureReason? = null,
    val navigateToPreview: Boolean = false
) {
    /** Importing only makes sense on a site page, not on the search results. */
    val canImport: Boolean
        get() = currentUrl != null && !RecipeWebSearch.isSearchEnginePage(currentUrl)
}

class RecipeWebSearchViewModel(
    query: String,
    settingsRepository: AppSettingsRepository,
    private val webRecipeImporter: WebRecipeImporter,
    private val pendingImportStore: PendingRecipeImportStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeWebSearchUiState(query = query))
    val uiState: StateFlow<RecipeWebSearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val sites = settingsRepository.observeSettings().first().recipeSearchSites()
            _uiState.update { it.copy(searchUrl = RecipeWebSearch.buildSearchUrl(query, sites)) }
        }
    }

    fun onPageChanged(url: String) {
        _uiState.update { it.copy(currentUrl = url, importError = null) }
    }

    fun onImportCurrentPage() {
        val state = _uiState.value
        val url = state.currentUrl ?: return
        if (state.isImporting || !state.canImport) return
        _uiState.update { it.copy(isImporting = true, importError = null) }
        viewModelScope.launch {
            when (val result = webRecipeImporter.importFromUrl(url)) {
                is RecipeImportResult.Success -> {
                    pendingImportStore.set(result.draft)
                    _uiState.update { it.copy(isImporting = false, navigateToPreview = true) }
                }
                is RecipeImportResult.Failure -> {
                    _uiState.update { it.copy(isImporting = false, importError = result.reason) }
                }
            }
        }
    }

    fun onPreviewNavigated() {
        _uiState.update { it.copy(navigateToPreview = false) }
    }

    fun onImportErrorShown() {
        _uiState.update { it.copy(importError = null) }
    }
}
