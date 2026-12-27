package com.khmarigou.weekdish.data.timer

import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant

@Serializable
private data class StoredCookingTimer(
    val id: Int,
    val recipeId: Long,
    val recipeTitle: String,
    val stepIndex: Int,
    val durationSeconds: Long,
    val state: StoredState,
    /** Instant of the state in epoch milliseconds, or the time left for a paused timer. */
    val stateMillis: Long
)

@Serializable
private enum class StoredState { RUNNING, PAUSED, RINGING, FINISHED }

/** JSON form of the timers. */
internal object StoredCookingTimers {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(timers: List<CookingTimer>): String = json.encodeToString(timers.map(::toStored))

    /** Timers are short-lived: unreadable ones are dropped rather than reported. */
    fun decode(text: String?): List<CookingTimer> {
        if (text == null) return emptyList()
        return try {
            json.decodeFromString<List<StoredCookingTimer>>(text).map(::toDomain)
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    private fun toStored(timer: CookingTimer): StoredCookingTimer {
        val (state, millis) = when (val state = timer.state) {
            is CookingTimerState.Running -> StoredState.RUNNING to state.endsAt.toEpochMilli()
            is CookingTimerState.Paused -> StoredState.PAUSED to state.remaining.toMillis()
            is CookingTimerState.Ringing -> StoredState.RINGING to state.since.toEpochMilli()
            is CookingTimerState.Finished -> StoredState.FINISHED to state.since.toEpochMilli()
        }
        return StoredCookingTimer(
            id = timer.id,
            recipeId = timer.request.recipeId,
            recipeTitle = timer.request.recipeTitle,
            stepIndex = timer.request.stepIndex,
            durationSeconds = timer.request.duration.seconds,
            state = state,
            stateMillis = millis
        )
    }

    private fun toDomain(stored: StoredCookingTimer) = CookingTimer(
        id = stored.id,
        request = CookingTimerRequest(
            recipeId = stored.recipeId,
            recipeTitle = stored.recipeTitle,
            stepIndex = stored.stepIndex,
            duration = Duration.ofSeconds(stored.durationSeconds)
        ),
        state = when (stored.state) {
            StoredState.RUNNING -> CookingTimerState.Running(Instant.ofEpochMilli(stored.stateMillis))
            StoredState.PAUSED -> CookingTimerState.Paused(Duration.ofMillis(stored.stateMillis))
            StoredState.RINGING -> CookingTimerState.Ringing(Instant.ofEpochMilli(stored.stateMillis))
            StoredState.FINISHED -> CookingTimerState.Finished(Instant.ofEpochMilli(stored.stateMillis))
        }
    )
}
