package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.PantryItem
import kotlinx.coroutines.flow.Flow

interface PantryRepository {
    fun observePantry(): Flow<List<PantryItem>>

    /** Adds [item], merging it into a compatible existing line when possible. Returns the affected id. */
    suspend fun addItem(item: PantryItem): Long

    suspend fun updateItem(item: PantryItem)

    suspend fun deleteItem(itemId: Long)

    suspend fun deleteItems(itemIds: Collection<Long>)

    /** Puts deleted [items] back exactly as they were, without merging them into other lines. */
    suspend fun restoreItems(items: List<PantryItem>)
}
