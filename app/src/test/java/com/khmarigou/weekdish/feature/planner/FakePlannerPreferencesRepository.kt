package com.khmarigou.weekdish.feature.planner

import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePlannerPreferencesRepository(initialExcluded: Set<String> = emptySet()) : PlannerPreferencesRepository {
    val excludedTags = MutableStateFlow(initialExcluded)

    override fun observeExcludedTags(): Flow<Set<String>> = excludedTags

    override suspend fun setExcludedTags(tags: Set<String>) {
        excludedTags.value = tags
    }
}
