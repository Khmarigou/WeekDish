package com.khmarigou.weekdish.feature.pantry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.normalizeIngredientName
import com.khmarigou.weekdish.domain.planner.startOfWeek
import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import com.khmarigou.weekdish.domain.shopping.AddPantryItemsToShoppingUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

class PantryViewModel(
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository,
    private val addPantryItemsToShopping: AddPantryItemsToShoppingUseCase,
    private val clock: Clock
) : ViewModel() {

    private val editor = MutableStateFlow<PantryEditorState?>(null)
    private val searchQuery = MutableStateFlow("")
    private val message = MutableStateFlow<PantryMessage?>(null)
    private val selection = MutableStateFlow<Set<Long>>(emptySet())
    private var selectionJob: Job? = null

    val uiState: StateFlow<PantryUiState> = combine(
        pantryRepository.observePantry(),
        searchQuery,
        editor,
        message,
        selection
    ) { items, query, editorState, pendingMessage, picked ->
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
            editor = editorState,
            message = pendingMessage,
            // A selected product deleted or hidden by the search simply leaves the selection.
            selectedItemIds = visibleItems.map { it.id }.filterTo(LinkedHashSet()) { it in picked }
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
            original = item,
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

    fun onAddQuantityTextChange(text: String) {
        editor.update { it?.copy(addQuantityText = text, addQuantityError = null, showSaveError = false) }
    }

    /**
     * Adds an amount to the stored quantity and saves right away: "500 g" added to 1,5 kg of flour
     * gives 2 kg. Without a unit, the amount is taken in the product's unit.
     */
    fun onAddQuantity() {
        val current = editor.value ?: return
        val item = current.original ?: return
        if (current.isSaving) return
        val amount = IngredientParser.parseAmount(current.addQuantityText)
        if (amount == null || amount.quantity <= 0.0) {
            editor.update { it?.copy(addQuantityError = AddQuantityError.INVALID) }
            return
        }
        // "2 c. à soupe" added to flour kept in grams: the spoons are weighed first.
        val added = CommercialUnitConverter.toCommercialRounded(item.ingredient.name, amount.quantity, amount.unit ?: item.unit)
        val addedQuantity = added.quantity ?: run {
            editor.update { it?.copy(addQuantityError = AddQuantityError.INCOMPATIBLE_UNIT) }
            return
        }
        val stored = item.quantity
        val updated = if (stored == null) {
            item.copy(quantity = addedQuantity, unit = added.unit)
        } else {
            val inItemUnit = UnitConverter.convert(addedQuantity, from = added.unit, to = item.unit)
            if (inItemUnit == null) {
                editor.update { it?.copy(addQuantityError = AddQuantityError.INCOMPATIBLE_UNIT) }
                return
            }
            item.copy(quantity = stored + inItemUnit)
        }

        editor.update { it?.copy(isSaving = true, showSaveError = false) }
        runEditorAction(
            onDone = {
                message.value = PantryMessage.QuantityAdded(
                    name = updated.ingredient.name,
                    total = IngredientParser.formatLine(updated.quantity, updated.unit, "").trim()
                )
            }
        ) { pantryRepository.updateItem(updated) }
    }

    fun onToggleShoppingForm() {
        editor.update { it?.copy(showShoppingForm = !it.showShoppingForm, showShoppingQuantityError = false) }
    }

    fun onShoppingQuantityTextChange(text: String) {
        editor.update { it?.copy(shoppingQuantityText = text, showShoppingQuantityError = false, showSaveError = false) }
    }

    /**
     * Puts the product back on this week's shopping list, as a manual item to buy again. The quantity
     * is optional; without a unit it is taken in the product's unit.
     */
    fun onAddToShoppingList() {
        val current = editor.value ?: return
        val item = current.original ?: return
        if (current.isSaving) return
        val text = current.shoppingQuantityText.trim()
        val amount = if (text.isEmpty()) null else IngredientParser.parseAmount(text)
        if (text.isNotEmpty() && (amount == null || amount.quantity <= 0.0)) {
            editor.update { it?.copy(showShoppingQuantityError = true) }
            return
        }
        val written = when {
            amount == null -> MeasurementUnit.NONE
            amount.unit != null -> amount.unit
            item.unit == MeasurementUnit.NONE -> MeasurementUnit.PIECE
            else -> item.unit
        }
        val bought = CommercialUnitConverter.toCommercialRounded(item.ingredient.name, amount?.quantity, written)
        val quantity = bought.quantity
        val unit = bought.unit
        editor.update { it?.copy(isSaving = true, showSaveError = false) }
        runEditorAction(
            onDone = {
                message.value = PantryMessage.AddedToShopping(
                    name = item.ingredient.name,
                    quantity = if (quantity == null) "" else IngredientParser.formatLine(quantity, unit, "").trim()
                )
            }
        ) {
            shoppingRepository.addManualItem(
                weekStart = LocalDate.now(clock).startOfWeek(),
                name = item.ingredient.name,
                quantity = quantity,
                unit = unit
            )
        }
    }

    /** A long press, and the drag that follows, set the whole selection. */
    fun onSelectionChange(itemIds: Set<Long>) {
        // On wide screens the editor sits next to the list: it makes room for the selection.
        onDismissEditor()
        selection.value = itemIds
    }

    /** A tap while selecting checks or unchecks the product; unchecking the last one ends the selection. */
    fun onToggleSelection(itemId: Long) {
        val picked = uiState.value.selectedItemIds
        selection.value = if (itemId in picked) picked - itemId else picked + itemId
    }

    /** Selects the products on screen, so the search still applies. */
    fun onSelectAll() {
        selection.value = uiState.value.items.mapTo(LinkedHashSet()) { it.id }
    }

    fun onClearSelection() {
        selection.value = emptySet()
    }

    /** Puts every selected product on this week's shopping list, without quantity. */
    fun onAddSelectionToShoppingList() = runSelectionAction { items ->
        val result = addPantryItemsToShopping(LocalDate.now(clock).startOfWeek(), items)
        PantryMessage.SelectionAddedToShopping(added = result.added, alreadyListed = result.alreadyListed)
    }

    fun onDeleteSelection() = runSelectionAction { items ->
        pantryRepository.deleteItems(items.map { it.id })
        PantryMessage.SelectionDeleted(items)
    }

    fun onUndoDelete(items: List<PantryItem>) {
        viewModelScope.launch {
            try {
                pantryRepository.restoreItems(items)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message.value = PantryMessage.Error
            }
        }
    }

    /** Runs [action] on the selected products, then ends the selection; a failure keeps it for another try. */
    private fun runSelectionAction(action: suspend (List<PantryItem>) -> PantryMessage) {
        if (selectionJob?.isActive == true) return
        val state = uiState.value
        val items = state.items.filter { it.id in state.selectedItemIds }
        if (items.isEmpty()) return
        selectionJob = viewModelScope.launch {
            try {
                message.value = action(items)
                selection.value = emptySet()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message.value = PantryMessage.Error
            }
        }
    }

    fun onMessageShown() {
        message.value = null
    }

    fun onDelete() {
        val current = editor.value ?: return
        val itemId = current.editingItemId ?: return
        if (current.isSaving) return
        editor.update { it?.copy(isSaving = true, showSaveError = false) }
        runEditorAction { pantryRepository.deleteItem(itemId) }
    }

    private fun runEditorAction(onDone: () -> Unit = {}, action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
                editor.value = null
                onDone()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                editor.update { it?.copy(isSaving = false, showSaveError = true) }
            }
        }
    }
}
