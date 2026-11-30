package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory handoff holding the latest imported recipe draft until consumed by RecipeEditViewModel.
 */
class PendingRecipeImportStore {
    private val pending = MutableStateFlow<ImportedRecipeDraft?>(null)

    fun set(draft: ImportedRecipeDraft) {
        pending.value = draft
    }

    fun consume(): ImportedRecipeDraft? {
        val value = pending.value
        pending.value = null
        return value
    }
}
