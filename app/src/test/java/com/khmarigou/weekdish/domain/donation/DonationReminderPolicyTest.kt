package com.khmarigou.weekdish.domain.donation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DonationReminderPolicyTest {

    private val firstOpen = LocalDate.of(2026, 1, 1)
    private val regularUser = DonationReminderState(
        firstOpenDay = firstOpen,
        activeDays = 12,
        lastActiveDay = firstOpen.plusDays(40)
    )

    @Test
    fun `a regular user is reminded after a month of use`() {
        assertTrue(DonationReminderPolicy.shouldRemind(regularUser, firstOpen.plusDays(30)))
    }

    @Test
    fun `never in the first weeks nor for occasional users`() {
        assertFalse(DonationReminderPolicy.shouldRemind(regularUser, firstOpen.plusDays(29)))
        assertFalse(DonationReminderPolicy.shouldRemind(regularUser.copy(activeDays = 9), firstOpen.plusDays(60)))
        assertFalse(DonationReminderPolicy.shouldRemind(DonationReminderState(), firstOpen.plusDays(365)))
    }

    @Test
    fun `at most every four months, and never again once disabled`() {
        val reminded = regularUser.copy(lastReminderDay = firstOpen.plusDays(40))
        assertFalse(DonationReminderPolicy.shouldRemind(reminded, firstOpen.plusDays(159)))
        assertTrue(DonationReminderPolicy.shouldRemind(reminded, firstOpen.plusDays(160)))
        assertFalse(DonationReminderPolicy.shouldRemind(reminded.copy(disabled = true), firstOpen.plusDays(400)))
    }

    @Test
    fun `each day of use is counted once`() {
        val day = LocalDate.of(2026, 3, 1)
        val once = DonationReminderPolicy.recordOpen(DonationReminderState(), day)
        assertEquals(DonationReminderState(firstOpenDay = day, activeDays = 1, lastActiveDay = day), once)
        assertEquals(once, DonationReminderPolicy.recordOpen(once, day))
        val twice = DonationReminderPolicy.recordOpen(once, day.plusDays(1))
        assertEquals(2, twice.activeDays)
        assertEquals(day, twice.firstOpenDay)
    }

    @Test
    fun `only a real https link is offered`() {
        assertTrue(DonationLink.isConfigured())
        assertFalse(DonationLink.isConfigured("https://ko-fi.com/REMPLACER"))
        assertFalse(DonationLink.isConfigured("http://ko-fi.com/weekdish"))
        assertTrue(DonationLink.isConfigured("https://ko-fi.com/weekdish"))
    }
}
