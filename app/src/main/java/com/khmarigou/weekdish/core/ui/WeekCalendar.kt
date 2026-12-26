package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.FrauncesFamily
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.domain.planner.calendarWeeks
import com.khmarigou.weekdish.domain.planner.monthOfWeek
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

/** How many months can be browsed on each side of the displayed week: a century. */
private const val MONTHS_EACH_SIDE = 1200

private val DAY_HEIGHT = 52.dp
private val TODAY_SIZE = 40.dp
private const val OTHER_MONTH_ALPHA = 0.6f

/**
 * Bottom sheet with a month calendar. Tapping any day reports it and closes the sheet.
 * [shownWeekEnabled] is false when the highlighted week itself cannot be picked.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeekCalendarSheet(
    weekStart: LocalDate,
    today: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    title: String? = null,
    shownWeekEnabled: Boolean = true
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        WeekCalendarContent(
            weekStart = weekStart,
            today = today,
            onDateSelected = { date ->
                onDateSelected(date)
                scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
            },
            title = title,
            shownWeekEnabled = shownWeekEnabled
        )
    }
}

@Composable
fun WeekCalendarContent(
    weekStart: LocalDate,
    today: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    shownWeekEnabled: Boolean = true
) {
    // Fixed while the calendar is open: picking a day must not move the pages during the closing animation.
    val firstShownMonth = remember { weekStart.monthOfWeek() }
    val pagerState = rememberPagerState(initialPage = MONTHS_EACH_SIDE) { MONTHS_EACH_SIDE * 2 + 1 }
    val scope = rememberCoroutineScope()
    fun monthAt(page: Int): YearMonth = firstShownMonth.plusMonths((page - MONTHS_EACH_SIDE).toLong())
    fun scrollBy(offset: Int) {
        val target = (pagerState.targetPage + offset).coerceIn(0, pagerState.pageCount - 1)
        scope.launch { pagerState.animateScrollToPage(target) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (title != null) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { scrollBy(-1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.calendar_previous_month_cd)
                )
            }
            Text(
                text = monthAt(pagerState.currentPage).formatMonthYear(),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = FrauncesFamily),
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { scrollBy(1) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.calendar_next_month_cd)
                )
            }
        }
        // Each day already announces its full date.
        Row(modifier = Modifier.clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach { day ->
                Text(
                    text = day.formatInitial(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        HorizontalPager(state = pagerState, pageSpacing = 16.dp) { page ->
            MonthPage(
                month = monthAt(page),
                weekStart = weekStart,
                today = today,
                shownWeekEnabled = shownWeekEnabled,
                onDateSelected = onDateSelected
            )
        }
    }
}

@Composable
private fun MonthPage(
    month: YearMonth,
    weekStart: LocalDate,
    today: LocalDate,
    shownWeekEnabled: Boolean,
    onDateSelected: (LocalDate) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        month.calendarWeeks().forEach { monday ->
            val isShownWeek = monday == weekStart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(if (isShownWeek) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)
            ) {
                DayOfWeek.entries.forEach { day ->
                    val date = monday.plusDays(day.value - 1L)
                    DayCell(
                        date = date,
                        isToday = date == today,
                        isInMonth = YearMonth.from(date) == month,
                        isInShownWeek = isShownWeek,
                        enabled = shownWeekEnabled || !isShownWeek,
                        onClick = { onDateSelected(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isToday: Boolean,
    isInMonth: Boolean,
    isInShownWeek: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fullDate = date.formatLongDate()
    val description = if (isToday) "$fullDate, ${stringResource(R.string.calendar_today)}" else fullDate
    val colors = MaterialTheme.colorScheme
    val textColor = when {
        isToday -> colors.onPrimary
        isInShownWeek -> colors.onPrimaryContainer
        else -> colors.onSurface
    }
    Box(
        modifier = modifier
            .height(DAY_HEIGHT)
            .clip(CircleShape)
            .selectable(selected = isInShownWeek, enabled = enabled, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(TODAY_SIZE)
                .background(if (isToday) colors.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isInMonth || isToday) textColor else textColor.copy(alpha = OTHER_MONTH_ALPHA)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WeekCalendarPreview() {
    WeekDishTheme {
        WeekCalendarContent(
            weekStart = LocalDate.of(2026, 12, 14),
            today = LocalDate.of(2026, 12, 2),
            onDateSelected = {}
        )
    }
}
