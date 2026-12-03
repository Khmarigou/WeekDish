package com.khmarigou.weekdish.feature.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ManualShoppingItem
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class FakeShoppingRepository : ShoppingRepository {
    val checks = MutableStateFlow<Set<Pair<LocalDate, String>>>(emptySet())
    val manualItems = MutableStateFlow<Map<LocalDate, List<ManualShoppingItem>>>(emptyMap())
    private var nextId = 1L

    override fun observeCheckedKeys(weekStart: LocalDate): Flow<Set<String>> =
        checks.map { all -> all.filter { it.first == weekStart }.map { it.second }.toSet() }

    override suspend fun setChecked(weekStart: LocalDate, itemKey: String, checked: Boolean) {
        checks.update { if (checked) it + (weekStart to itemKey) else it - (weekStart to itemKey) }
    }

    /** Removed lines by week and key, with the base quantity they needed when removed. */
    val removed = MutableStateFlow<Map<Pair<LocalDate, String>, Double?>>(emptyMap())

    override fun observeRemovedLines(weekStart: LocalDate): Flow<Map<String, Double?>> =
        removed.map { all -> all.filterKeys { it.first == weekStart }.mapKeys { it.key.second } }

    override suspend fun setRemoved(weekStart: LocalDate, itemKey: String, removed: Boolean, quantity: Double?) {
        this.removed.update { if (removed) it + ((weekStart to itemKey) to quantity) else it - (weekStart to itemKey) }
    }

    override fun observeManualItems(weekStart: LocalDate): Flow<List<ManualShoppingItem>> =
        manualItems.map { it[weekStart].orEmpty() }

    override suspend fun addManualItem(weekStart: LocalDate, name: String, quantity: Double?, unit: MeasurementUnit) {
        val item = ManualShoppingItem(id = nextId++, name = name, quantity = quantity, unit = unit)
        manualItems.update { it + (weekStart to it[weekStart].orEmpty() + item) }
    }

    override suspend fun setManualItemChecked(itemId: Long, checked: Boolean) = updateItems { items ->
        items.map { if (it.id == itemId) it.copy(checked = checked) else it }
    }

    override suspend fun deleteManualItem(itemId: Long) = updateItems { items -> items.filterNot { it.id == itemId } }

    private fun updateItems(transform: (List<ManualShoppingItem>) -> List<ManualShoppingItem>) {
        manualItems.update { all -> all.mapValues { (_, items) -> transform(items) } }
    }
}
