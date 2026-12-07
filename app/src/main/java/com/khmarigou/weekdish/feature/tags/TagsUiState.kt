package com.khmarigou.weekdish.feature.tags

import com.khmarigou.weekdish.domain.model.RecipeTag

data class TagsUiState(
    val isLoading: Boolean = true,
    val tags: List<RecipeTag> = emptyList(),
    val canRestoreDefaults: Boolean = false,
    val input: String = "",
    /** The typed name is already in the list. */
    val inputAlreadyExists: Boolean = false,
    /** Tag used by recipes, waiting for the user's confirmation. */
    val pendingDelete: RecipeTag? = null,
    val rename: RenameTagState? = null,
    val showError: Boolean = false
)

data class RenameTagState(
    val from: String,
    val text: String = from,
    /** Another tag that already has the typed name: confirming merges both. */
    val mergeInto: String? = null
)
