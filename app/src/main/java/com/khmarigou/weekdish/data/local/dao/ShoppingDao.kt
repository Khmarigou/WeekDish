package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.khmarigou.weekdish.data.local.entity.ShoppingCheckEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingManualItemEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingRemovedEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShoppingDao {
    @Query("SELECT itemKey FROM shopping_checks WHERE weekStartEpochDay = :weekStartEpochDay")
    fun observeCheckedKeys(weekStartEpochDay: Long): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCheck(check: ShoppingCheckEntity)

    @Query("DELETE FROM shopping_checks WHERE weekStartEpochDay = :weekStartEpochDay AND itemKey = :itemKey")
    suspend fun deleteCheck(weekStartEpochDay: Long, itemKey: String)

    @Query("SELECT * FROM shopping_removed WHERE weekStartEpochDay = :weekStartEpochDay")
    fun observeRemoved(weekStartEpochDay: Long): Flow<List<ShoppingRemovedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRemoved(removed: ShoppingRemovedEntity)

    @Query("DELETE FROM shopping_removed WHERE weekStartEpochDay = :weekStartEpochDay AND itemKey = :itemKey")
    suspend fun deleteRemoved(weekStartEpochDay: Long, itemKey: String)

    @Query("SELECT * FROM shopping_manual_items WHERE weekStartEpochDay = :weekStartEpochDay ORDER BY id ASC")
    fun observeManualItems(weekStartEpochDay: Long): Flow<List<ShoppingManualItemEntity>>

    @Insert
    suspend fun insertManualItem(item: ShoppingManualItemEntity): Long

    @Query("UPDATE shopping_manual_items SET checked = :checked WHERE id = :itemId")
    suspend fun setManualItemChecked(itemId: Long, checked: Boolean)

    @Query("DELETE FROM shopping_manual_items WHERE id = :itemId")
    suspend fun deleteManualItem(itemId: Long)
}
