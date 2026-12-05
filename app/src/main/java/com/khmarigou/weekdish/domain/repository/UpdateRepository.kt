package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.update.UpdateState
import kotlinx.coroutines.flow.Flow

/**
 * Tells whether a newer version of the app exists. Each distribution channel has its own implementation, chosen
 * in `updateModule` from the `updateSource` Gradle property; the UI only knows this interface.
 */
interface UpdateRepository {
    /** False when this build gets its updates elsewhere: the UI then shows nothing about updates. */
    val isSupported: Boolean

    /** [UpdateState.None] while the check is turned off. */
    fun observeState(): Flow<UpdateState>

    fun observeCheckEnabled(): Flow<Boolean>

    suspend fun setCheckEnabled(enabled: Boolean)

    /** Asks the source when the last check is old enough; failures are silent and retried at a later launch. */
    suspend fun checkIfDue()

    suspend fun markSeen(version: String)
}
