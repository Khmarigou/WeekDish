package com.khmarigou.weekdish.feature.recipes.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.recipetext.StepDurationFinder
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.formatCountdown
import com.khmarigou.weekdish.core.ui.formatTimerLength

const val TIMER_HOURS_TAG = "timer_hours"
const val TIMER_MINUTES_TAG = "timer_minutes"

private const val MAX_TIMER_HOURS = StepDurationFinder.MAX_SECONDS / 3600

/** The timer started from the button of a step's duration, which it replaces until it is stopped. */
internal fun List<CookingTimerUi>.startedFrom(recipeId: Long, stepIndex: Int, seconds: Int): CookingTimerUi? =
    firstOrNull { it.recipeId == recipeId && it.stepIndex == stepIndex && it.durationSeconds == seconds.toLong() }

/** One large button per duration written in the step, or its countdown once started. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StepTimers(
    durations: List<Int>,
    recipeId: Long,
    stepIndex: Int,
    timers: List<CookingTimerUi>,
    actions: CookingTimerActions,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        durations.forEach { seconds ->
            val timer = timers.startedFrom(recipeId, stepIndex, seconds)
            if (timer != null) {
                CookingTimerCard(timer, actions)
            } else {
                val length = formatTimerLength(resources, seconds.toLong())
                val description = stringResource(R.string.timer_start_cd, length)
                FilledTonalButton(
                    onClick = { actions.onStart(stepIndex, seconds.toLong()) },
                    modifier = Modifier
                        .heightIn(min = 64.dp)
                        .semantics { contentDescription = description }
                ) {
                    Icon(imageVector = Icons.Outlined.Timer, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(text = length, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

/** Timers not already shown by the current step, so none is forgotten while moving through the recipe. */
@Composable
internal fun CookingTimersBand(
    timers: List<CookingTimerUi>,
    isMuted: Boolean,
    actions: CookingTimerActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 230.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isMuted) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.timer_muted),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = actions.onOpenNotificationSettings) {
                    Text(stringResource(R.string.timer_muted_settings))
                }
            }
        }
        timers.forEach { CookingTimerCard(it, actions) }
    }
}

@Composable
internal fun CookingTimerCard(timer: CookingTimerUi, actions: CookingTimerActions, modifier: Modifier = Modifier) {
    val hasEnded = timer.status == CookingTimerStatus.RINGING || timer.status == CookingTimerStatus.FINISHED
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = when {
            hasEnded -> MaterialTheme.colorScheme.tertiaryContainer
            timer.status == CookingTimerStatus.PAUSED -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.secondaryContainer
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasEnded) stringResource(R.string.timer_finished) else formatCountdown(timer.remainingSeconds),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = stringResource(
                        R.string.timer_notification_step,
                        timer.stepIndex + 1,
                        timer.recipeTitle
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (timer.status == CookingTimerStatus.RUNNING) {
                IconButton(onClick = { actions.onPause(timer.id) }) {
                    Icon(Icons.Rounded.Pause, contentDescription = stringResource(R.string.timer_pause))
                }
            }
            if (timer.status == CookingTimerStatus.PAUSED) {
                IconButton(onClick = { actions.onResume(timer.id) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.timer_resume))
                }
            }
            val extendDescription = stringResource(R.string.timer_extend_cd)
            TextButton(
                onClick = { actions.onExtend(timer.id) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = extendDescription }
            ) {
                Text(stringResource(R.string.timer_extend))
            }
            if (timer.status == CookingTimerStatus.RINGING) {
                Button(
                    onClick = { actions.onStop(timer.id) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .padding(end = 6.dp)
                ) {
                    Text(stringResource(R.string.timer_stop))
                }
            } else {
                IconButton(onClick = { actions.onStop(timer.id) }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(
                            if (hasEnded) R.string.timer_dismiss_cd else R.string.timer_stop
                        )
                    )
                }
            }
        }
    }
}

