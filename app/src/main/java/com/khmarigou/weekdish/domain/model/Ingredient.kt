package com.khmarigou.weekdish.domain.model

import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.text.Normalizer
import java.util.Locale

data class Ingredient(
    val id: Long = 0L,
    val name: String,
    val normalizedName: String = normalizeIngredientName(name),
    val defaultUnit: MeasurementUnit = MeasurementUnit.GRAM
)

fun normalizeIngredientName(raw: String): String {
    val trimmed = raw.trim().lowercase(Locale.FRANCE)
    val decomposed = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
    return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace(Regex("\\s+"), " ")
}
