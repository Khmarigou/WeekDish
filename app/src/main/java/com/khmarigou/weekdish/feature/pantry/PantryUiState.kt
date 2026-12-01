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
    val editor: PantryEditorState? = null
)

/** State of the add/edit bottom sheet; [editingItemId] is null when adding a new item. */
data class PantryEditorState(
    val editingItemId: Long? = null,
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
