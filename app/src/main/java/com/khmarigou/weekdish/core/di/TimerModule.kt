package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.timer.AndroidCookingTimerAnnouncer
import com.khmarigou.weekdish.data.timer.CookingTimerAnnouncer
import com.khmarigou.weekdish.data.timer.DataStoreCookingTimerRepository
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimersViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val timerModule = module {
    single<CookingTimerAnnouncer> { AndroidCookingTimerAnnouncer(context = androidContext()) }
    viewModelOf(::CookingTimersViewModel)
    single<CookingTimerRepository> {
        DataStoreCookingTimerRepository(dataStore = get(), announcer = get(), clock = get())
    }
}
