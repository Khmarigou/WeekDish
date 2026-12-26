package com.khmarigou.weekdish.feature.pantry

import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import com.khmarigou.weekdish.domain.shopping.AddPantryItemsToShoppingUseCase
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Wednesday 2 December 2026: its week starts on Monday 30 November. */
val testClock: Clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)

fun pantryViewModel(pantry: PantryRepository, shopping: ShoppingRepository) =
    PantryViewModel(pantry, shopping, AddPantryItemsToShoppingUseCase(shopping), testClock)
