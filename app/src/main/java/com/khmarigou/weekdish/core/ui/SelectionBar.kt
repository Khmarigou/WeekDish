package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme

const val SELECTION_COUNT_TAG = "selection_count"

/**
 * Replaces the search bar while items are selected, like the action bar of a photo gallery.
 *
 * @param actions buttons of the screen, between "select all" and "delete".
 */
@Composable
fun SelectionBar(
    countText: String,
    allSelected: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.selection_close_cd)
            )
        }
        Text(
            text = countText,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .testTag(SELECTION_COUNT_TAG)
        )
        IconButton(onClick = onSelectAll, enabled = !allSelected) {
            Icon(
                imageVector = Icons.Outlined.SelectAll,
                contentDescription = stringResource(R.string.selection_select_all_cd)
            )
        }
        actions()
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.selection_delete_cd)
            )
        }
    }
}

/** Check mark of an item in selection mode: filled when [checked], an empty circle otherwise. */
@Composable
fun SelectionMark(checked: Boolean, modifier: Modifier = Modifier, onImage: Boolean = false) {
    Icon(
        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        // The item itself announces its selected state.
        contentDescription = null,
        tint = when {
            checked -> MaterialTheme.colorScheme.primary
            onImage -> Color.White
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
            .size(28.dp)
            .then(
                if (checked) Modifier.background(MaterialTheme.colorScheme.onPrimary, CircleShape) else Modifier
            )
    )
}

@Preview(showBackground = true)
@Composable
private fun SelectionBarPreview() {
    WeekDishTheme {
        SelectionBar(countText = "3", allSelected = false, onClose = {}, onSelectAll = {}, onDelete = {})
    }
}
