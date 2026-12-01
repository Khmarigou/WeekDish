package com.khmarigou.weekdish.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.khmarigou.weekdish.domain.donation.DonationReminderPolicy
import com.khmarigou.weekdish.domain.donation.DonationReminderState
import com.khmarigou.weekdish.domain.repository.DonationReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** Stored in the app's shared preferences file, next to the settings; days are epoch days. */
class DataStoreDonationReminderRepository(
    private val dataStore: DataStore<Preferences>
) : DonationReminderRepository {

    override fun observeState(): Flow<DonationReminderState> = dataStore.data.map { it.toState() }

    override suspend fun recordOpen(today: LocalDate) {
        dataStore.edit { preferences ->
            preferences.write(DonationReminderPolicy.recordOpen(preferences.toState(), today))
        }
    }

    override suspend fun postpone(today: LocalDate) {
        dataStore.edit { preferences -> preferences[LAST_REMINDER] = today.toEpochDay() }
    }

    override suspend fun disable() {
        dataStore.edit { preferences -> preferences[DISABLED] = true }
    }

    private fun Preferences.toState() = DonationReminderState(
        firstOpenDay = this[FIRST_OPEN]?.let(LocalDate::ofEpochDay),
        activeDays = this[ACTIVE_DAYS] ?: 0,
        lastActiveDay = this[LAST_ACTIVE]?.let(LocalDate::ofEpochDay),
        lastReminderDay = this[LAST_REMINDER]?.let(LocalDate::ofEpochDay),
        disabled = this[DISABLED] ?: false
    )

    private fun MutablePreferences.write(state: DonationReminderState) {
        state.firstOpenDay?.let { this[FIRST_OPEN] = it.toEpochDay() }
        this[ACTIVE_DAYS] = state.activeDays
        state.lastActiveDay?.let { this[LAST_ACTIVE] = it.toEpochDay() }
    }

    private companion object {
        val FIRST_OPEN = longPreferencesKey("donation_first_open_day")
        val ACTIVE_DAYS = intPreferencesKey("donation_active_days")
        val LAST_ACTIVE = longPreferencesKey("donation_last_active_day")
        val LAST_REMINDER = longPreferencesKey("donation_last_reminder_day")
        val DISABLED = booleanPreferencesKey("donation_reminder_disabled")
    }
}
