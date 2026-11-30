package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.khmarigou.weekdish.data.local.entity.PantryItemEntity
import com.khmarigou.weekdish.data.local.relation.PantryItemWithIngredient
import kotlinx.coroutines.flow.Flow

@Dao
interface PantryDao {
    @Transaction
    @Query(
        """
        SELECT pantry_items.* FROM pantry_items
        INNER JOIN ingredients ON ingredients.id = pantry_items.ingredientId
        ORDER BY ingredients.name COLLATE NOCASE ASC, pantry_items.id ASC
        """
    )
    fun observeAll(): Flow<List<PantryItemWithIngredient>>

    @Transaction
    @Query(
        """
        SELECT pantry_items.* FROM pantry_items
        INNER JOIN ingredients ON ingredients.id = pantry_items.ingredientId
        WHERE ingredients.normalizedName = :normalizedName
        ORDER BY pantry_items.id ASC
        """
    )
    suspend fun findByNormalizedName(normalizedName: String): List<PantryItemWithIngredient>

    @Insert
    suspend fun insert(item: PantryItemEntity): Long

    @Update
    suspend fun update(item: PantryItemEntity)

    @Query("DELETE FROM pantry_items WHERE id = :itemId")
    suspend fun deleteById(itemId: Long)
}
