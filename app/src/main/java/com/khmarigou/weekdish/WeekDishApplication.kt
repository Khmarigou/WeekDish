package com.khmarigou.weekdish

import android.app.Application
import com.khmarigou.weekdish.core.di.appModule
import com.khmarigou.weekdish.core.web.deleteWebViewFiles
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class WeekDishApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        deleteWebViewFiles(this)
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidLogger()
                androidContext(this@WeekDishApplication)
                modules(appModule)
            }
        }
    }
}
