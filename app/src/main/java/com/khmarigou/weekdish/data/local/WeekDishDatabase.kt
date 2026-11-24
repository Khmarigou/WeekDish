package com.khmarigou.weekdish.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.khmarigou.weekdish.data.local.dao.AppMetaDao
import com.khmarigou.weekdish.data.local.entity.AppMetaEntity

@Database(
    entities = [AppMetaEntity::class],
    version = 1,
    exportSchema = true
)
abstract class WeekDishDatabase : RoomDatabase() {
    abstract fun appMetaDao(): AppMetaDao

    companion object {
        const val DATABASE_NAME = "weekdish.db"
    }
}
