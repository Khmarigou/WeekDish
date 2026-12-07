package com.khmarigou.weekdish.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.recipetext.FreeTextRecipeParser
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipe
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import kotlinx.coroutines.flow.filterNotNull
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.recipeimport.RecipeLinks
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.TextFileReader
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecipesViewModel(
    private val recipeRepository: RecipeRepository,
    private val webRecipeImporter: WebRecipeImporter,
    private val pendingImportStore: PendingRecipeImportStore,
    private val settingsRepository: AppSettingsRepository,
    private val recipeSharing: RecipeSharing,
    private val incomingRecipeContent: IncomingRecipeContent,
    private val textFileReader: TextFileReader
) : ViewModel() {

    private data class ImportDialogState(
        val showDialog: Boolean = false,
        val url: String = "",
        val isImporting: Boolean = false,
        val error: ImportFailureReason? = null,
        val readyToPreview: Boolean = false,
        val isImportingFile: Boolean = false,
        val fileError: Boolean = false,
        val showTextDialog: Boolean = false,
        val text: String = "",
        val isAnalyzingText: Boolean = false,
        val textNotRecognized: Boolean = false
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
    ) { allRecipes, tags, query, chosenTag, (import, viewMode) ->
        // A tag deleted, renamed or no longer used has no filter chip left: show every recipe again.
        val activeTag = chosenTag?.takeIf { TagList.contains(tags, it) }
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
            navigateToImportedPreview = import.readyToPreview,
            isImportingFile = import.isImportingFile,
            showFileImportError = import.fileError,
            showTextImportDialog = import.showTextDialog,
            importText = import.text,
            isAnalyzingText = import.isAnalyzingText,
            textImportNotRecognized = import.textNotRecognized
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(isLoading = true)
    )

    private var incomingJob: Job? = null

    /**
     * Takes content received from another app only while the screen is in front: a share opens a second
     * WeekDish window, and the one left in the background must not take the content in its place.
     */
    fun onScreenResumed() {
        if (incomingJob?.isActive == true) return
        incomingJob = viewModelScope.launch {
            incomingRecipeContent.pending.filterNotNull().collect {
                when (val content = incomingRecipeContent.consume()) {
                    is IncomingRecipe.File -> onImportRecipeFile(content.uri)
                    is IncomingRecipe.Text -> onIncomingText(content.text, content.subject)
                    null -> Unit
                }
            }
        }
    }

    fun onScreenPaused() {
        incomingJob?.cancel()
        incomingJob = null
    }

    /**
     * Imports a `.weekdish` file sent by another user, or else reads a text file as a recipe, then opens
     * it in the editable preview.
     */
    fun onImportRecipeFile(uri: String) {
        if (importState.value.isImportingFile) return
        importState.update { it.copy(isImportingFile = true, fileError = false) }
        viewModelScope.launch {
            val draft = try {
                recipeSharing.readShareFile(uri)
            } catch (_: InvalidSharedRecipeException) {
                textFileReader.readText(uri)?.let { parseText(it, subject = null) }
            }
            if (draft == null) {
                importState.update { it.copy(isImportingFile = false, fileError = true) }
            } else {
                pendingImportStore.set(draft)
                importState.value = ImportDialogState(readyToPreview = true)
            }
        }
    }

    /**
     * Text shared from another app: a lone link goes through the web import, any other text is read as a
     * recipe. Text that is not recognised opens in the text dialog, so the user sees what was received.
     */
    private fun onIncomingText(text: String, subject: String?) {
        val link = RecipeLinks.linkToImport(text)
        if (link != null) {
            importState.value = ImportDialogState(showDialog = true, url = link)
            onSubmitImport()
            return
        }
        importState.value = ImportDialogState(showTextDialog = true, text = text)
        analyzeTextInDialog(text, subject)
    }

    private suspend fun parseText(text: String, subject: String?): ImportedRecipeDraft? {
        val knownIngredients = recipeRepository.observeRecipes().first()
            .flatMap { recipe -> recipe.ingredients.map { it.ingredient.name } }
            .toSet()
        val defaultServings = settingsRepository.observeSettings().first().defaultServings
        return FreeTextRecipeParser.parse(
            text = text,
            suggestedTitle = subject,
            knownIngredients = knownIngredients,
            defaultServings = defaultServings
        )
    }

    fun onFileImportErrorShown() {
        importState.update { it.copy(fileError = false) }
    }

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

    fun onOpenTextImport() {
        importState.value = ImportDialogState(showTextDialog = true)
    }

    fun onDismissTextImport() {
        if (!importState.value.isAnalyzingText) {
            importState.value = ImportDialogState()
        }
    }

    fun onImportTextChange(text: String) {
        importState.update { it.copy(text = text, textNotRecognized = false) }
    }

    /** Reads a recipe from free text, then opens it in the editable preview like a web import. */
    fun onSubmitTextImport() {
        val current = importState.value
        if (current.isAnalyzingText || current.text.isBlank()) return
        analyzeTextInDialog(current.text, subject = null)
    }

    private fun analyzeTextInDialog(text: String, subject: String?) {
        importState.update { it.copy(isAnalyzingText = true, textNotRecognized = false) }
        viewModelScope.launch {
            val draft = parseText(text, subject)
            if (draft == null) {
                importState.update { it.copy(isAnalyzingText = false, textNotRecognized = true) }
            } else {
                pendingImportStore.set(draft)
                importState.value = ImportDialogState(readyToPreview = true)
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
