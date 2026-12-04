package com.khmarigou.weekdish.feature.recipes.detail

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Recipe

data class ScaledIngredientUi(
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val note: String?
)

data class RecipeDetailUiState(
    val isLoading: Boolean = true,
    val recipe: Recipe? = null,
    val desiredServings: Int = 4,
    val scaledIngredients: List<ScaledIngredientUi> = emptyList(),
    val showDeleteDialog: Boolean = false,
    val isDeleted: Boolean = false
)

/** How a recipe leaves the app from the share menu. */
enum class ShareFormat {
    /** A `.weekdish` file another WeekDish can import. */
    WEEKDISH_FILE,

    /** A printable PDF, readable by anyone. */
    PDF,

    /** The same PDF, handed to the system print screen instead of another app. */
    PRINT,

    /** The same PDF, written where the user picked on the device. */
    SAVE_PDF,

    /** The PDF's text without the photo, sent as plain text rather than a file. */
    TEXT
}

/** Preparing a recipe file to send; [fileUri] is set once it can be handed to the share sheet. */
data class ShareState(
    val isPreparing: Boolean = false,
    val format: ShareFormat = ShareFormat.WEEKDISH_FILE,
    val fileUri: String? = null,
    val title: String = "",
    val showError: Boolean = false,
    val showPdfSaved: Boolean = false
)
