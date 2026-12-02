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

/**
 * Key that treats singular and plural as the same ingredient ("citron" / "citrons", "tomato" / "tomatoes"),
 * used to merge lines. Only for comparison: never stored as a name.
 */
fun ingredientMatchKey(raw: String): String =
    normalizeIngredientName(raw).split(' ').joinToString(" ") { singularize(it) }

private fun singularize(word: String): String = when {
    word.length <= 3 -> word
    word.endsWith("ies") && word.length > 4 -> word.dropLast(3) + "y"
    word.endsWith("oes") -> word.dropLast(2)
    word.endsWith("ss") -> word
    word.endsWith('s') || word.endsWith('x') -> word.dropLast(1)
    else -> word
}
