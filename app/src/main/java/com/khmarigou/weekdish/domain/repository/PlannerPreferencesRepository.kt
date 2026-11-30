package com.khmarigou.weekdish.domain.repository

import kotlinx.coroutines.flow.Flow

interface PlannerPreferencesRepository {
    /** Tags never planned by the generator (e.g. desserts), remembered across generations. */
    fun observeExcludedTags(): Flow<Set<String>>

    suspend fun setExcludedTags(tags: Set<String>)
}
