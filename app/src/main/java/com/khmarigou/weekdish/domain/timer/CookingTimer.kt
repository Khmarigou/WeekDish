package com.khmarigou.weekdish.domain.timer

import java.time.Duration
import java.time.Instant

/** What a timer is started for: a step of a recipe and how long it takes. */
data class CookingTimerRequest(
    val recipeId: Long,
    val recipeTitle: String,
    /** Position of the step in the recipe, from 0. */
    val stepIndex: Int,
    val duration: Duration
)

data class CookingTimer(
    val id: Int,
    val request: CookingTimerRequest,
    val state: CookingTimerState
)

sealed interface CookingTimerState {
    data class Running(val endsAt: Instant) : CookingTimerState
    data class Paused(val remaining: Duration) : CookingTimerState
    data class Ringing(val since: Instant) : CookingTimerState

    /** Rang without being stopped, or ended while the phone was off. */
    data class Finished(val since: Instant) : CookingTimerState
}
