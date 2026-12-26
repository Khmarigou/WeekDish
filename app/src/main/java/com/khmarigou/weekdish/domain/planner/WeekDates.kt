package com.khmarigou.weekdish.domain.planner

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

private const val CALENDAR_WEEKS = 6L

/** Weeks start on Monday. */
fun LocalDate.startOfWeek(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** The month holding most of the week that starts on this Monday, i.e. the month of its Thursday. */
fun LocalDate.monthOfWeek(): YearMonth = YearMonth.from(plusDays(3))

/**
 * Mondays of the weeks shown on a calendar page for this month. Always six, the most a month can
 * span, so that every page has the same height.
 */
fun YearMonth.calendarWeeks(): List<LocalDate> {
    val firstWeek = atDay(1).startOfWeek()
    return (0 until CALENDAR_WEEKS).map(firstWeek::plusWeeks)
}
