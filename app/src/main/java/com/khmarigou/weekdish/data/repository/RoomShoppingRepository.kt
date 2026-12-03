package com.khmarigou.weekdish.data.repository

import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.local.dao.ShoppingDao
import com.khmarigou.weekdish.data.local.entity.ShoppingCheckEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingManualItemEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingRemovedEntity
import com.khmarigou.weekdish.domain.model.ManualShoppingItem
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RoomShoppingRepository(
    private val shoppingDao: ShoppingDao
) : ShoppingRepository {

    override fun observeCheckedKeys(weekStart: LocalDate): Flow<Set<String>> =
        shoppingDao.observeCheckedKeys(weekStart.toEpochDay()).map { it.toSet() }

    override suspend fun setChecked(weekStart: LocalDate, itemKey: String, checked: Boolean) {
        val epochDay = weekStart.toEpochDay()
        if (checked) {
            shoppingDao.insertCheck(ShoppingCheckEntity(epochDay, itemKey))
        } else {
            shoppingDao.deleteCheck(epochDay, itemKey)
        }
    }

    override fun observeRemovedLines(weekStart: LocalDate): Flow<Map<String, Double?>> =
        shoppingDao.observeRemoved(weekStart.toEpochDay()).map { rows -> rows.associate { it.itemKey to it.quantity } }

    override suspend fun setRemoved(weekStart: LocalDate, itemKey: String, removed: Boolean, quantity: Double?) {
        val epochDay = weekStart.toEpochDay()
        if (removed) {
            shoppingDao.insertRemoved(ShoppingRemovedEntity(epochDay, itemKey, quantity))
        } else {
            shoppingDao.deleteRemoved(epochDay, itemKey)
        }
    }

    override fun observeManualItems(weekStart: LocalDate): Flow<List<ManualShoppingItem>> =
        shoppingDao.observeManualItems(weekStart.toEpochDay()).map { items ->
            items.map { entity ->
                ManualShoppingItem(
                    id = entity.id,
                    name = entity.name,
                    quantity = entity.quantity,
                    unit = entity.unit,
                    checked = entity.checked
                )
            }
        }

    override suspend fun addManualItem(
        weekStart: LocalDate,
        name: String,
        quantity: Double?,
        unit: MeasurementUnit
    ) {
        val bought = CommercialUnitConverter.toCommercialRounded(name, quantity?.coerceAtLeast(0.0), unit)
        shoppingDao.insertManualItem(
            ShoppingManualItemEntity(
                weekStartEpochDay = weekStart.toEpochDay(),
                name = name.trim(),
                quantity = bought.quantity,
                unit = bought.unit,
                checked = false
            )
        )
    }

    override suspend fun setManualItemChecked(itemId: Long, checked: Boolean) {
        shoppingDao.setManualItemChecked(itemId, checked)
    }

    override suspend fun deleteManualItem(itemId: Long) {
        shoppingDao.deleteManualItem(itemId)
    }
}
