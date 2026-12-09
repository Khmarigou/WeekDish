package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.Recipe

/** Raised when a received file is not a WeekDish recipe or is damaged. */
class InvalidSharedRecipeException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Turns a recipe into a file to send to someone else, and a received file back into a recipe draft. */
interface RecipeSharing {

    /** Writes [recipe] and its photo into a `.weekdish` file; returns a uri other apps can read. */
    suspend fun createShareFile(recipe: Recipe): String

    /** Writes one `.weekdish` file per recipe, to send together; returns their uris in the same order. */
    suspend fun createShareFiles(recipes: List<Recipe>): List<String>

    /** Reads a `.weekdish` file; its photo is copied into the app storage. */
    @Throws(InvalidSharedRecipeException::class)
    suspend fun readShareFile(uri: String): ImportedRecipeDraft

    companion object {
        /** Type announced to the apps the file is sent to; they often fall back to a generic binary type. */
        const val MIME_TYPE = "application/vnd.weekdish.recipe"
    }
}
