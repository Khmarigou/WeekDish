package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.RecipeTag
import kotlinx.coroutines.flow.Flow

sealed interface TagChange {
    data class Deleted(val name: String) : TagChange
    data class Renamed(val from: String, val to: String) : TagChange
}

/**
 * The tags offered for recipes: the ones the user keeps (the app's defaults until the list is edited) and any
 * other tag carried by a recipe. Names are compared ignoring case.
 */
interface TagRepository {
    fun observeTags(): Flow<List<RecipeTag>>

    /** Default tags, in the app language, that are no longer in the list. */
    fun observeMissingDefaults(): Flow<List<String>>

    /** Deletions and renames as they happen, for a recipe form left open behind the tag screen. */
    val changes: Flow<TagChange>

    /** Keeps [names] in the list even when no recipe uses them; names already kept are ignored. */
    suspend fun addTags(names: List<String>)

    /** Removes the tag from the list, from every recipe and from the planner exclusions. */
    suspend fun deleteTag(name: String)

    /** Renames the tag everywhere it is used; when [to] already exists, both tags become one. */
    suspend fun renameTag(from: String, to: String)

    /** Puts the missing default tags back, leaving the others untouched. */
    suspend fun restoreDefaults()
}
