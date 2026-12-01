package com.khmarigou.weekdish.feature.donation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.domain.donation.DonationReminderPolicy
import com.khmarigou.weekdish.domain.repository.DonationReminderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

/**
 * Counts the day of use, then decides once per app launch whether to show the donation reminder.
 *
 * @param donationsAvailable false while the donation link is provisional (release builds).
 */
class DonationReminderViewModel(
    private val repository: DonationReminderRepository,
    private val clock: Clock,
    private val donationsAvailable: Boolean
) : ViewModel() {

    private val _showReminder = MutableStateFlow(false)
    val showReminder: StateFlow<Boolean> = _showReminder.asStateFlow()

    init {
        launchSafely {
            val today = LocalDate.now(clock)
            repository.recordOpen(today)
            val state = repository.observeState().first()
            _showReminder.value = donationsAvailable && DonationReminderPolicy.shouldRemind(state, today)
        }
    }

    /** The donation page is opened by the screen; the next reminder waits a few months. */
    fun onDonate() = postpone()

    fun onLater() = postpone()

    fun onNeverAgain() {
        _showReminder.value = false
        launchSafely { repository.disable() }
    }

    private fun postpone() {
        _showReminder.value = false
        launchSafely { repository.postpone(LocalDate.now(clock)) }
    }

    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // A reminder is never worth an error message: at worst it shows again later.
            }
        }
    }
}
