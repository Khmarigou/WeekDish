package com.khmarigou.weekdish.core.di

import com.khmarigou.weekdish.data.preferences.DataStoreDonationReminderRepository
import com.khmarigou.weekdish.domain.repository.DonationReminderRepository
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.khmarigou.weekdish.data.preferences.DataStoreAppSettingsRepository
import com.khmarigou.weekdish.data.preferences.DataStorePlannerPreferencesRepository
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import com.khmarigou.weekdish.data.locale.AppCompatLanguageRepository
import com.khmarigou.weekdish.domain.repository.AppLanguageRepository
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val preferencesModule = module {
    single<DataStore<Preferences>> {
        PreferenceDataStoreFactory.create(
            produceFile = { androidContext().preferencesDataStoreFile("weekdish_preferences") }
        )
    }
    single<PlannerPreferencesRepository> { DataStorePlannerPreferencesRepository(dataStore = get()) }
    single { DataStoreTagLibrary(dataStore = get()) }
    single<AppSettingsRepository> { DataStoreAppSettingsRepository(dataStore = get()) }
    single<AppLanguageRepository> { AppCompatLanguageRepository() }
    single<DonationReminderRepository> { DataStoreDonationReminderRepository(dataStore = get()) }
}
