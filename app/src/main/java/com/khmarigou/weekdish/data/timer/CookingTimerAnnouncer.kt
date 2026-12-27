package com.khmarigou.weekdish.data.timer

import com.khmarigou.weekdish.domain.timer.CookingTimer

/** Tells the phone about the timers: alarms to wake it up on time, and notifications. */
interface CookingTimerAnnouncer {
    fun announce(timer: CookingTimer)
    /** Sets the alarm of [timer] again, leaving its notification alone. */
    fun schedule(timer: CookingTimer)
    fun forget(id: Int)
    fun canRingOnTime(): Boolean
}
