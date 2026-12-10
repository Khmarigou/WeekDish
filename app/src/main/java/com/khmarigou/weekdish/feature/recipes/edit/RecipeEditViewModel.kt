package com.khmarigou.weekdish.feature.recipes.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.recipeimport.toRecipe
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.TagChange
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.steps.StepDraft
import com.khmarigou.weekdish.domain.steps.StepEdit
import com.khmarigou.weekdish.domain.steps.StepList
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class RecipeEditViewModel(
    private val recipeId: Long,
    fromImport: Boolean,
    private val recipeRepository: RecipeRepository,
    pendingImportStore: PendingRecipeImportStore,
    private val imageStore: RecipeImageStore,
    private val tagRepository: TagRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        RecipeEditUiState(
            isLoading = recipeId > 0L,
            isEditMode = recipeId > 0L
        )
    )
    val uiState: StateFlow<RecipeEditUiState> = _uiState.asStateFlow()

    /** Images of the recipe and its steps as saved (or imported): only deleted once their replacement is saved. */
    private var savedImages: Set<String> = emptySet()

    /** Step whose photo the camera or the gallery is choosing, or null for the photo of the recipe. */
    private var photoStep: Long? = null
    private var existingSourceUrl: String? = null
    private var cameraUri: String? = null
    private var isSaved = false

    init {
        viewModelScope.launch {
            tagRepository.observeTags().collect { tags ->
                _uiState.update { state -> state.copy(availableTags = tags.map { it.name }) }
            }
        }
        viewModelScope.launch { tagRepository.changes.collect(::followTagChange) }
        if (recipeId > 0L) {
            viewModelScope.launch {
                val recipe = recipeRepository.observeRecipe(recipeId).first()
                if (recipe != null) {
                    savedImages = recipe.imageUris.toSet()
                    existingSourceUrl = recipe.sourceUrl
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            imageUri = recipe.imageUri,
                            title = recipe.title,
                            ingredientsText = recipe.ingredients.joinToString("\n") { item ->
                                IngredientParser.formatLine(
                                    quantity = item.quantity,
                                    unit = item.unit,
                                    name = item.ingredient.name,
                                    note = item.note
                                )
                            },
                            steps = StepList.fromLines(
                                lines = recipe.steps.map { it.instruction },
                                images = recipe.steps.withIndex()
                                    .mapNotNull { (index, step) -> step.imageUri?.let { index to it } }
                                    .toMap()
                            ),
                            description = recipe.description,
                            baseServings = recipe.baseServings,
                            prepTimeText = recipe.prepTimeMinutes.takeIf { it > 0 }?.toString().orEmpty(),
                            cookTimeText = recipe.cookTimeMinutes.takeIf { it > 0 }?.toString().orEmpty(),
                            selectedTags = recipe.tags,
                            firstTags = recipe.tags
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        } else if (fromImport) {
            pendingImportStore.consume()?.let { draft ->
                // Received photos were copied for this preview: they are dropped if the recipe is not saved.
                savedImages = setOfNotNull(draft.imageUri.takeUnless { it?.startsWith("file:") == true })
                existingSourceUrl = draft.sourceUrl
                _uiState.update { state ->
                    state.copy(
                        imageUri = draft.imageUri,
                        selectedTags = draft.tags,
                        firstTags = draft.tags,
                        title = draft.title,
                        ingredientsText = draft.rawIngredientLines.joinToString("\n"),
                        steps = StepList.fromLines(draft.steps, draft.stepImageUris),
                        description = draft.description,
                        baseServings = draft.baseServings,
                        prepTimeText = draft.prepTimeMinutes.takeIf { it > 0 }?.toString().orEmpty(),
                        cookTimeText = draft.cookTimeMinutes.takeIf { it > 0 }?.toString().orEmpty()
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, showTitleError = false) }
    }

    fun onIngredientsTextChange(value: String) {
        _uiState.update { it.copy(ingredientsText = value) }
    }

    fun onStepTextChange(key: Long, text: String, cursor: Int) =
        applyStepEdit { StepList.changeText(it, key, text, cursor) }

    fun onStepBackspaceAtStart(key: Long) = applyStepEdit { StepList.mergeIntoPrevious(it, key) }

    fun onAddStep() = applyStepEdit(StepList::add)

    fun onMoveStep(key: Long, toIndex: Int) {
        _uiState.update { it.copy(steps = StepList.move(it.steps, key, toIndex)) }
    }

    fun onStepFocusHandled() {
        _uiState.update { it.copy(stepFocus = null) }
    }

    private fun applyStepEdit(edit: (List<StepDraft>) -> StepEdit) {
        val before = _uiState.value.steps
        _uiState.update { state ->
            val result = edit(state.steps)
            state.copy(steps = result.steps, stepFocus = result.focus ?: state.stepFocus)
        }
        // Joining two cards with a photo each keeps only the first one.
        val kept = _uiState.value.steps.mapNotNullTo(mutableSetOf()) { it.imageUri }
        before.mapNotNull { it.imageUri }.filterNot { it in kept }.forEach(::discardIfUnsaved)
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onIncrementServings() {
        _uiState.update { it.copy(baseServings = (it.baseServings + 1).coerceAtMost(50)) }
    }

    fun onDecrementServings() {
        _uiState.update { it.copy(baseServings = (it.baseServings - 1).coerceAtLeast(1)) }
    }

    fun onPrepTimeChange(value: String) {
        _uiState.update { it.copy(prepTimeText = value.filter(Char::isDigit).take(4)) }
    }

    fun onCookTimeChange(value: String) {
        _uiState.update { it.copy(cookTimeText = value.filter(Char::isDigit).take(4)) }
    }

    fun onToggleTag(tag: String) {
        val trimmed = tag.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val exists = state.selectedTags.any { it.equals(trimmed, ignoreCase = true) }
            val updated = if (exists) {
                state.selectedTags.filterNot { it.equals(trimmed, ignoreCase = true) }
            } else {
                state.selectedTags + trimmed
            }
            state.copy(selectedTags = updated)
        }
    }

    fun onNewTagClick() = _uiState.update { it.copy(newTagInput = "") }

    fun onNewTagInputChange(value: String) = _uiState.update { it.copy(newTagInput = value) }

    fun onDismissNewTag() = _uiState.update { it.copy(newTagInput = null) }

    /** Checks the new tag and shows it first; a name already in the list checks that tag instead. */
    fun onAddNewTag() = _uiState.update { state ->
        val typed = TagList.clean(state.newTagInput.orEmpty())
        if (typed.isEmpty()) return@update state
        val tag = TagList.find(state.tagChoices, typed) ?: typed
        state.copy(
            selectedTags = TagList.merge(state.selectedTags, listOf(tag)),
            firstTags = TagList.merge(listOf(tag), state.firstTags),
            newTagInput = null
        )
    }

    /** The tags can be edited while this form waits behind: saving must not bring a deleted tag back. */
    private fun followTagChange(change: TagChange) = _uiState.update { state ->
        when (change) {
            is TagChange.Deleted -> state.copy(
                selectedTags = TagList.remove(state.selectedTags, change.name),
                firstTags = TagList.remove(state.firstTags, change.name)
            )
            is TagChange.Renamed -> state.copy(
                selectedTags = TagList.rename(state.selectedTags, change.from, change.to),
                firstTags = TagList.rename(state.firstTags, change.from, change.to)
            )
        }
    }

    /** Opens the camera for the photo of the step [stepKey], or of the recipe when null. */
    fun onTakePhoto(stepKey: Long? = null) {
        photoStep = stepKey
        val target = imageStore.createCameraTarget()
        cameraUri = target
        _uiState.update { it.copy(cameraTargetUri = target) }
    }

    fun onCameraLaunched() {
        _uiState.update { it.copy(cameraTargetUri = null) }
    }

    fun onCameraResult(success: Boolean) {
        val target = cameraUri ?: return
        cameraUri = null
        if (success) importImage(target)
    }

    fun onCameraUnavailable() {
        cameraUri = null
        _uiState.update { it.copy(showImageError = true) }
    }

    /** The gallery opens to pick the photo of the step [stepKey], or of the recipe when null. */
    fun onGalleryOpened(stepKey: Long? = null) {
        photoStep = stepKey
    }

    fun onImagePicked(uri: String?) {
        if (uri != null) importImage(uri)
    }

    fun onRemoveImage() {
        discardIfUnsaved(_uiState.value.imageUri)
        _uiState.update { it.copy(imageUri = null) }
    }

    fun onRemoveStepImage(stepKey: Long) {
        discardIfUnsaved(_uiState.value.steps.firstOrNull { it.key == stepKey }?.imageUri)
        _uiState.update { it.copy(steps = StepList.setImage(it.steps, stepKey, null)) }
    }

    fun onImageErrorShown() {
        _uiState.update { it.copy(showImageError = false) }
    }

    private fun importImage(sourceUri: String) {
        val stepKey = photoStep
        if (stepKey == null) importRecipeImage(sourceUri) else importStepImage(sourceUri, stepKey)
    }

    private fun importRecipeImage(sourceUri: String) {
        _uiState.update { it.copy(isImportingImage = true) }
        viewModelScope.launch {
            val stored = imageStore.importImage(sourceUri)
            if (stored == null) {
                _uiState.update { it.copy(isImportingImage = false, showImageError = true) }
            } else {
                discardIfUnsaved(_uiState.value.imageUri)
                _uiState.update { it.copy(isImportingImage = false, imageUri = stored) }
            }
        }
    }

    private fun importStepImage(sourceUri: String, stepKey: Long) {
        _uiState.update { it.copy(importingStepKeys = it.importingStepKeys + stepKey) }
        viewModelScope.launch {
            val stored = imageStore.importImage(sourceUri)
            val step = _uiState.value.steps.firstOrNull { it.key == stepKey }
            when {
                stored == null -> _uiState.update { it.copy(showImageError = true) }
                // The card was joined to another one meanwhile: its new photo has no place left.
                step == null -> imageStore.deleteIfOwned(stored)
                else -> {
                    discardIfUnsaved(step.imageUri)
                    _uiState.update { it.copy(steps = StepList.setImage(it.steps, stepKey, stored)) }
                }
            }
            _uiState.update { it.copy(importingStepKeys = it.importingStepKeys - stepKey) }
        }
    }

    /** Deletes [imageUri] if it was picked in this form and never saved. */
    private fun discardIfUnsaved(imageUri: String?) {
        if (imageUri != null && imageUri !in savedImages) imageStore.deleteIfOwned(imageUri)
    }

    override fun onCleared() {
        if (isSaved) return
        val state = _uiState.value
        (listOfNotNull(state.imageUri) + state.steps.mapNotNull { it.imageUri }).forEach(::discardIfUnsaved)
    }

    fun onSave() {
        val current = _uiState.value
        if (current.isSaving) return
        if (current.title.isBlank()) {
            _uiState.update { it.copy(showTitleError = true) }
            return
        }

        _uiState.update { it.copy(isSaving = true, showSaveError = false) }
        val recipe = buildRecipe(current)
        viewModelScope.launch {
            try {
                val savedId = recipeRepository.saveRecipe(recipe)
                isSaved = true
                rememberTags(recipe.tags)
                val kept = recipe.imageUris.toSet()
                savedImages.filterNot { it in kept }.forEach(imageStore::deleteIfOwned)
                savedImages = kept
                _uiState.update { it.copy(isSaving = false, savedRecipeId = savedId) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, showSaveError = true) }
            }
        }
    }

    /** The recipe is already saved: a failure here only means its new tags are not kept once unused. */
    private suspend fun rememberTags(tags: List<String>) {
        try {
            tagRepository.addTags(tags)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
    }

    fun onSaveErrorShown() {
        _uiState.update { it.copy(showSaveError = false) }
    }

    private fun buildRecipe(state: RecipeEditUiState): Recipe = ImportedRecipeDraft(
        title = state.title,
        description = state.description,
        baseServings = state.baseServings,
        prepTimeMinutes = state.prepTimeText.toIntOrNull() ?: 0,
        cookTimeMinutes = state.cookTimeText.toIntOrNull() ?: 0,
        rawIngredientLines = state.ingredientsText.lines(),
        imageUri = state.imageUri,
        sourceUrl = existingSourceUrl,
        tags = state.selectedTags
    )
        .toRecipe(id = recipeId)
        // The cards already split the lines, and they hold the photos.
        .copy(steps = StepList.toRecipeSteps(state.steps))
}
