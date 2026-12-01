package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.donation.DonationReminderState
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Remembers app usage and the answers to the donation reminder, on the phone only. */
interface DonationReminderRepository {
    fun observeState(): Flow<DonationReminderState>

    suspend fun recordOpen(today: LocalDate)

    /** "Faire un don" or "Plus tard": the next reminder waits a few months. */
    suspend fun postpone(today: LocalDate)

    /** "J'ai déjà donné" / "Ne plus afficher". */
    suspend fun disable()
}
