package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import kotlinx.coroutines.flow.Flow

/** Timers of the recipes being cooked. They keep running, and ring, while the app is closed. */
interface CookingTimerRepository {
    fun observeTimers(): Flow<List<CookingTimer>>
    suspend fun start(request: CookingTimerRequest)
    suspend fun pause(id: Int)
    suspend fun resume(id: Int)
    /** One more minute, also for a timer that has ended. */
    suspend fun extend(id: Int)
    suspend fun stop(id: Int)

    /** Makes the timers whose time has come ring, or stop ringing. */
    suspend fun refresh()

    /** Sets alarms and notifications again: the system drops them on restart or when a permission changes. */
    suspend fun restore()

    /** True once, when the user should be told how to let timers ring on time. */
    suspend fun takeExactAlarmPrompt(): Boolean
}
