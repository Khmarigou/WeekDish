package com.khmarigou.weekdish.domain.model

import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.time.LocalDate

data class PantryItem(
    val id: Long = 0L,
    val ingredient: Ingredient,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val expiryDate: LocalDate? = null
)
