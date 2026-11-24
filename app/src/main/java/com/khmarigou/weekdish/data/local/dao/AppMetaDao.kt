package com.khmarigou.weekdish.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.khmarigou.weekdish.data.local.entity.AppMetaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppMetaDao {
    @Query("SELECT value FROM app_meta WHERE `key` = :key LIMIT 1")
    fun observeValue(key: String): Flow<String?>

    @Upsert
    suspend fun upsert(entry: AppMetaEntity)
}
