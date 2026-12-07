package com.khmarigou.weekdish.feature.recipes.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.data.remote.PendingRecipeImportStore
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.TagChange
import com.khmarigou.weekdish.domain.repository.TagRepository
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

    /** Image of the recipe as saved (or imported): only deleted once the replacement is saved. */
    private var savedImageUri: String? = null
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
                    savedImageUri = recipe.imageUri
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
                            stepsText = recipe.steps.joinToString("\n") { it.instruction },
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
                // A received photo was copied for this preview: it is dropped if the recipe is not saved.
                savedImageUri = draft.imageUri.takeUnless { it?.startsWith("file:") == true }
                existingSourceUrl = draft.sourceUrl
                _uiState.update { state ->
                    state.copy(
                        imageUri = draft.imageUri,
                        selectedTags = draft.tags,
                        firstTags = draft.tags,
                        title = draft.title,
                        ingredientsText = draft.rawIngredientLines.joinToString("\n"),
                        stepsText = draft.steps.joinToString("\n"),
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

    fun onStepsTextChange(value: String) {
        _uiState.update { it.copy(stepsText = value) }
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

    fun onTakePhoto() {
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

    fun onImagePicked(uri: String?) {
        if (uri != null) importImage(uri)
    }

    fun onRemoveImage() {
        discardUnsavedImage()
        _uiState.update { it.copy(imageUri = null) }
    }

    fun onImageErrorShown() {
        _uiState.update { it.copy(showImageError = false) }
    }

    private fun importImage(sourceUri: String) {
        _uiState.update { it.copy(isImportingImage = true) }
        viewModelScope.launch {
            val stored = imageStore.importImage(sourceUri)
            if (stored == null) {
                _uiState.update { it.copy(isImportingImage = false, showImageError = true) }
            } else {
                discardUnsavedImage()
                _uiState.update { it.copy(isImportingImage = false, imageUri = stored) }
            }
        }
    }

    /** Deletes the current photo if it was picked in this form and never saved. */
    private fun discardUnsavedImage() {
        val current = _uiState.value.imageUri
        if (current != savedImageUri) imageStore.deleteIfOwned(current)
    }

    override fun onCleared() {
        if (!isSaved) discardUnsavedImage()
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
                if (recipe.imageUri != savedImageUri) imageStore.deleteIfOwned(savedImageUri)
                savedImageUri = recipe.imageUri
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

    private fun buildRecipe(state: RecipeEditUiState): Recipe {
        val domainIngredients = IngredientParser.parseLines(state.ingredientsText).map { parsed ->
            RecipeIngredient(
                ingredient = Ingredient(
                    name = parsed.name,
                    defaultUnit = parsed.unit
                ),
                quantity = parsed.quantity,
                unit = parsed.unit,
                note = parsed.note
            )
        }

        val domainSteps = state.stepsText.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapIndexed { index, instruction ->
                RecipeStep(
                    position = index + 1,
                    instruction = instruction
                )
            }
            .toList()

        return Recipe(
            id = recipeId,
            title = state.title.trim(),
            description = state.description.trim(),
            baseServings = state.baseServings.coerceAtLeast(1),
            prepTimeMinutes = state.prepTimeText.toIntOrNull() ?: 0,
            cookTimeMinutes = state.cookTimeText.toIntOrNull() ?: 0,
            tags = state.selectedTags,
            ingredients = domainIngredients,
            steps = domainSteps,
            imageUri = state.imageUri,
            sourceUrl = existingSourceUrl
        )
    }
}
