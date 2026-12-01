package com.khmarigou.weekdish.feature.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.normalizeIngredientName
import com.khmarigou.weekdish.domain.repository.PantryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

class PantryViewModel(
    private val pantryRepository: PantryRepository
) : ViewModel() {

    private val editor = MutableStateFlow<PantryEditorState?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<PantryUiState> = combine(
        pantryRepository.observePantry(),
        searchQuery,
        editor
    ) { items, query, editorState ->
        val normalizedQuery = normalizeIngredientName(query)
        val visibleItems = if (normalizedQuery.isEmpty()) {
            items
        } else {
            items.filter { normalizeIngredientName(it.ingredient.name).contains(normalizedQuery) }
        }
        PantryUiState(
            isLoading = false,
            items = visibleItems,
            hasAnyItems = items.isNotEmpty(),
            searchQuery = query,
            editor = editorState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PantryUiState()
    )

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun onAddClick() {
        editor.value = PantryEditorState()
    }

    fun onItemClick(item: PantryItem) {
        val text = IngredientParser.formatLine(
            quantity = item.quantity,
            unit = item.unit,
            name = item.ingredient.name
        )
        editor.value = PantryEditorState(
            editingItemId = item.id,
            text = text,
            expiryDate = item.expiryDate,
            preview = IngredientParser.parseLine(text)
        )
    }

    fun onEditorTextChange(text: String) {
        editor.update {
            it?.copy(
                text = text,
                preview = IngredientParser.parseLine(text),
                showEmptyError = false,
                showSaveError = false
            )
        }
    }

    fun onExpiryDateChange(date: LocalDate?) {
        editor.update { it?.copy(expiryDate = date) }
    }

    fun onDismissEditor() {
        if (editor.value?.isSaving != true) {
            editor.value = null
        }
    }

    fun onSave() {
        val current = editor.value ?: return
        if (current.isSaving) return
        val parsed = IngredientParser.parseLine(current.text)
        if (parsed == null) {
            editor.update { it?.copy(showEmptyError = true) }
            return
        }

        // The pantry has no note field, so a parenthetical note stays part of the product name.
        val name = parsed.note?.let { "${parsed.name} ($it)" } ?: parsed.name
        val item = PantryItem(
            id = current.editingItemId ?: 0L,
            ingredient = Ingredient(name = name, defaultUnit = parsed.unit),
            quantity = parsed.quantity,
            unit = parsed.unit,
            expiryDate = current.expiryDate
        )

        editor.update { it?.copy(isSaving = true, showSaveError = false) }
        runEditorAction {
            if (current.isEditing) {
                pantryRepository.updateItem(item)
            } else {
                pantryRepository.addItem(item)
            }
        }
    }

    fun onDelete() {
        val current = editor.value ?: return
        val itemId = current.editingItemId ?: return
        if (current.isSaving) return
        editor.update { it?.copy(isSaving = true, showSaveError = false) }
        runEditorAction { pantryRepository.deleteItem(itemId) }
    }

    private fun runEditorAction(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                editor.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                editor.update { it?.copy(isSaving = false, showSaveError = true) }
            }
        }
    }
}
