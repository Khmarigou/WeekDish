package com.khmarigou.weekdish.data.timer

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerRules
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.Instant

/** Kept in the app's preferences file, so timers survive the app being closed or the phone restarting. */
class DataStoreCookingTimerRepository(
    private val dataStore: DataStore<Preferences>,
    private val announcer: CookingTimerAnnouncer,
    private val clock: Clock
) : CookingTimerRepository {

    /** Alarms and notifications must follow in the same order as the changes they come from. */
    private val mutex = Mutex()

    override fun observeTimers(): Flow<List<CookingTimer>> =
        dataStore.data.map { StoredCookingTimers.decode(it[TIMERS]) }.distinctUntilChanged()

    override suspend fun start(request: CookingTimerRequest) =
        update { timers, now -> CookingTimerRules.start(timers, request, now) }

    override suspend fun pause(id: Int) = update { timers, now -> CookingTimerRules.pause(timers, id, now) }

    override suspend fun resume(id: Int) = update { timers, now -> CookingTimerRules.resume(timers, id, now) }

    override suspend fun extend(id: Int) = update { timers, now -> CookingTimerRules.extend(timers, id, now) }

    override suspend fun stop(id: Int) = update { timers, _ -> CookingTimerRules.stop(timers, id) }

    override suspend fun refresh() = update { timers, _ -> timers }

    override suspend fun restore() = update(restoring = true) { timers, _ -> timers }

    override suspend fun takeExactAlarmPrompt(): Boolean {
        if (announcer.canRingOnTime() || dataStore.data.first()[EXACT_ALARM_PROMPTED] == true) return false
        dataStore.edit { it[EXACT_ALARM_PROMPTED] = true }
        return true
    }

    private suspend fun update(
        restoring: Boolean = false,
        transform: (List<CookingTimer>, Instant) -> List<CookingTimer>
    ) = mutex.withLock {
        val now = clock.instant()
        val before = StoredCookingTimers.decode(dataStore.data.first()[TIMERS])
        val after = CookingTimerRules.advance(transform(before, now), now)
        if (after != before) {
            dataStore.edit { preferences ->
                if (after.isEmpty()) preferences.remove(TIMERS) else preferences[TIMERS] = StoredCookingTimers.encode(after)
            }
        }
        (before.map { it.id } - after.map { it.id }.toSet()).forEach(announcer::forget)
        after.forEach { timer ->
            when {
                timer !in before -> announcer.announce(timer)
                // Announcing it again would restart the sound the user may have silenced.
                restoring && timer.state is CookingTimerState.Ringing -> announcer.schedule(timer)
                restoring -> announcer.announce(timer)
            }
        }
    }

    private companion object {
        val TIMERS = stringPreferencesKey("cooking_timers")
        val EXACT_ALARM_PROMPTED = booleanPreferencesKey("cooking_timers_exact_alarm_prompted")
    }
}
