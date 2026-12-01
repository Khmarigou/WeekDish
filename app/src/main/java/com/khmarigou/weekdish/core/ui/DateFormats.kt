package com.khmarigou.weekdish.core.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Dates follow the app language, read when formatting since the user can change it at any time.
private fun isEnglish(locale: Locale): Boolean = locale.language == "en"

/** "30 novembre" or "November 30" */
fun LocalDate.formatDayMonth(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(if (isEnglish(locale)) "MMMM d" else "d MMMM", locale).format(this)

/** "12 déc. 2026" or "Dec 12, 2026" */
fun LocalDate.formatFullDate(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(if (isEnglish(locale)) "MMM d, yyyy" else "d MMM yyyy", locale).format(this)
