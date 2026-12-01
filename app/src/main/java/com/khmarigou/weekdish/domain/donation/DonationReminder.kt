package com.khmarigou.weekdish.domain.donation

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** What is remembered, on the phone only, to decide when to mention donations. */
data class DonationReminderState(
    /** First day the app was opened. */
    val firstOpenDay: LocalDate? = null,
    /** Number of distinct days the app was opened. */
    val activeDays: Int = 0,
    val lastActiveDay: LocalDate? = null,
    val lastReminderDay: LocalDate? = null,
    /** "Ne plus afficher" or "J'ai déjà donné". */
    val disabled: Boolean = false
)

/**
 * A rare, polite reminder that donations are welcome: never in the first weeks, only for people who
 * actually use the app, at most every few months, and never again once they say so.
 */
object DonationReminderPolicy {
    const val MIN_DAYS_SINCE_FIRST_OPEN = 30L
    const val MIN_ACTIVE_DAYS = 10
    const val MIN_DAYS_BETWEEN_REMINDERS = 120L

    fun shouldRemind(state: DonationReminderState, today: LocalDate): Boolean {
        if (state.disabled) return false
        val firstOpen = state.firstOpenDay ?: return false
        if (ChronoUnit.DAYS.between(firstOpen, today) < MIN_DAYS_SINCE_FIRST_OPEN) return false
        if (state.activeDays < MIN_ACTIVE_DAYS) return false
        val lastReminder = state.lastReminderDay ?: return true
        return ChronoUnit.DAYS.between(lastReminder, today) >= MIN_DAYS_BETWEEN_REMINDERS
    }

    /** Counts [today] as a day of use (once per day). */
    fun recordOpen(state: DonationReminderState, today: LocalDate): DonationReminderState {
        if (state.lastActiveDay == today) return state
        return state.copy(
            firstOpenDay = state.firstOpenDay ?: today,
            activeDays = state.activeDays + 1,
            lastActiveDay = today
        )
    }
}
