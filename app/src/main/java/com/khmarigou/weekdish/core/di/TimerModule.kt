package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.timer.AndroidCookingTimerAnnouncer
import com.khmarigou.weekdish.data.timer.CookingTimerAnnouncer
import com.khmarigou.weekdish.data.timer.DataStoreCookingTimerRepository
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val timerModule = module {
    single<CookingTimerAnnouncer> { AndroidCookingTimerAnnouncer(context = androidContext()) }
    single<CookingTimerRepository> {
        DataStoreCookingTimerRepository(dataStore = get(), announcer = get(), clock = get())
    }
}
