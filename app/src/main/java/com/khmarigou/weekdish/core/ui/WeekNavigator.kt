package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import java.time.LocalDate

/** "Semaine du …" header with previous / next arrows, shared by the planner and the shopping list. */
@Composable
fun WeekNavigator(
    weekStart: LocalDate,
    isCurrentWeek: Boolean,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onGoToCurrentWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPreviousWeek) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.week_previous_cd)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.week_of, weekStart.formatDayMonth()),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (isCurrentWeek) {
                Text(
                    text = stringResource(R.string.week_this_week),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                TextButton(onClick = onGoToCurrentWeek) {
                    Text(stringResource(R.string.week_go_to_current))
                }
            }
        }
        IconButton(onClick = onNextWeek) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.week_next_cd)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WeekNavigatorPreview() {
    WeekDishTheme {
        WeekNavigator(
            weekStart = LocalDate.of(2026, 11, 30),
            isCurrentWeek = false,
            onPreviousWeek = {},
            onNextWeek = {},
            onGoToCurrentWeek = {}
        )
    }
}
