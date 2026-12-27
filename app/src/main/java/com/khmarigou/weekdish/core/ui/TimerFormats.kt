package com.khmarigou.weekdish.core.ui

import android.content.res.Resources
import com.khmarigou.weekdish.R
import java.util.Locale

/** Length of a timer in words: "20 min", "1 h 30 min", "45 s". */
fun formatTimerLength(resources: Resources, seconds: Long): String {
    val hours = (seconds / 3600).toInt()
    val minutes = (seconds % 3600 / 60).toInt()
    val rest = (seconds % 60).toInt()
    return listOfNotNull(
        hours.takeIf { it > 0 }?.let { resources.getString(R.string.timer_length_hours, it) },
        minutes.takeIf { it > 0 }?.let { resources.getString(R.string.timer_length_minutes, it) },
        rest.takeIf { it > 0 }?.let { resources.getString(R.string.timer_length_seconds, it) }
    ).joinToString(" ")
}

/** Time left, as on a clock: "4:05", "1:20:00". */
fun formatCountdown(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = seconds % 3600 / 60
    val rest = seconds % 60
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, rest)
    } else {
        String.format(Locale.getDefault(), "%d:%02d", minutes, rest)
    }
}
