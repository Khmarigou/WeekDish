package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.core.units.ParsedIngredient
import com.khmarigou.weekdish.domain.model.PantryItem
import java.time.LocalDate

data class PantryUiState(
    val isLoading: Boolean = true,
    /** Items matching [searchQuery]; the whole pantry when the query is blank. */
    val items: List<PantryItem> = emptyList(),
    val hasAnyItems: Boolean = false,
    val searchQuery: String = "",
    val editor: PantryEditorState? = null,
    val message: PantryMessage? = null,
    /** Products picked with a long press, among those shown; not empty means the list is in selection mode. */
    val selectedItemIds: Set<Long> = emptySet()
) {
    val isSelectionMode: Boolean get() = selectedItemIds.isNotEmpty()
}

/** Result of an action, shown once the editor or the selection has closed. */
sealed interface PantryMessage {
    data class QuantityAdded(val name: String, val total: String) : PantryMessage
    /** [quantity] is the formatted amount to buy, empty when none was given. */
    data class AddedToShopping(val name: String, val quantity: String = "") : PantryMessage
    data class SelectionAddedToShopping(val added: Int, val alreadyListed: Int) : PantryMessage
    /** Carries the deleted [items], to put them back if the user cancels. */
    data class SelectionDeleted(val items: List<PantryItem>) : PantryMessage
    data object Error : PantryMessage
}

enum class AddQuantityError {
    /** Not an amount such as "500 g" or "2". */
    INVALID,
    /** An amount in a unit that cannot be converted to the product's one (sachets vs grams). */
    INCOMPATIBLE_UNIT
}

/** State of the add/edit bottom sheet; [editingItemId] is null when adding a new item. */
data class PantryEditorState(
    val editingItemId: Long? = null,
    /** The item as stored, used to add a quantity to it or put it on the shopping list. */
    val original: PantryItem? = null,
    val addQuantityText: String = "",
    val addQuantityError: AddQuantityError? = null,
    /** The "add to the shopping list" form is open, with its optional quantity. */
    val showShoppingForm: Boolean = false,
    val shoppingQuantityText: String = "",
    val showShoppingQuantityError: Boolean = false,
    val text: String = "",
    val expiryDate: LocalDate? = null,
    val preview: ParsedIngredient? = null,
    val showEmptyError: Boolean = false,
    val showSaveError: Boolean = false,
    val isSaving: Boolean = false
) {
    val isEditing: Boolean
        get() = editingItemId != null
}
