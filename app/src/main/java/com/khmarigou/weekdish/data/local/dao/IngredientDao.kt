package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.khmarigou.weekdish.data.local.entity.IngredientEntity

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients WHERE normalizedName = :normalizedName LIMIT 1")
    suspend fun findByNormalizedName(normalizedName: String): IngredientEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(ingredient: IngredientEntity): Long
}
