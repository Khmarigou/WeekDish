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
        ).build()
    }
    single { get<WeekDishDatabase>().appMetaDao() }
}
