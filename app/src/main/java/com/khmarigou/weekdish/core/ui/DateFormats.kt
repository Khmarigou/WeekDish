package com.khmarigou.weekdish.core.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// The UI is French-only, so dates follow French formatting regardless of the device language.
private val appLocale: Locale = Locale.FRANCE

private val dayMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM", appLocale)
private val fullDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", appLocale)

/** "30 novembre" */
fun LocalDate.formatDayMonth(): String = dayMonthFormatter.format(this)

/** "12 déc. 2026" */
fun LocalDate.formatFullDate(): String = fullDateFormatter.format(this)
