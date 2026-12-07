package com.khmarigou.weekdish.feature.recipes.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SoftTextField

/**
 * Servings, preparation and cooking times: on one line when everything fits, otherwise the servings come first
 * and the times below, so that neither the buttons nor the labels are squeezed, whatever the font size.
 */
@Composable
internal fun ServingsAndTimesSection(
    baseServings: Int,
    prepTimeText: String,
    cookTimeText: String,
    onIncrementServings: () -> Unit,
    onDecrementServings: () -> Unit,
    onPrepTimeChange: (String) -> Unit,
    onCookTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val servingsLabel = stringResource(R.string.recipe_edit_servings_label)
    val prepLabel = stringResource(R.string.recipe_edit_prep_minutes_label)
    val cookLabel = stringResource(R.string.recipe_edit_cook_minutes_label)

    val servingsWidth = textWidth(servingsLabel, MaterialTheme.typography.bodyMedium) +
        textWidth(WIDEST_SERVINGS, MaterialTheme.typography.titleMedium) +
        TOUCH_TARGET * 2 + SERVINGS_PADDING * 2 + LABEL_GAP
    val timeWidth = maxOf(
        textWidth(prepLabel, MaterialTheme.typography.bodyMedium),
        textWidth(cookLabel, MaterialTheme.typography.bodyMedium)
    ) + FIELD_PADDING * 2

    val servings = @Composable { itemModifier: Modifier ->
        ServingsStepper(servingsLabel, baseServings, onIncrementServings, onDecrementServings, itemModifier)
    }
    val prepTime = @Composable { itemModifier: Modifier ->
        MinutesField(prepTimeText, onPrepTimeChange, prepLabel, itemModifier)
    }
    val cookTime = @Composable { itemModifier: Modifier ->
        MinutesField(cookTimeText, onCookTimeChange, cookLabel, itemModifier)
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val timesWidth = timeWidth * 2 + SPACING
        if (servingsWidth + SPACING + timesWidth <= maxWidth) {
            Row(horizontalArrangement = Arrangement.spacedBy(SPACING), verticalAlignment = Alignment.CenterVertically) {
                // Shares follow the needs, so each block gets at least the width it was measured with.
                servings(Modifier.weight(servingsWidth.value))
                prepTime(Modifier.weight(timeWidth.value))
                cookTime(Modifier.weight(timeWidth.value))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(SPACING)) {
                servings(Modifier.fillMaxWidth())
                if (timesWidth <= this@BoxWithConstraints.maxWidth) {
                    Row(horizontalArrangement = Arrangement.spacedBy(SPACING)) {
                        prepTime(Modifier.weight(1f))
                        cookTime(Modifier.weight(1f))
                    }
                } else {
                    prepTime(Modifier.fillMaxWidth())
                    cookTime(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun ServingsStepper(
    label: String,
    servings: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SERVINGS_PADDING, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Measured last, thanks to its weight: the buttons always keep their size.
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDecrement, enabled = servings > 1) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.recipe_detail_decrease_servings_cd)
                )
            }
            Text(text = servings.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = onIncrement) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.recipe_detail_increase_servings_cd)
                )
            }
        }
    }
}

@Composable
private fun MinutesField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier) {
    SoftTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = label,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
    )
}

/** Rounded up by one dp, so that a text given exactly this width does not wrap. */
@Composable
private fun textWidth(text: String, style: TextStyle): Dp {
    val width = rememberTextMeasurer().measure(text, style).size.width
    return with(LocalDensity.current) { width.toDp() } + 1.dp
}

private const val WIDEST_SERVINGS = "50"
private val TOUCH_TARGET = 48.dp
private val SERVINGS_PADDING = 12.dp
private val LABEL_GAP = 8.dp
private val FIELD_PADDING = 16.dp
private val SPACING = 10.dp

@Preview(name = "Phone", showBackground = true, widthDp = 380)
@Preview(name = "Largest font", showBackground = true, widthDp = 380, fontScale = 2f)
@Preview(name = "Wide", showBackground = true, widthDp = 640)
@Composable
private fun ServingsAndTimesSectionPreview() {
    WeekDishTheme {
        ServingsAndTimesSection(
            baseServings = 12,
            prepTimeText = "",
            cookTimeText = "45",
            onIncrementServings = {},
            onDecrementServings = {},
            onPrepTimeChange = {},
            onCookTimeChange = {}
        )
    }
}
