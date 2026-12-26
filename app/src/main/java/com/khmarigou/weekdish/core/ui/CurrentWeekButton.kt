package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme

/** Shortcut back to the current week, shown only while another week is displayed. */
@Composable
fun CurrentWeekButton(
    isCurrentWeek: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Gap before the next element, which appears and disappears along with the button. */
    endSpacing: Dp = 0.dp
) {
    AnimatedVisibility(
        visible = !isCurrentWeek,
        modifier = modifier,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally()
    ) {
        FilledTonalIconButton(onClick = onClick, modifier = Modifier.padding(end = endSpacing)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = stringResource(R.string.week_go_to_current)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CurrentWeekButtonPreview() {
    WeekDishTheme {
        CurrentWeekButton(isCurrentWeek = false, onClick = {})
    }
}
