package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import com.khmarigou.weekdish.domain.timer.CookingTimer
import com.khmarigou.weekdish.domain.timer.CookingTimerRequest
import com.khmarigou.weekdish.domain.timer.CookingTimerState
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimerStatus
import com.khmarigou.weekdish.feature.recipes.detail.CookingTimersViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class CookingTimersViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val start = Instant.parse("2026-12-27T12:00:00Z")
    private val clock = mockk<Clock> {
        every { instant() } answers { start.plusMillis(dispatcher.scheduler.currentTime) }
    }
    private val request = CookingTimerRequest(7L, "Crêpes", 1, Duration.ofSeconds(10))
    private val stored = MutableStateFlow(
        listOf(CookingTimer(1, request, CookingTimerState.Running(start.plusSeconds(10))))
    )
    private val repository = mockk<CookingTimerRepository>(relaxed = true) {
        every { observeTimers() } returns stored
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the time left goes down each second and the end is not missed`() = runTest(dispatcher) {
        val viewModel = CookingTimersViewModel(repository, clock)
        viewModel.timers.launchIn(backgroundScope)
        runCurrent()
        assertEquals(10L, viewModel.timers.value.single().remainingSeconds)

        advanceTimeBy(3_100)
        assertEquals(7L, viewModel.timers.value.single().remainingSeconds)
        coVerify(exactly = 0) { repository.refresh() }

        advanceTimeBy(7_000)
        coVerify { repository.refresh() }

        stored.value = listOf(CookingTimer(1, request, CookingTimerState.Ringing(clock.instant())))
        runCurrent()
        assertEquals(CookingTimerStatus.RINGING, viewModel.timers.value.single().status)
    }

    @Test
    fun `the exact alarm explanation shows only when the repository asks for it`() = runTest(dispatcher) {
        coEvery { repository.takeExactAlarmPrompt() } returnsMany listOf(true, false)
        val viewModel = CookingTimersViewModel(repository, clock)

        viewModel.onReadyForExactAlarmPrompt()
        runCurrent()
        assertTrue(viewModel.showExactAlarmPrompt.value)

        viewModel.onExactAlarmPromptClosed()
        viewModel.onReadyForExactAlarmPrompt()
        runCurrent()
        assertFalse(viewModel.showExactAlarmPrompt.value)
    }
}
