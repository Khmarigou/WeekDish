package com.khmarigou.weekdish.feature.planner

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent

@Composable
fun PlannerScreen(modifier: Modifier = Modifier) {
    PlannerScreenContent(modifier = modifier)
}

@Composable
fun PlannerScreenContent(modifier: Modifier = Modifier) {
    EmptyTabContent(
        icon = Icons.Outlined.CalendarMonth,
        title = stringResource(R.string.planner_empty_title),
        subtitle = stringResource(R.string.planner_empty_subtitle),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun PlannerScreenPreview() {
    WeekDishTheme {
        PlannerScreenContent()
    }
}
