package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ManualShoppingItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Per-week shopping state: check marks of computed lines and items added by hand. */
interface ShoppingRepository {
    fun observeCheckedKeys(weekStart: LocalDate): Flow<Set<String>>

    suspend fun setChecked(weekStart: LocalDate, itemKey: String, checked: Boolean)

    /** Keys of computed lines the user removed from that week's list. */
    fun observeRemovedKeys(weekStart: LocalDate): Flow<Set<String>>

    suspend fun setRemoved(weekStart: LocalDate, itemKey: String, removed: Boolean)

    fun observeManualItems(weekStart: LocalDate): Flow<List<ManualShoppingItem>>

    suspend fun addManualItem(weekStart: LocalDate, name: String, quantity: Double?, unit: MeasurementUnit)

    suspend fun setManualItemChecked(itemId: Long, checked: Boolean)

    suspend fun deleteManualItem(itemId: Long)
}
