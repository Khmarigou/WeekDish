package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.pantry.PantryMerger
import com.khmarigou.weekdish.domain.repository.PantryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** In-memory repository applying the same merge rule as the Room implementation. */
class FakePantryRepository(initial: List<PantryItem> = emptyList()) : PantryRepository {
    val items = MutableStateFlow(initial)
    var failNextWrite = false
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0L) + 1

    override fun observePantry(): Flow<List<PantryItem>> = items

    override suspend fun addItem(item: PantryItem): Long {
        failIfRequested()
        val target = PantryMerger.findMergeTarget(items.value, item)
        if (target != null) {
            val merged = PantryMerger.merge(target, item)
            items.update { list -> list.map { if (it.id == target.id) merged else it } }
            return target.id
        }
        val id = nextId++
        items.update { it + item.copy(id = id) }
        return id
    }

    override suspend fun updateItem(item: PantryItem) {
        failIfRequested()
        items.update { list -> list.map { if (it.id == item.id) item else it } }
    }

    override suspend fun deleteItem(itemId: Long) {
        failIfRequested()
        items.update { list -> list.filterNot { it.id == itemId } }
    }

    override suspend fun deleteItems(itemIds: Collection<Long>) {
        failIfRequested()
        items.update { list -> list.filterNot { it.id in itemIds } }
    }

    override suspend fun restoreItems(items: List<PantryItem>) {
        failIfRequested()
        this.items.update { list -> (list + items).sortedBy { it.id } }
    }

    private fun failIfRequested() {
        if (failNextWrite) {
            failNextWrite = false
            error("Simulated storage failure")
        }
    }
}
