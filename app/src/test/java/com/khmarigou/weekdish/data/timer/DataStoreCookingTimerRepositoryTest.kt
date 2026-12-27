package com.khmarigou.weekdish.data.timer

import com.khmarigou.weekdish.data.preferences.InMemoryPreferencesDataStore
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class DataStoreCookingTimerRepositoryTest {

    private class MutableClock(var now: Instant) : Clock() {
        override fun instant(): Instant = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId?): Clock = this
    }

    private class FakeAnnouncer(var onTime: Boolean = true) : CookingTimerAnnouncer {
        val events = mutableListOf<String>()
        private fun nameOf(timer: CookingTimer) = "${timer.id} ${timer.state::class.simpleName}"
        override fun announce(timer: CookingTimer) { events += "announce ${nameOf(timer)}" }
        override fun schedule(timer: CookingTimer) { events += "schedule ${nameOf(timer)}" }
        override fun forget(id: Int) { events += "forget $id" }
        override fun canRingOnTime() = onTime
        fun takeEvents() = events.toList().also { events.clear() }
    }

    private val clock = MutableClock(Instant.parse("2026-12-27T12:00:00Z"))
    private val announcer = FakeAnnouncer()
    private val dataStore = InMemoryPreferencesDataStore()
    private val repository = DataStoreCookingTimerRepository(dataStore, announcer, clock)
    private val request = CookingTimerRequest(7L, "Crêpes", 1, Duration.ofMinutes(10))

    @Test
    fun `timers are stored and read back in every state`() = runTest {
        repeat(4) { repository.start(request.copy(stepIndex = it)) }
        repository.pause(2)
        repository.extend(3)
        val saved = DataStoreCookingTimerRepository(dataStore, announcer, clock).observeTimers().first()
        assertEquals(request.copy(stepIndex = 0), saved.first().request)
        assertEquals(CookingTimerState.Paused(Duration.ofMinutes(10)), saved[1].state)

        clock.now = clock.now.plusSeconds(600)
        repository.refresh()
        assertEquals(CookingTimerState.Ringing(clock.now), repository.observeTimers().first().first().state)
        clock.now = clock.now.plusSeconds(60)
        repository.refresh()
        assertTrue(repository.observeTimers().first().first().state is CookingTimerState.Finished)
    }

    @Test
    fun `only what changed is announced`() = runTest {
        repository.start(request)
        repository.start(request)
        assertEquals(listOf("announce 1 Running", "announce 2 Running"), announcer.takeEvents())

        repository.pause(1)
        assertEquals(listOf("announce 1 Paused"), announcer.takeEvents())

        clock.now = clock.now.plusSeconds(600)
        repository.refresh()
        repository.refresh()
        assertEquals(listOf("announce 2 Ringing"), announcer.takeEvents())

        repository.stop(2)
        assertEquals(listOf("forget 2"), announcer.takeEvents())
    }

    @Test
    fun `restore announces again without restarting a sound`() = runTest {
        repository.start(request)
        repository.start(request.copy(duration = Duration.ofMinutes(20)))
        clock.now = clock.now.plusSeconds(600)
        repository.refresh()
        announcer.takeEvents()

        repository.restore()

        assertEquals(listOf("schedule 1 Ringing", "announce 2 Running"), announcer.takeEvents())
    }

    @Test
    fun `exact alarms are asked for once, and only when missing`() = runTest {
        assertFalse(repository.takeExactAlarmPrompt())
        announcer.onTime = false
        assertTrue(repository.takeExactAlarmPrompt())
        assertFalse(repository.takeExactAlarmPrompt())
    }

    @Test
    fun `unreadable timers are dropped`() {
        assertEquals(emptyList<CookingTimer>(), StoredCookingTimers.decode("not json"))
        assertEquals(emptyList<CookingTimer>(), StoredCookingTimers.decode(null))
    }
}
