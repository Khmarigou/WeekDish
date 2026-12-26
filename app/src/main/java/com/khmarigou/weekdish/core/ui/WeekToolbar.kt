package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import java.time.LocalDate

/** Main action of a screen, shown as the floating action button attached to the [WeekToolbar]. */
class WeekToolbarAction(
    val icon: ImageVector,
    val contentDescription: String,
    val onClick: () -> Unit,
    val badgeCount: Int = 0
)

/**
 * Material 3 Expressive floating toolbar centred at the bottom of the planner and the shopping list:
 * previous / next week around the current week, which opens a calendar to jump to any week, a shortcut back to this week, and the screen's main
 * action as the attached floating action button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WeekToolbar(
    weekStart: LocalDate,
    isCurrentWeek: Boolean,
    today: LocalDate,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onGoToCurrentWeek: () -> Unit,
    modifier: Modifier = Modifier,
    action: WeekToolbarAction? = null,
    scrollBehavior: FloatingToolbarScrollBehavior? = null
) {
    var showCalendar by rememberSaveable { mutableStateOf(false) }
    if (showCalendar) {
        WeekCalendarSheet(
            weekStart = weekStart,
            today = today,
            onDateSelected = onDateSelected,
            onDismiss = { showCalendar = false }
        )
    }
    val content: @Composable RowScope.() -> Unit = {
        IconButton(onClick = onPreviousWeek) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.week_previous_cd)
            )
        }
        WeekLabel(weekStart = weekStart, isCurrentWeek = isCurrentWeek, onClick = { showCalendar = true })
        IconButton(onClick = onNextWeek) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.week_next_cd)
            )
        }
    }
    val currentWeekShortcut: @Composable RowScope.() -> Unit = {
        AnimatedVisibility(visible = !isCurrentWeek) {
            IconButton(onClick = onGoToCurrentWeek) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = stringResource(R.string.week_go_to_current)
                )
            }
        }
    }
    val colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
    if (action == null) {
        HorizontalFloatingToolbar(
            expanded = true,
            modifier = modifier,
            colors = colors,
            scrollBehavior = scrollBehavior,
            // Without trailing content the toolbar adds a "balancing" padding that is computed
            // from the first icon button and blows the toolbar up around our label.
            trailingContent = currentWeekShortcut,
            content = content
        )
    } else {
        HorizontalFloatingToolbar(
            expanded = true,
            floatingActionButton = {
                FloatingToolbarDefaults.VibrantFloatingActionButton(onClick = action.onClick) {
                    ActionIcon(action)
                }
            },
            modifier = modifier,
            colors = colors,
            scrollBehavior = scrollBehavior
        ) {
            content()
            currentWeekShortcut()
        }
    }
}

@Composable
private fun WeekLabel(weekStart: LocalDate, isCurrentWeek: Boolean, onClick: () -> Unit) {
    val fullLabel = stringResource(R.string.week_of, weekStart.formatDayMonth())
    val thisWeek = stringResource(R.string.week_this_week)
    Column(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                onClickLabel = stringResource(R.string.week_open_calendar),
                role = Role.Button,
                onClick = onClick
            )
            .widthIn(min = 96.dp)
            .heightIn(min = 48.dp)
            .clearAndSetSemantics {
                contentDescription = if (isCurrentWeek) "$fullLabel, $thisWeek" else fullLabel
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isCurrentWeek) thisWeek else stringResource(R.string.week_label_prefix),
            style = MaterialTheme.typography.labelSmall,
            color = if (isCurrentWeek) MaterialTheme.colorScheme.primary else LocalContentColor.current
        )
        Text(
            text = weekStart.formatDayMonth(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ActionIcon(action: WeekToolbarAction) {
    if (action.badgeCount > 0) {
        BadgedBox(badge = { Badge { Text(action.badgeCount.toString()) } }) {
            Icon(imageVector = action.icon, contentDescription = action.contentDescription)
        }
    } else {
        Icon(imageVector = action.icon, contentDescription = action.contentDescription)
    }
}

@Preview(showBackground = true)
@Composable
private fun WeekToolbarPreview() {
    WeekDishTheme {
        WeekToolbar(
            weekStart = LocalDate.of(2026, 11, 30),
            isCurrentWeek = false,
            today = LocalDate.of(2026, 11, 25),
            onPreviousWeek = {},
            onNextWeek = {},
            onDateSelected = {},
            onGoToCurrentWeek = {},
            action = WeekToolbarAction(Icons.Rounded.AutoAwesome, stringResource(R.string.planner_generate), {})
        )
    }
}
