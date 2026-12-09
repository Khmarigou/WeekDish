package com.khmarigou.weekdish.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.data.share.IncomingRecipe
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.domain.repository.InvalidSharedRecipeException
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import kotlinx.coroutines.flow.filterNotNull
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.domain.recipeimport.RecipeLinks
import com.khmarigou.weekdish.domain.recipeimport.RecipeTextReader
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.repository.TextFileReader
import com.khmarigou.weekdish.domain.recipeimport.toRecipe
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    private val textFileReader: TextFileReader,
    private val imageStore: RecipeImageStore,
    private val tagRepository: TagRepository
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
        val textNotRecognized: Boolean = false,
        val filesSummary: FilesImportSummary? = null
    )

    private data class SelectionState(
        val ids: Set<Long> = emptySet(),
        val confirmDelete: Boolean = false,
        val deleted: Set<Long>? = null,
        val deleteError: Boolean = false,
        val isPreparingShare: Boolean = false,
        val shareUris: List<String>? = null,
        val shareError: Boolean = false
    )

    private val textReader = RecipeTextReader(recipeRepository, settingsRepository)
    private val searchQuery = MutableStateFlow("")
    private val selectedTag = MutableStateFlow<String?>(null)
    private val importState = MutableStateFlow(ImportDialogState())
    private val selection = MutableStateFlow(SelectionState())

    val uiState: StateFlow<RecipesUiState> = combine(
        recipeRepository.observeRecipes(),
        recipeRepository.observeAllTags(),
        searchQuery,
        selectedTag,
        combine(importState, settingsRepository.observeSettings().map { it.recipeViewMode }, selection, ::Triple)
    ) { allRecipes, tags, query, chosenTag, (import, viewMode, picked) ->
        // A tag deleted, renamed or no longer used has no filter chip left: show every recipe again.
        val activeTag = chosenTag?.takeIf { TagList.contains(tags, it) }
        val normalizedQuery = query.trim().lowercase()
        val withTag = allRecipes.filter { recipe ->
            activeTag == null || recipe.tags.any { it.equals(activeTag, ignoreCase = true) }
        }
        val filtered = withTag.filter { recipe ->
            normalizedQuery.isEmpty() ||
                recipe.title.lowercase().contains(normalizedQuery) ||
                recipe.ingredients.any {
                    it.ingredient.name.lowercase().contains(normalizedQuery)
                }
        }

        // A selected recipe deleted elsewhere (or hidden) simply leaves the selection.
        val visibleIds = filtered.mapTo(HashSet()) { it.id }
        val selectedIds = picked.ids.filterTo(LinkedHashSet()) { it in visibleIds }

        RecipesUiState(
            recipes = filtered,
            availableTags = tags,
            searchQuery = query,
            selectedTag = activeTag,
            searchableCount = withTag.size,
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
            textImportNotRecognized = import.textNotRecognized,
            filesImportSummary = import.filesSummary,
            selectedRecipeIds = selectedIds,
            showDeleteSelectionDialog = picked.confirmDelete && selectedIds.isNotEmpty(),
            deletedRecipeIds = picked.deleted,
            showDeleteSelectionError = picked.deleteError,
            isPreparingSelectionShare = picked.isPreparingShare,
            selectionShareUris = picked.shareUris,
            showSelectionShareError = picked.shareError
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
                    is IncomingRecipe.Files -> onImportRecipeFiles(content.uris)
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
            val draft = readRecipeFile(uri)
            if (draft == null) {
                importState.update { it.copy(isImportingFile = false, fileError = true) }
            } else {
                pendingImportStore.set(draft)
                importState.value = ImportDialogState(readyToPreview = true)
            }
        }
    }

    /** A `.weekdish` file, or else a text file read as a recipe; null if neither. */
    private suspend fun readRecipeFile(uri: String): ImportedRecipeDraft? = try {
        recipeSharing.readShareFile(uri)
    } catch (_: InvalidSharedRecipeException) {
        textFileReader.readText(uri)?.let { textReader.read(it, suggestedTitle = null) }
    }

    /**
     * Several files received at once are saved straight away, without a preview for each one, then the
     * screen tells how many recipes were imported and how many files could not be read.
     */
    fun onImportRecipeFiles(uris: List<String>) {
        if (importState.value.isImportingFile) return
        importState.update { it.copy(isImportingFile = true, fileError = false, filesSummary = null) }
        viewModelScope.launch {
            var imported = 0
            val tags = LinkedHashSet<String>()
            uris.forEach { uri ->
                val recipe = try {
                    readRecipeFile(uri)?.toRecipe()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (recipe != null && save(recipe)) {
                    imported++
                    tags += recipe.tags
                }
            }
            rememberTags(tags.toList())
            importState.update {
                it.copy(isImportingFile = false, filesSummary = FilesImportSummary(imported, uris.size - imported))
            }
        }
    }

    private suspend fun save(recipe: Recipe): Boolean = try {
        recipeRepository.saveRecipe(recipe)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // The photo copied from the received file belongs to no recipe.
        imageStore.deleteIfOwned(recipe.imageUri)
        false
    }

    /** The recipes are saved: a failure here only means their new tags are not offered in the form. */
    private suspend fun rememberTags(tags: List<String>) {
        if (tags.isEmpty()) return
        try {
            tagRepository.addTags(tags)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
    }

    fun onFilesImportSummaryShown() {
        importState.update { it.copy(filesSummary = null) }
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
            val draft = textReader.read(text, suggestedTitle = subject)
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

    /** A long press starts the selection, or adds to it, like in a photo gallery. */
    fun onRecipeLongClick(recipeId: Long) {
        // Ids left from an ended selection (recipe hidden or deleted since) must not come back.
        val shownIds = uiState.value.recipes.mapTo(HashSet()) { it.id }
        val startsSelection = selection.value.ids.none { it in shownIds }
        selection.update { it.copy(ids = if (startsSelection) setOf(recipeId) else it.ids + recipeId) }
    }

    /** A tap while selecting checks or unchecks the recipe; unchecking the last one ends the selection. */
    fun onToggleRecipeSelection(recipeId: Long) {
        selection.update { it.copy(ids = if (recipeId in it.ids) it.ids - recipeId else it.ids + recipeId) }
    }

    /** Selects the recipes on screen, so the tag filter and the search still apply. */
    fun onSelectAllRecipes() {
        val shown = uiState.value.recipes.mapTo(LinkedHashSet()) { it.id }
        selection.update { it.copy(ids = shown) }
    }

    fun onClearSelection() {
        selection.update { it.copy(ids = emptySet(), confirmDelete = false) }
    }

    fun onRequestDeleteSelection() {
        selection.update { it.copy(confirmDelete = it.ids.isNotEmpty()) }
    }

    fun onDismissDeleteSelection() {
        selection.update { it.copy(confirmDelete = false) }
    }

    fun onConfirmDeleteSelection() {
        val picked = selection.value.ids
        val recipes = uiState.value.recipes.filter { it.id in picked }
        if (recipes.isEmpty()) return
        val ids = recipes.mapTo(LinkedHashSet()) { it.id }
        val imageUris = recipes.map { it.imageUri }
        selection.update { it.copy(confirmDelete = false) }
        viewModelScope.launch {
            try {
                recipeRepository.deleteRecipes(ids)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                selection.update { it.copy(deleteError = true) }
                return@launch
            }
            // Photos only go once their recipes are gone, as for a single deletion.
            imageUris.forEach(imageStore::deleteIfOwned)
            selection.value = SelectionState(deleted = ids)
        }
    }

    /** Writes one `.weekdish` file per selected recipe, in the order they are shown. */
    fun onShareSelection() {
        val current = selection.value
        if (current.isPreparingShare) return
        val recipes = uiState.value.recipes.filter { it.id in current.ids }
        if (recipes.isEmpty()) return
        selection.update { it.copy(isPreparingShare = true, shareError = false) }
        viewModelScope.launch {
            val uris = try {
                recipeSharing.createShareFiles(recipes)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            selection.update {
                it.copy(isPreparingShare = false, shareUris = uris, shareError = uris == null)
            }
        }
    }

    /** The files are handed to the share sheet: the selection is done, as in a photo gallery. */
    fun onSelectionShareLaunched() {
        selection.value = SelectionState()
    }

    fun onSelectionShareErrorShown() {
        selection.update { it.copy(shareError = false) }
    }

    fun onDeletedRecipesShown() {
        selection.update { it.copy(deleted = null) }
    }

    fun onDeleteSelectionErrorShown() {
        selection.update { it.copy(deleteError = false) }
    }
}
