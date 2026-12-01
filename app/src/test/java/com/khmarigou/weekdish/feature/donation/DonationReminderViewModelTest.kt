package com.khmarigou.weekdish.feature.donation

import com.khmarigou.weekdish.domain.donation.DonationReminderState
import com.khmarigou.weekdish.domain.repository.DonationReminderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DonationReminderViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val today = LocalDate.of(2026, 12, 2)
    private val clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
    private val regularUser = DonationReminderState(
        firstOpenDay = today.minusDays(60),
        activeDays = 20,
        lastActiveDay = today.minusDays(1)
    )

    private class FakeRepository(initial: DonationReminderState) : DonationReminderRepository {
        val state = MutableStateFlow(initial)
        override fun observeState(): Flow<DonationReminderState> = state
        override suspend fun recordOpen(today: LocalDate) =
            state.update { it.copy(lastActiveDay = today, activeDays = it.activeDays + 1) }
        override suspend fun postpone(today: LocalDate) = state.update { it.copy(lastReminderDay = today) }
        override suspend fun disable() = state.update { it.copy(disabled = true) }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `a regular user sees the reminder, and later postpones it`() = runTest {
        val repository = FakeRepository(regularUser)
        val viewModel = DonationReminderViewModel(repository, clock, donationsAvailable = true)
        advanceUntilIdle()
        assertTrue(viewModel.showReminder.value)
        assertEquals(today, repository.state.value.lastActiveDay)

        viewModel.onLater()
        advanceUntilIdle()
        assertFalse(viewModel.showReminder.value)
        assertEquals(today, repository.state.value.lastReminderDay)
    }

    @Test
    fun `donating also postpones, never again disables`() = runTest {
        val repository = FakeRepository(regularUser)
        val viewModel = DonationReminderViewModel(repository, clock, donationsAvailable = true)
        advanceUntilIdle()

        viewModel.onDonate()
        advanceUntilIdle()
        assertEquals(today, repository.state.value.lastReminderDay)

        viewModel.onNeverAgain()
        advanceUntilIdle()
        assertTrue(repository.state.value.disabled)
        assertFalse(viewModel.showReminder.value)
    }

    @Test
    fun `no reminder while the donation link is provisional`() = runTest {
        val viewModel = DonationReminderViewModel(FakeRepository(regularUser), clock, donationsAvailable = false)
        advanceUntilIdle()
        assertFalse(viewModel.showReminder.value)
    }
}
