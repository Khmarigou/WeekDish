package com.khmarigou.weekdish.feature.recipes.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerRules
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.Instant

enum class CookingTimerStatus { RUNNING, PAUSED, RINGING, FINISHED }

data class CookingTimerUi(
    val id: Int,
    val recipeId: Long,
    val recipeTitle: String,
    val stepIndex: Int,
    val durationSeconds: Long,
    val remainingSeconds: Long,
    val status: CookingTimerStatus
)

/** Timers of every recipe being cooked, with the time left updated while they are on screen. */
@OptIn(ExperimentalCoroutinesApi::class)
class CookingTimersViewModel(
    private val repository: CookingTimerRepository,
    private val clock: Clock
) : ViewModel() {

    val timers: StateFlow<List<CookingTimerUi>> = repository.observeTimers()
        .transformLatest { timers -> countdown(timers).collect { emit(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _showExactAlarmPrompt = MutableStateFlow(false)
    val showExactAlarmPrompt: StateFlow<Boolean> = _showExactAlarmPrompt.asStateFlow()

    fun onStart(recipeId: Long, recipeTitle: String, stepIndex: Int, seconds: Long) = launchAction {
        start(CookingTimerRequest(recipeId, recipeTitle, stepIndex, Duration.ofSeconds(seconds)))
    }

    fun onPause(id: Int) = launchAction { pause(id) }
    fun onResume(id: Int) = launchAction { resume(id) }
    fun onExtend(id: Int) = launchAction { extend(id) }
    fun onStop(id: Int) = launchAction { stop(id) }

    /** Notifications sent before they were allowed were lost: send them again. */
    fun onNotificationsAllowed() = launchAction { restore() }

    /** Once notifications are settled, so the two requests do not pile up. */
    fun onReadyForExactAlarmPrompt() = launchAction {
        if (takeExactAlarmPrompt()) _showExactAlarmPrompt.value = true
    }

    fun onExactAlarmPromptClosed() {
        _showExactAlarmPrompt.value = false
    }

    private fun launchAction(action: suspend CookingTimerRepository.() -> Unit) {
        viewModelScope.launch { repository.action() }
    }

    private fun countdown(timers: List<CookingTimer>): Flow<List<CookingTimerUi>> = flow {
        while (true) {
            val now = clock.instant()
            emit(timers.map { it.toUi(now) })
            val nextChange = timers.mapNotNull { CookingTimerRules.nextChange(it.state) }.minOrNull() ?: break
            // The alarm does this too, but may come late when exact alarms are not allowed.
            if (nextChange <= now) repository.refresh()
            delay(TICK_MILLIS)
        }
    }

    private fun CookingTimer.toUi(now: Instant): CookingTimerUi {
        val (status, remaining) = when (val state = state) {
            is CookingTimerState.Running -> CookingTimerStatus.RUNNING to Duration.between(now, state.endsAt)
            is CookingTimerState.Paused -> CookingTimerStatus.PAUSED to state.remaining
            is CookingTimerState.Ringing -> CookingTimerStatus.RINGING to Duration.ZERO
            is CookingTimerState.Finished -> CookingTimerStatus.FINISHED to Duration.ZERO
        }
        return CookingTimerUi(
            id = id,
            recipeId = request.recipeId,
            recipeTitle = request.recipeTitle,
            stepIndex = request.stepIndex,
            durationSeconds = request.duration.seconds,
            // Rounded up: a timer shows 0:00 only once it has ended.
            remainingSeconds = ((remaining.toMillis() + 999) / 1000).coerceAtLeast(0),
            status = status
        )
    }

    private companion object {
        /** Short enough for every second to show; the state only changes, and redraws, once per second. */
        const val TICK_MILLIS = 200L
    }
}
