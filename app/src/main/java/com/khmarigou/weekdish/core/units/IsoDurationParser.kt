package com.khmarigou.weekdish.core.units

import kotlin.math.roundToInt

/**
 * Parses ISO 8601 duration strings (e.g. "PT30M", "PT1H15M", "P0DT45M") into minutes.
 */
object IsoDurationParser {

    private val isoDurationRegex = Regex(
        "^P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?)?$",
        RegexOption.IGNORE_CASE
    )

    fun parseMinutes(raw: String?): Int? {
        val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val match = isoDurationRegex.matchEntire(trimmed) ?: return null

        val days = match.groupValues[1].toIntOrNull() ?: 0
        val hours = match.groupValues[2].toIntOrNull() ?: 0
        val minutes = match.groupValues[3].toIntOrNull() ?: 0
        val seconds = match.groupValues[4].toIntOrNull() ?: 0

        if (match.groupValues.drop(1).all { it.isEmpty() }) return null

        val totalMinutes = days * 24 * 60 + hours * 60 + minutes + (seconds / 60.0).roundToInt()
        return totalMinutes.takeIf { it > 0 }
    }
}
