package com.khmarigou.weekdish.domain.planner

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekDatesTest {

    @Test
    fun `a month starting on Monday begins with its own first day`() {
        val weeks = YearMonth.of(2026, 6).calendarWeeks()
        assertEquals(LocalDate.of(2026, 6, 1), weeks.first())
        assertEquals(LocalDate.of(2026, 7, 6), weeks.last())
    }

    @Test
    fun `a month starting on Sunday begins in the previous month and still fits`() {
        val weeks = YearMonth.of(2026, 11).calendarWeeks()
        assertEquals(LocalDate.of(2026, 10, 26), weeks.first())
        assertEquals(LocalDate.of(2026, 11, 30), weeks.last())
    }

    @Test
    fun `every page has six weeks, even for a four week February`() {
        val weeks = YearMonth.of(2027, 2).calendarWeeks()
        assertEquals(6, weeks.size)
        assertEquals(LocalDate.of(2027, 2, 1), weeks.first())
    }

    @Test
    fun `January begins in the previous year`() {
        assertEquals(LocalDate.of(2026, 12, 28), YearMonth.of(2027, 1).calendarWeeks().first())
    }

    @Test
    fun `a week across two months belongs to the one holding most of its days`() {
        assertEquals(YearMonth.of(2026, 12), LocalDate.of(2026, 11, 30).monthOfWeek())
        assertEquals(YearMonth.of(2027, 3), LocalDate.of(2027, 3, 22).monthOfWeek())
    }
}
