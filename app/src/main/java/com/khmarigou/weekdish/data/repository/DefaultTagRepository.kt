package com.khmarigou.weekdish.data.repository

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.RecipeDao
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.domain.model.RecipeTag
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import com.khmarigou.weekdish.domain.repository.TagChange
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The kept tags live in the preferences, the tags of each recipe in the database: edits go through both. */
class DefaultTagRepository(
    private val database: WeekDishDatabase,
    private val recipeDao: RecipeDao,
    private val library: DataStoreTagLibrary,
    private val plannerPreferences: PlannerPreferencesRepository,
    private val defaultTags: DefaultTags
) : TagRepository {

    private val edits = Mutex()
    private val _changes = MutableSharedFlow<TagChange>()
    override val changes: Flow<TagChange> = _changes.asSharedFlow()

    override fun observeTags(): Flow<List<RecipeTag>> =
        combine(library.observe(), recipeDao.observeRecipeTags()) { kept, recipeTags ->
            TagList.withCounts(
                library = kept ?: defaultTags.names(),
                tagsByRecipe = recipeTags.groupBy({ it.recipeId }, { it.tag })
            )
        }

    override fun observeMissingDefaults(): Flow<List<String>> =
        observeTags().map { tags -> TagList.missing(tags.map { it.name }, defaultTags.names()) }

    override suspend fun addTags(names: List<String>) = edits.withLock {
        val kept = keptTags()
        if (TagList.merge(kept, names).size > kept.size) library.set(TagList.merge(allTags(), names))
    }

    override suspend fun deleteTag(name: String) {
        edits.withLock {
            val remaining = TagList.remove(allTags(), name)
            database.withTransaction {
                // SQLite only ignores the case of unaccented letters: the spellings are matched here.
                recipeDao.distinctTags()
                    .filter { it.equals(name, ignoreCase = true) }
                    .forEach { recipeDao.deleteTag(it) }
            }
            library.set(remaining)
            val excluded = plannerPreferences.observeExcludedTags().first()
            if (TagList.contains(excluded, name)) {
                plannerPreferences.setExcludedTags(TagList.remove(excluded, name).toSet())
            }
        }
        _changes.emit(TagChange.Deleted(name))
    }

    override suspend fun renameTag(from: String, to: String) {
        val typed = TagList.clean(to)
        if (typed.isEmpty() || typed == from) return
        val target = edits.withLock {
            val tags = allTags()
            val target = TagList.find(TagList.remove(tags, from), typed) ?: typed
            database.withTransaction {
                recipeDao.distinctTags()
                    .filter { it != target && (it.equals(from, ignoreCase = true) || it.equals(target, ignoreCase = true)) }
                    .forEach { recipeDao.renameTag(it, target) }
            }
            library.set(TagList.rename(tags, from, target))
            val excluded = plannerPreferences.observeExcludedTags().first()
            if (TagList.contains(excluded, from)) {
                plannerPreferences.setExcludedTags(TagList.rename(excluded, from, target).toSet())
            }
            target
        }
        _changes.emit(TagChange.Renamed(from, target))
    }

    override suspend fun restoreDefaults() = edits.withLock {
        library.set(TagList.merge(allTags(), defaultTags.names()))
    }

    private suspend fun keptTags(): List<String> = library.observe().first() ?: defaultTags.names()

    private suspend fun allTags(): List<String> = TagList.merge(keptTags(), recipeDao.distinctTags())
}
