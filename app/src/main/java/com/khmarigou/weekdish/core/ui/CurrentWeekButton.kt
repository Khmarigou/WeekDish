package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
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
    /** False keeps only the arrow, where space is scarce. */
    showLabel: Boolean = true,
    /** Gap before the next element, which appears and disappears along with the button. */
    endSpacing: Dp = 0.dp
) {
    AnimatedVisibility(
        visible = !isCurrentWeek,
        modifier = modifier,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally()
    ) {
        if (showLabel) {
            FilledTonalButton(
                onClick = onClick,
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                modifier = Modifier.padding(end = endSpacing)
            ) {
                BackArrow(Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(R.string.week_this_week),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    // The arrow already announces "back to this week".
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
        } else {
            FilledTonalIconButton(onClick = onClick, modifier = Modifier.padding(end = endSpacing)) { BackArrow() }
        }
    }
}

@Composable
private fun BackArrow(modifier: Modifier = Modifier) {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.Undo,
        contentDescription = stringResource(R.string.week_go_to_current),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun CurrentWeekButtonPreview() {
    WeekDishTheme {
        Column {
            CurrentWeekButton(isCurrentWeek = false, onClick = {})
            CurrentWeekButton(isCurrentWeek = false, onClick = {}, showLabel = false)
        }
    }
}
