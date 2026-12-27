package com.khmarigou.weekdish.domain.timer

import com.khmarigou.weekdish.domain.timer.CookingTimerState.Finished
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Paused
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Ringing
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Running
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant

class CookingTimerRulesTest {

    private val now = Instant.parse("2026-12-27T12:00:00Z")
    private val request = CookingTimerRequest(1L, "Crêpes", 0, Duration.ofMinutes(10))
    private val started = CookingTimerRules.start(emptyList(), request, now)

    private fun List<CookingTimer>.onlyState() = single().state

    @Test
    fun `several timers run together with their own id`() {
        val both = CookingTimerRules.start(started, request.copy(stepIndex = 2), now)

        assertEquals(listOf(1, 2), both.map { it.id })
        assertEquals(Running(now.plusSeconds(600)), both.first().state)
        assertEquals(listOf(2), CookingTimerRules.stop(both, 1).map { it.id })
    }

    @Test
    fun `pause keeps the time left and resume starts from it`() {
        val paused = CookingTimerRules.pause(started, 1, now.plusSeconds(60))
        assertEquals(Paused(Duration.ofMinutes(9)), paused.onlyState())

        val later = now.plusSeconds(3600)
        assertEquals(paused, CookingTimerRules.advance(paused, later))
        assertEquals(Running(later.plusSeconds(540)), CookingTimerRules.resume(paused, 1, later).onlyState())
    }

    @Test
    fun `one more minute applies to every state`() {
        assertEquals(Running(now.plusSeconds(660)), CookingTimerRules.extend(started, 1, now).onlyState())

        val paused = CookingTimerRules.pause(started, 1, now)
        assertEquals(Paused(Duration.ofMinutes(11)), CookingTimerRules.extend(paused, 1, now).onlyState())

        val end = now.plusSeconds(600)
        val ringing = CookingTimerRules.advance(started, end)
        assertEquals(Running(end.plusSeconds(60)), CookingTimerRules.extend(ringing, 1, end).onlyState())
    }

    @Test
    fun `rings at the end, for a minute at most`() {
        val end = now.plusSeconds(600)
        assertEquals(started, CookingTimerRules.advance(started, end.minusMillis(1)))

        val ringing = CookingTimerRules.advance(started, end)
        assertEquals(Ringing(end), ringing.onlyState())
        assertEquals(end.plusSeconds(60), CookingTimerRules.nextChange(ringing.onlyState()))

        val finished = CookingTimerRules.advance(ringing, end.plusSeconds(60))
        assertEquals(Finished(end), finished.onlyState())
        assertNull(CookingTimerRules.nextChange(finished.onlyState()))
    }

    @Test
    fun `a timer that ended long ago does not ring, then goes away`() {
        val end = now.plusSeconds(600)
        val late = CookingTimerRules.advance(started, end.plusSeconds(301))
        assertEquals(Finished(end), late.onlyState())

        assertEquals(emptyList<CookingTimer>(), CookingTimerRules.advance(started, end.plusSeconds(13 * 3600)))
    }
}
