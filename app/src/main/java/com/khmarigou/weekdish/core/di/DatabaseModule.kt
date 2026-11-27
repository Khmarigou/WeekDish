package com.khmarigou.weekdish.core.di

import androidx.room.Room
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            WeekDishDatabase::class.java,
            WeekDishDatabase.DATABASE_NAME
        )
            .addMigrations(
                WeekDishDatabase.MIGRATION_1_2,
                WeekDishDatabase.MIGRATION_2_3
            )
            .build()
    }
    single { get<WeekDishDatabase>().appMetaDao() }
    single { get<WeekDishDatabase>().recipeDao() }
}
