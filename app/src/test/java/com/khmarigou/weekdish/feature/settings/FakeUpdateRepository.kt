package com.khmarigou.weekdish.feature.settings

import com.khmarigou.weekdish.domain.repository.UpdateRepository
import com.khmarigou.weekdish.domain.update.UpdateState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

class FakeUpdateRepository(
    override val isSupported: Boolean = true,
    initialState: UpdateState = UpdateState.None
) : UpdateRepository {
    val state = MutableStateFlow(initialState)
    val checkEnabled = MutableStateFlow(true)
    var checks = 0
    var seenVersion: String? = null

    override fun observeState(): Flow<UpdateState> =
        combine(state, checkEnabled) { current, enabled -> if (enabled) current else UpdateState.None }

    override fun observeCheckEnabled(): Flow<Boolean> = checkEnabled

    override suspend fun setCheckEnabled(enabled: Boolean) {
        checkEnabled.value = enabled
    }

    override suspend fun checkIfDue() {
        checks++
    }

    override suspend fun markSeen(version: String) {
        seenVersion = version
    }
}
