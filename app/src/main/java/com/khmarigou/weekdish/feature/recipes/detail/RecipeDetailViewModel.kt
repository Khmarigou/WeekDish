package com.khmarigou.weekdish.feature.recipes.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.print.RecipePrintContent
import com.khmarigou.weekdish.domain.repository.RecipeImageStore
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import com.khmarigou.weekdish.feature.recipes.ShareFormat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RecipeDetailViewModel(
    private val recipeId: Long,
    initialServings: Int,
    private val recipeRepository: RecipeRepository,
    private val imageStore: RecipeImageStore,
    private val recipeSharing: RecipeSharing,
    private val recipePdfExporter: RecipePdfExporter
) : ViewModel() {

    private val _share = MutableStateFlow(ShareState())
    /** Kept apart from [uiState]: sharing is a one-off action, not part of what the screen shows. */
    val share: StateFlow<ShareState> = _share

    private val desiredServingsOverride = MutableStateFlow(initialServings.takeIf { it > 0 })
    private val showDeleteDialog = MutableStateFlow(false)
    private val isDeleted = MutableStateFlow(false)

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        recipeRepository.observeRecipe(recipeId),
        desiredServingsOverride,
        showDeleteDialog,
        isDeleted
    ) { recipe, servingsOverride, deleteDialog, deleted ->
        if (recipe == null) {
            RecipeDetailUiState(
                isLoading = false,
                recipe = null,
                showDeleteDialog = deleteDialog,
                isDeleted = deleted
            )
        } else {
            val targetServings = (servingsOverride ?: recipe.baseServings).coerceAtLeast(1)
            RecipeDetailUiState(
                isLoading = false,
                recipe = recipe,
                desiredServings = targetServings,
                scaledIngredients = scaleIngredients(recipe, targetServings),
                showDeleteDialog = deleteDialog,
                isDeleted = deleted
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeDetailUiState()
    )

    fun onIncrementServings() {
        val current = uiState.value.desiredServings
        desiredServingsOverride.value = (current + 1).coerceAtMost(50)
    }

    fun onDecrementServings() {
        val current = uiState.value.desiredServings
        if (current > 1) {
            desiredServingsOverride.value = current - 1
        }
    }

    /** What the text export holds, scaled to the servings shown; null until the recipe is loaded. */
    fun textContent(): RecipePrintContent? {
        val state = uiState.value
        return state.recipe?.let { RecipePrintContent.from(it, state.desiredServings) }
    }

    fun onShare(format: ShareFormat = ShareFormat.WEEKDISH_FILE) {
        // Saving needs a destination first (see onSavePdf); text needs no file (see textContent).
        if (format == ShareFormat.SAVE_PDF || format == ShareFormat.TEXT) return
        val state = uiState.value
        val recipe = state.recipe ?: return
        if (_share.value.isPreparing) return
        _share.value = ShareState(isPreparing = true, format = format)
        viewModelScope.launch {
            _share.value = try {
                val fileUri = when (format) {
                    ShareFormat.WEEKDISH_FILE -> recipeSharing.createShareFile(recipe)
                    // Printed with the quantities shown on screen, for the servings picked there.
                    ShareFormat.PDF, ShareFormat.PRINT, ShareFormat.SAVE_PDF, ShareFormat.TEXT ->
                        recipePdfExporter.createPdf(RecipePrintContent.from(recipe, state.desiredServings))
                }
                ShareState(format = format, fileUri = fileUri, title = recipe.title)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ShareState(format = format, showError = true)
            }
        }
    }

    /** Name offered by the save dialog; null until the recipe is loaded. */
    fun pdfFileName(): String? = uiState.value.recipe?.let { recipePdfExporter.fileNameFor(it.title) }

    /** [destinationUri] is the document the user created in the save dialog. */
    fun onSavePdf(destinationUri: String) {
        val state = uiState.value
        val recipe = state.recipe ?: return
        if (_share.value.isPreparing) return
        _share.value = ShareState(isPreparing = true, format = ShareFormat.SAVE_PDF)
        viewModelScope.launch {
            _share.value = try {
                recipePdfExporter.savePdf(RecipePrintContent.from(recipe, state.desiredServings), destinationUri)
                ShareState(format = ShareFormat.SAVE_PDF, showPdfSaved = true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ShareState(format = ShareFormat.SAVE_PDF, showError = true)
            }
        }
    }

    fun onPdfSavedShown() {
        _share.value = ShareState()
    }

    fun onShareLaunched() {
        _share.value = ShareState()
    }

    fun onShareErrorShown() {
        _share.value = ShareState()
    }

    fun onRequestDelete() {
        showDeleteDialog.value = true
    }

    fun onDismissDelete() {
        showDeleteDialog.value = false
    }

    fun onConfirmDelete() {
        showDeleteDialog.value = false
        viewModelScope.launch {
            val imageUris = recipeRepository.observeRecipe(recipeId).first()?.imageUris.orEmpty()
            recipeRepository.deleteRecipe(recipeId)
            imageUris.forEach(imageStore::deleteIfOwned)
            isDeleted.value = true
        }
    }

    private fun scaleIngredients(recipe: Recipe, targetServings: Int): List<ScaledIngredientUi> =
        recipe.ingredients.map { item ->
            val scaled = UnitConverter.scale(
                quantity = item.quantity,
                unit = item.unit,
                baseServings = recipe.baseServings,
                targetServings = targetServings
            )
            ScaledIngredientUi(
                name = item.ingredient.name,
                quantity = scaled.quantity,
                unit = scaled.unit,
                note = item.note
            )
        }
}
