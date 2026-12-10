package com.khmarigou.weekdish.feature.recipes.edit

import com.khmarigou.weekdish.domain.steps.StepDraft
import com.khmarigou.weekdish.domain.steps.StepFocus
import com.khmarigou.weekdish.domain.steps.StepList
import com.khmarigou.weekdish.domain.tags.TagList

data class RecipeEditUiState(
    val isLoading: Boolean = false,
    val imageUri: String? = null,
    val isImportingImage: Boolean = false,
    val showImageError: Boolean = false,
    /** Set when the camera must be opened to write into this uri; cleared once launched. */
    val cameraTargetUri: String? = null,
    val isEditMode: Boolean = false,
    val title: String = "",
    val showTitleError: Boolean = false,
    val ingredientsText: String = "",
    val steps: List<StepDraft> = StepList.fromLines(emptyList()),
    /** Card to focus after a split, a merge or an added step; cleared once focused. */
    val stepFocus: StepFocus? = null,
    /** Cards whose photo is being copied into the app. */
    val importingStepKeys: Set<Long> = emptySet(),
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeText: String = "",
    val cookTimeText: String = "",
    val selectedTags: List<String> = emptyList(),
    /** Every tag of the list, whether the recipe has it or not. */
    val availableTags: List<String> = emptyList(),
    /** Tags shown before the others: those the recipe had when the form opened, then those just added. */
    val firstTags: List<String> = emptyList(),
    /** Text of the "new tag" dialog, or null while it is closed. */
    val newTagInput: String? = null,
    val isSaving: Boolean = false,
    val showSaveError: Boolean = false,
    val savedRecipeId: Long? = null
) {
    /** Checking a tag does not move it, so that chips stay in place under the finger. */
    val tagChoices: List<String> get() = TagList.merge(firstTags, availableTags + selectedTags)
}
