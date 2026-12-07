package com.khmarigou.weekdish.feature.tags

import com.khmarigou.weekdish.domain.model.RecipeTag
import com.khmarigou.weekdish.domain.repository.TagChange
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeTagRepository(
    initial: List<RecipeTag> = emptyList(),
    private val defaults: List<String> = emptyList()
) : TagRepository {
    val tags = MutableStateFlow(initial)
    var failure: Exception? = null

    override val changes = MutableSharedFlow<TagChange>()

    override fun observeTags(): Flow<List<RecipeTag>> = tags

    override fun observeMissingDefaults(): Flow<List<String>> =
        tags.map { current -> TagList.missing(current.map { it.name }, defaults) }

    override suspend fun addTags(names: List<String>) {
        failure?.let { throw it }
        tags.value += TagList.missing(tags.value.map { it.name }, names).map { RecipeTag(it) }
    }

    override suspend fun deleteTag(name: String) {
        failure?.let { throw it }
        tags.value = tags.value.filterNot { it.name.equals(name, ignoreCase = true) }
        changes.emit(TagChange.Deleted(name))
    }

    override suspend fun renameTag(from: String, to: String) {
        failure?.let { throw it }
        val target = TagList.find(tags.value.map { it.name } - from, to) ?: to
        tags.value = tags.value.map { if (it.name == from) it.copy(name = target) else it }.distinctBy { it.name }
        changes.emit(TagChange.Renamed(from, target))
    }

    override suspend fun restoreDefaults() = addTags(defaults)
}
