package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ManualShoppingItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Per-week shopping state: check marks of computed lines and items added by hand. */
interface ShoppingRepository {
    fun observeCheckedKeys(weekStart: LocalDate): Flow<Set<String>>

    suspend fun setChecked(weekStart: LocalDate, itemKey: String, checked: Boolean)

    /**
     * Computed lines the user removed from that week's list, by key, with the base quantity they needed
     * when removed (see [com.khmarigou.weekdish.domain.shopping.RemovedShoppingLines]).
     */
    fun observeRemovedLines(weekStart: LocalDate): Flow<Map<String, Double?>>

    suspend fun setRemoved(weekStart: LocalDate, itemKey: String, removed: Boolean, quantity: Double? = null)

    fun observeManualItems(weekStart: LocalDate): Flow<List<ManualShoppingItem>>

    suspend fun addManualItem(weekStart: LocalDate, name: String, quantity: Double?, unit: MeasurementUnit)

    suspend fun setManualItemChecked(itemId: Long, checked: Boolean)

    suspend fun deleteManualItem(itemId: Long)
}