/** A timer of any length, for a step that gives none. */
@Composable
internal fun CustomTimerDialog(onStart: (seconds: Long) -> Unit, onDismiss: () -> Unit) {
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    val seconds = (hours.toLongOrNull() ?: 0) * 3600 + (minutes.toLongOrNull() ?: 0) * 60
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
        title = { Text(stringResource(R.string.timer_custom_title)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TimeField(
                    label = stringResource(R.string.timer_custom_hours),
                    value = hours,
                    onValueChange = {
                        hours = it
                        // 24 h is the longest timer: no minutes on top.
                        if (it.toIntOrNull() == MAX_TIMER_HOURS && minutes.isNotEmpty()) minutes = "0"
                    },
                    max = MAX_TIMER_HOURS,
                    tag = TIMER_HOURS_TAG,
                    modifier = Modifier.weight(1f)
                )
                TimeField(
                    label = stringResource(R.string.timer_custom_minutes),
                    value = minutes,
                    onValueChange = { minutes = it },
                    max = if (hours.toIntOrNull() == MAX_TIMER_HOURS) 0 else 59,
                    tag = TIMER_MINUTES_TAG,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onStart(seconds) },
                enabled = seconds in 1..StepDurationFinder.MAX_SECONDS
            ) {
                Text(stringResource(R.string.timer_custom_start))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.timer_cancel)) }
        }
    )
}

@Composable
private fun TimeField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    /** A larger number is replaced by this one. */
    max: Int,
    tag: String,
    modifier: Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        SoftTextField(
            value = value,
            onValueChange = { text ->
                val digits = text.filter(Char::isDigit)
                val number = digits.toIntOrNull()
                onValueChange(
                    when {
                        digits.isEmpty() -> ""
                        // Too long to be read as a number, or above the maximum.
                        number == null || number > max -> max.toString()
                        else -> digits.takeLast(2)
                    }
                )
            },
            modifier = Modifier.testTag(tag),
            placeholder = "0",
            singleLine = true,
            textStyle = MaterialTheme.typography.headlineSmall,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
}

/** Leaving the preparation does not say whether its timers are still needed. */
@Composable
internal fun LeaveWithTimersDialog(
    timerCount: Int,
    onKeep: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
        title = { Text(pluralStringResource(R.plurals.timer_leave_title, timerCount)) },
        text = { Text(pluralStringResource(R.plurals.timer_leave_message, timerCount, timerCount)) },
        confirmButton = {
            Button(onClick = onKeep) { Text(stringResource(R.string.timer_leave_keep)) }
        },
        dismissButton = {
            TextButton(onClick = onStop) { Text(stringResource(R.string.timer_stop)) }
        }
    )
}

/** The system has no pop-up for exact alarms: this one leads to its settings page. */
@Composable
internal fun ExactAlarmDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
        title = { Text(stringResource(R.string.timer_exact_title)) },
        text = { Text(stringResource(R.string.timer_exact_message)) },
        confirmButton = {
            Button(onClick = onAllow) { Text(stringResource(R.string.timer_exact_allow)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.timer_exact_later)) }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun StepTimersPreview() {
    val timer = CookingTimerUi(1, 1L, "Crêpes", 0, 600, 425, CookingTimerStatus.RUNNING)
    WeekDishTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StepTimers(listOf(600, 900), 1L, 0, listOf(timer), CookingTimerActions())
            CookingTimersBand(
                timers = listOf(
                    timer.copy(id = 2, status = CookingTimerStatus.PAUSED),
                    timer.copy(id = 3, status = CookingTimerStatus.RINGING)
                ),
                isMuted = true,
                actions = CookingTimerActions()
            )
        }
    }
}

@Preview
@Composable
private fun CustomTimerDialogPreview() {
    WeekDishTheme { CustomTimerDialog(onStart = {}, onDismiss = {}) }
}

@Preview
@Composable
private fun LeaveWithTimersDialogPreview() {
    WeekDishTheme { LeaveWithTimersDialog(timerCount = 2, onKeep = {}, onStop = {}, onDismiss = {}) }
}

@Preview
@Composable
private fun ExactAlarmDialogPreview() {
    WeekDishTheme { ExactAlarmDialog(onAllow = {}, onDismiss = {}) }
}
