package com.khmarigou.weekdish.data.update

import com.khmarigou.weekdish.domain.repository.UpdateRepository
import com.khmarigou.weekdish.domain.update.UpdateState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Builds whose updates come from elsewhere (updateSource=none): no request, nothing shown. */
class DisabledUpdateRepository : UpdateRepository {
    override val isSupported: Boolean = false

    override fun observeState(): Flow<UpdateState> = flowOf(UpdateState.None)

    override fun observeCheckEnabled(): Flow<Boolean> = flowOf(false)

    override suspend fun setCheckEnabled(enabled: Boolean) = Unit

    override suspend fun checkIfDue() = Unit

    override suspend fun markSeen(version: String) = Unit
}
