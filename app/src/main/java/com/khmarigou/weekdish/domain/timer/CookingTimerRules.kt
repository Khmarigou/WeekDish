package com.khmarigou.weekdish.domain.timer

import com.khmarigou.weekdish.domain.timer.CookingTimerState.Finished
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Paused
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Ringing
import com.khmarigou.weekdish.domain.timer.CookingTimerState.Running
import java.time.Duration
import java.time.Instant

/** How cooking timers change, on user actions and as time goes by. */
object CookingTimerRules {

    val RINGING_TIME: Duration = Duration.ofMinutes(1)
    val EXTENSION: Duration = Duration.ofMinutes(1)

    /** Past this delay (phone switched off...) ringing no longer helps: the timer is only shown as finished. */
    val LATEST_RING: Duration = Duration.ofMinutes(5)

    /** A finished timer nobody dismissed goes away on its own. */
    val FINISHED_KEPT: Duration = Duration.ofHours(12)

    fun start(timers: List<CookingTimer>, request: CookingTimerRequest, now: Instant): List<CookingTimer> {
        val id = (timers.maxOfOrNull { it.id } ?: 0) + 1
        return timers + CookingTimer(id, request, Running(now + request.duration))
    }

    fun pause(timers: List<CookingTimer>, id: Int, now: Instant): List<CookingTimer> = timers.change(id) { state ->
        if (state is Running && state.endsAt > now) Paused(Duration.between(now, state.endsAt)) else state
    }

    fun resume(timers: List<CookingTimer>, id: Int, now: Instant): List<CookingTimer> = timers.change(id) { state ->
        if (state is Paused) Running(now + state.remaining) else state
    }

    /** Also restarts a timer that has ended, for a dish that needs a little longer. */
    fun extend(timers: List<CookingTimer>, id: Int, now: Instant): List<CookingTimer> = timers.change(id) { state ->
        when (state) {
            is Running -> Running(maxOf(state.endsAt, now) + EXTENSION)
            is Paused -> Paused(state.remaining + EXTENSION)
            is Ringing, is Finished -> Running(now + EXTENSION)
        }
    }

    fun stop(timers: List<CookingTimer>, id: Int): List<CookingTimer> = timers.filterNot { it.id == id }

    /** Brings the timers to their state at [now]. */
    fun advance(timers: List<CookingTimer>, now: Instant): List<CookingTimer> = timers
        .map { it.copy(state = advance(it.state, now)) }
        .filterNot { it.state is Finished && it.state.since + FINISHED_KEPT <= now }

    private fun advance(state: CookingTimerState, now: Instant): CookingTimerState = when {
        state is Running && state.endsAt + LATEST_RING < now -> Finished(state.endsAt)
        state is Running && state.endsAt <= now -> Ringing(now)
        state is Ringing && state.since + RINGING_TIME <= now -> Finished(state.since)
        else -> state
    }

    /** When [state] changes on its own, or null if it only changes on an action. */
    fun nextChange(state: CookingTimerState): Instant? = when (state) {
        is Running -> state.endsAt
        is Ringing -> state.since + RINGING_TIME
        is Paused, is Finished -> null
    }

    private fun List<CookingTimer>.change(id: Int, transform: (CookingTimerState) -> CookingTimerState) =
        map { if (it.id == id) it.copy(state = transform(it.state)) else it }
}
