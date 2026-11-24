package com.khmarigou.weekdish

import android.app.Application
import com.khmarigou.weekdish.core.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin

class WeekDishApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@WeekDishApplication)
            modules(appModule)
        }
    }
}
