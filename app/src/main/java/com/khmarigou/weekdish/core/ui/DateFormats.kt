package com.khmarigou.weekdish.core.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Dates follow the app language, read when formatting since the user can change it at any time.
private fun isEnglish(locale: Locale): Boolean = locale.language == "en"

/** "30 novembre" or "November 30" */
fun LocalDate.formatDayMonth(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(if (isEnglish(locale)) "MMMM d" else "d MMMM", locale).format(this)

/** "12 déc. 2026" or "Dec 12, 2026" */
fun LocalDate.formatFullDate(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(if (isEnglish(locale)) "MMM d, yyyy" else "d MMM yyyy", locale).format(this)

/** "lundi 7 décembre 2026" or "Monday, December 7, 2026" */
fun LocalDate.formatLongDate(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern(if (isEnglish(locale)) "EEEE, MMMM d, yyyy" else "EEEE d MMMM yyyy", locale).format(this)

/** "L" for lundi or "M" for Monday */
fun DayOfWeek.formatInitial(locale: Locale = Locale.getDefault()): String = getDisplayName(TextStyle.NARROW, locale)

/** "Décembre 2026" or "December 2026", capitalized as a title */
fun YearMonth.formatMonthYear(locale: Locale = Locale.getDefault()): String =
    DateTimeFormatter.ofPattern("MMMM yyyy", locale).format(this)
        .replaceFirstChar { it.titlecase(locale) }
