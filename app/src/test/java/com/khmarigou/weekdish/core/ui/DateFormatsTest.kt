package com.khmarigou.weekdish.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

class DateFormatsTest {

    private val date = LocalDate.of(2026, 11, 30)

    @Test
    fun `dates follow the app language`() {
        assertEquals("30 novembre", date.formatDayMonth(Locale.FRENCH))
        assertEquals("November 30", date.formatDayMonth(Locale.ENGLISH))
        assertEquals("Nov 30, 2026", date.formatFullDate(Locale.ENGLISH))
        assertEquals("30 nov. 2026", date.formatFullDate(Locale.FRENCH))
        assertEquals("Monday, November 30, 2026", date.formatLongDate(Locale.ENGLISH))
        assertEquals("lundi 30 novembre 2026", date.formatLongDate(Locale.FRENCH))
        assertEquals("November 2026", YearMonth.from(date).formatMonthYear(Locale.ENGLISH))
        assertEquals("Novembre 2026", YearMonth.from(date).formatMonthYear(Locale.FRENCH))
        assertEquals("M", date.dayOfWeek.formatInitial(Locale.ENGLISH))
        assertEquals("L", date.dayOfWeek.formatInitial(Locale.FRENCH))
    }
}
