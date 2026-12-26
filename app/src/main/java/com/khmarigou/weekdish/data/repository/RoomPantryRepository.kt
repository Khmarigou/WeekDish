package com.khmarigou.weekdish.data.repository

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.IngredientDao
import com.khmarigou.weekdish.data.local.dao.PantryDao
import com.khmarigou.weekdish.data.local.mapper.toDomain
import com.khmarigou.weekdish.data.local.mapper.toEntity
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.pantry.PantryMerger
import com.khmarigou.weekdish.domain.pantry.inCommercialUnits
import com.khmarigou.weekdish.domain.repository.PantryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomPantryRepository(
    private val database: WeekDishDatabase,
    private val pantryDao: PantryDao,
    private val ingredientDao: IngredientDao
) : PantryRepository {

    override fun observePantry(): Flow<List<PantryItem>> =
        pantryDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addItem(item: PantryItem): Long = database.withTransaction {
        val stored = item.inCommercialUnits()
        // The merger compares names itself (singular and plural match), so it gets the whole pantry.
        val target = PantryMerger.findMergeTarget(pantryDao.getAll().map { it.toDomain() }, stored)
        if (target != null) {
            val merged = PantryMerger.merge(target, stored)
            pantryDao.update(merged.toEntity(ingredientId = target.ingredient.id))
            target.id
        } else {
            val ingredientId = ingredientDao.resolveOrInsert(stored.ingredient)
            pantryDao.insert(stored.copy(id = 0L).toEntity(ingredientId))
        }
    }

    override suspend fun updateItem(item: PantryItem) {
        val stored = item.inCommercialUnits()
        database.withTransaction {
            val ingredientId = ingredientDao.resolveOrInsert(stored.ingredient)
            pantryDao.update(stored.toEntity(ingredientId))
        }
    }

    override suspend fun deleteItem(itemId: Long) {
        pantryDao.deleteById(itemId)
    }

    override suspend fun deleteItems(itemIds: Collection<Long>) {
        if (itemIds.isEmpty()) return
        // Chunked to stay under SQLite's limit on query parameters on older devices.
        database.withTransaction {
            itemIds.distinct().chunked(MAX_QUERY_PARAMETERS).forEach { pantryDao.deleteByIds(it) }
        }
    }

    override suspend fun restoreItems(items: List<PantryItem>) = database.withTransaction {
        for (item in items) {
            pantryDao.insert(item.toEntity(ingredientId = ingredientDao.resolveOrInsert(item.ingredient)))
        }
    }

    private companion object {
        const val MAX_QUERY_PARAMETERS = 900
    }
}
