package com.khmarigou.weekdish.feature.recipes.edit

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.CollapsibleChipRow
import com.khmarigou.weekdish.domain.tags.TagList

data class RecipeTagActions(
    val onToggle: (String) -> Unit = {},
    val onNewClick: () -> Unit = {},
    val onNewInputChange: (String) -> Unit = {},
    val onAddNew: () -> Unit = {},
    val onDismissNew: () -> Unit = {},
    val onManage: () -> Unit = {}
)

/** Tags of the recipe on two lines at most, the others behind "See all". */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecipeTagsSection(
    tagChoices: List<String>,
    selectedTags: List<String>,
    actions: RecipeTagActions,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.recipe_edit_tags_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = actions.onManage) { Text(stringResource(R.string.recipe_edit_manage_tags)) }
        }
        CollapsibleChipRow(
            expanded = expanded,
            toggle = {
                AssistChip(
                    onClick = { expanded = !expanded },
                    label = {
                        Text(
                            stringResource(
                                if (expanded) R.string.recipe_edit_tags_see_less else R.string.recipe_edit_tags_see_all
                            )
                        )
                    },
                    shape = CircleShape
                )
            },
            trailing = {
                AssistChip(
                    onClick = actions.onNewClick,
                    label = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.tags_add_placeholder),
                            modifier = Modifier.size(AssistChipDefaults.IconSize)
                        )
                    },
                    shape = CircleShape
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec())
        ) {
            tagChoices.forEach { tag ->
                key(tag) {
                    FilterChip(
                        selected = TagList.contains(selectedTags, tag),
                        onClick = { actions.onToggle(tag) },
                        label = { Text(text = tag, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        shape = CircleShape
                    )
                }
            }
        }
    }
}

private val previewTags = listOf(
    "Rapide", "Dessert", "Apéro", "Économique", "Fête", "Healthy", "Hiver", "Plat unique", "Réconfortant", "Végétarien"
)

@Preview(name = "Collapsed", showBackground = true, widthDp = 360)
@Preview(name = "Large font", showBackground = true, widthDp = 360, fontScale = 2f)
@Composable
private fun RecipeTagsSectionPreview() {
    WeekDishTheme {
        RecipeTagsSection(
            tagChoices = previewTags,
            selectedTags = listOf("Rapide", "Dessert"),
            actions = RecipeTagActions()
        )
    }
}

@Preview(name = "Expanded", showBackground = true, widthDp = 360)
@Composable
private fun RecipeTagsSectionExpandedPreview() {
    WeekDishTheme {
        RecipeTagsSection(
            tagChoices = previewTags,
            selectedTags = listOf("Rapide", "Dessert"),
            actions = RecipeTagActions(),
            initiallyExpanded = true
        )
    }
}
