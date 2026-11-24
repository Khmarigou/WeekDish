package com.khmarigou.weekdish.core.di

import org.koin.dsl.module

val appModule = module {
    includes(databaseModule)
}
