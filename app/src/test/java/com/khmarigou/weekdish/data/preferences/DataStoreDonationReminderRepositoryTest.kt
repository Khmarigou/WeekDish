package com.khmarigou.weekdish.data.preferences

import com.khmarigou.weekdish.domain.donation.DonationReminderState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DataStoreDonationReminderRepositoryTest {

    private val day1 = LocalDate.of(2026, 12, 1)

    @Test
    fun `days of use, reminder date and opt-out are remembered`() = runTest {
        val repository = DataStoreDonationReminderRepository(InMemoryPreferencesDataStore())
        assertEquals(DonationReminderState(), repository.observeState().first())

        repository.recordOpen(day1)
        repository.recordOpen(day1)
        repository.recordOpen(day1.plusDays(3))
        repository.postpone(day1.plusDays(40))

        val state = repository.observeState().first()
        assertEquals(day1, state.firstOpenDay)
        assertEquals(2, state.activeDays)
        assertEquals(day1.plusDays(3), state.lastActiveDay)
        assertEquals(day1.plusDays(40), state.lastReminderDay)

        repository.disable()
        assertTrue(repository.observeState().first().disabled)
    }
}
