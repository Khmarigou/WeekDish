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
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .build()
    }
    single { get<WeekDishDatabase>().recipeDao() }
    single { get<WeekDishDatabase>().ingredientDao() }
    single { get<WeekDishDatabase>().pantryDao() }
    single { get<WeekDishDatabase>().mealPlanDao() }
    single { get<WeekDishDatabase>().shoppingDao() }
}
