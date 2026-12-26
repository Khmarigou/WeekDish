package com.khmarigou.weekdish.feature.shopping

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.RemoveShoppingCart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.core.ui.rememberRandomExample
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent
import com.khmarigou.weekdish.core.ui.CurrentWeekButton
import com.khmarigou.weekdish.core.ui.ListMotion
import com.khmarigou.weekdish.core.ui.ListSkeleton
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.WeekToolbar
import com.khmarigou.weekdish.core.ui.WeekToolbarAction
import com.khmarigou.weekdish.core.ui.weekSwipe
import com.khmarigou.weekdish.core.ui.formatIngredientMeasure
import com.khmarigou.weekdish.core.ui.unitLabel
import com.khmarigou.weekdish.core.units.MeasurementUnit
import java.time.LocalDate
import org.koin.androidx.compose.koinViewModel

/** Callbacks of the shopping screen, grouped to keep the stateless content previewable. */
data class ShoppingActions(
    val onPreviousWeek: () -> Unit = {},
    val onNextWeek: () -> Unit = {},
    val onDateSelected: (LocalDate) -> Unit = {},
    val onGoToCurrentWeek: () -> Unit = {},
    val onToggleRow: (ShoppingRowUi) -> Unit = {},
    val onRemoveRow: (ShoppingRowUi) -> Unit = {},
    val onUndoRemove: () -> Unit = {},
    val onNewItemTextChange: (String) -> Unit = {},
    val onAddManualItem: () -> Unit = {},
    val onStorePurchases: () -> Unit = {},
    val onMessageShown: () -> Unit = {}
)

@Composable
fun ShoppingScreen(
    modifier: Modifier = Modifier,
    viewModel: ShoppingViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel) {
        ShoppingActions(
            onPreviousWeek = viewModel::onPreviousWeek,
            onNextWeek = viewModel::onNextWeek,
            onDateSelected = viewModel::onDateSelected,
            onGoToCurrentWeek = viewModel::onGoToCurrentWeek,
            onToggleRow = viewModel::onToggleRow,
            onRemoveRow = viewModel::onRemoveRow,
            onUndoRemove = viewModel::onUndoRemove,
            onNewItemTextChange = viewModel::onNewItemTextChange,
            onAddManualItem = viewModel::onAddManualItem,
            onStorePurchases = viewModel::onStorePurchases,
            onMessageShown = viewModel::onMessageShown
        )
    }
    ShoppingScreenContent(uiState = uiState, actions = actions, modifier = modifier)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ShoppingScreenContent(
    uiState: ShoppingUiState,
    actions: ShoppingActions,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = when (val message = uiState.message) {
        is ShoppingMessage.Stored -> pluralStringResource(R.plurals.shopping_message_stored, message.count, message.count)
        is ShoppingMessage.Cleared -> pluralStringResource(R.plurals.shopping_message_cleared, message.count, message.count)
        ShoppingMessage.Error -> stringResource(R.string.shopping_message_error)
        is ShoppingMessage.Removed -> stringResource(R.string.shopping_message_removed, message.name)
        null -> null
    }
    val undoLabel = stringResource(R.string.shopping_undo)
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            val canUndo = uiState.message is ShoppingMessage.Removed
            val result = snackbarHostState.showSnackbar(
                message = messageText,
                actionLabel = if (canUndo) undoLabel else null,
                duration = SnackbarDuration.Short
            )
            if (canUndo && result == SnackbarResult.ActionPerformed) actions.onUndoRemove()
            actions.onMessageShown()
        }
    }

    val toolbarScrollBehavior = FloatingToolbarDefaults.exitAlwaysScrollBehavior(
        exitDirection = FloatingToolbarExitDirection.Bottom
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(toolbarScrollBehavior)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CurrentWeekButton(
                    isCurrentWeek = uiState.isCurrentWeek,
                    onClick = actions.onGoToCurrentWeek,
                    showLabel = false,
                    endSpacing = 8.dp
                )
                SoftTextField(
                    value = uiState.newItemText,
                    onValueChange = actions.onNewItemTextChange,
                    placeholder = stringResource(R.string.shopping_add_placeholder, rememberRandomExample(R.array.examples_ingredient_lines)),
                    singleLine = true,
                    shape = CircleShape,
                    trailingIcon = {
                        if (uiState.newItemText.isNotBlank()) {
                            IconButton(onClick = actions.onAddManualItem) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.shopping_add_cd)
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { actions.onAddManualItem() }),
                    modifier = Modifier.weight(1f)
                )
            }

            val content = when {
                uiState.isLoading -> ShoppingContent.LOADING
                uiState.rows.isNotEmpty() -> ShoppingContent.LIST
                // "Everything in stock" would be wrong when the user removed the lines themselves.
                uiState.hasRemovedNeeds -> ShoppingContent.ALL_REMOVED
                uiState.hasPlannedMeals -> ShoppingContent.ALL_IN_STOCK
                else -> ShoppingContent.NO_MEALS
            }
            AnimatedContent(
                targetState = content,
                transitionSpec = { ListMotion.sequencedFade },
                label = "shoppingContent",
                modifier = Modifier
                    .weight(1f)
                    .weekSwipe(uiState.weekStart, actions.onPreviousWeek, actions.onNextWeek)
            ) { target ->
                when (target) {
                    ShoppingContent.LOADING -> ListSkeleton(
                        leadingSize = 22.dp,
                        leadingShape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp)
                    )
                    ShoppingContent.LIST -> LazyColumn(
                        state = rememberStableListState(rows = uiState.rows, resetKey = uiState.weekStart),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(SHOPPING_LIST_TAG),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 104.dp)
                    ) {
                        items(uiState.rows, key = { it.id }) { row ->
                            ShoppingRow(
                                row = row,
                                onToggle = { actions.onToggleRow(row) },
                                onDelete = { actions.onRemoveRow(row) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ListMotion.fade(),
                                    placementSpec = ListMotion.placement(),
                                    fadeOutSpec = ListMotion.fade()
                                )
                            )
                        }
                    }
                    ShoppingContent.ALL_IN_STOCK -> EmptyTabContent(
                        icon = Icons.Rounded.Inventory2,
                        title = stringResource(R.string.shopping_all_in_stock_title),
                        subtitle = stringResource(R.string.shopping_all_in_stock_subtitle),
                        modifier = Modifier.fillMaxSize()
                    )
                    ShoppingContent.ALL_REMOVED -> EmptyTabContent(
                        icon = Icons.Outlined.ShoppingCart,
                        title = stringResource(R.string.shopping_all_removed_title),
                        subtitle = stringResource(R.string.shopping_all_removed_subtitle),
                        modifier = Modifier.fillMaxSize()
                    )
                    ShoppingContent.NO_MEALS -> EmptyTabContent(
                        icon = Icons.Outlined.ShoppingCart,
                        title = stringResource(R.string.shopping_no_meals_title),
                        subtitle = stringResource(
                            if (uiState.usesPlanner) R.string.shopping_no_meals_subtitle else R.string.shopping_manual_empty_subtitle
                        ),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        WeekToolbar(
            weekStart = uiState.weekStart,
            isCurrentWeek = uiState.isCurrentWeek,
            today = uiState.today,
            onPreviousWeek = actions.onPreviousWeek,
            onNextWeek = actions.onNextWeek,
            onDateSelected = actions.onDateSelected,
            action = if (uiState.checkedCount > 0) {
                WeekToolbarAction(
                    icon = if (uiState.usesPantry) Icons.Rounded.Inventory2 else Icons.Rounded.RemoveShoppingCart,
                    contentDescription = stringResource(
                        if (uiState.usesPantry) R.string.shopping_store_purchases else R.string.shopping_clear_checked,
                        uiState.checkedCount
                    ),
                    onClick = { if (!uiState.isStoring) actions.onStorePurchases() },
                    badgeCount = uiState.checkedCount
                )
            } else {
                null
            },
            scrollBehavior = toolbarScrollBehavior,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = FloatingToolbarDefaults.ScreenOffset)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp, start = 16.dp, end = 16.dp)
        )
    }
}

private enum class ShoppingContent { LOADING, LIST, ALL_IN_STOCK, ALL_REMOVED, NO_MEALS }

const val SHOPPING_LIST_TAG = "shopping_list"

private class ListSnapshot(var rows: List<ShoppingRowUi>? = null, var resetKey: Any? = null)

/**
 * Keeps the viewport still when the rows change, e.g. a checked line moving to the bottom.
 * By default a LazyColumn follows the key of its first visible item, so checking the top line
 * would scroll the list down with it. Changing [resetKey] (the week) goes back to the top.
 */
@Composable
private fun rememberStableListState(rows: List<ShoppingRowUi>, resetKey: Any): LazyListState {
    val listState = rememberLazyListState()
    val previous = remember { ListSnapshot() }
    if (previous.rows !== rows) {
        if (previous.rows != null) {
            // requestScrollToItem only applies to the next remeasure, which also applies these rows.
            if (previous.resetKey == resetKey) {
                val (index, offset) = Snapshot.withoutReadObservation {
                    listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                }
                listState.requestScrollToItem(index, offset)
            } else {
                listState.requestScrollToItem(0)
            }
        }
        previous.rows = rows
        previous.resetKey = resetKey
    }
    return listState
}

@Composable
private fun ShoppingRow(
    row: ShoppingRowUi,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val measure = formatIngredientMeasure(
        quantity = row.quantity,
        unit = row.unit,
        unitLabel = unitLabel(row.unit, row.quantity)
    )
    val contentAlpha = if (row.checked) 0.5f else 1f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = row.checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = row.checked, onCheckedChange = null, modifier = Modifier.padding(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .alpha(contentAlpha)
        ) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (row.checked) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (row.recipeTitles.isNotEmpty()) {
                Text(
                    text = row.recipeTitles.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (measure.isNotEmpty()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = measure,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.alpha(contentAlpha)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.shopping_delete_cd, row.name)
            )
        }
    }
}

private val previewWeek: LocalDate = LocalDate.of(2026, 11, 30)

@Preview(showBackground = true)
@Composable
private fun ShoppingScreenPreview() {
    WeekDishTheme {
        ShoppingScreenContent(
            uiState = ShoppingUiState(
                isLoading = false,
                weekStart = previewWeek,
                today = previewWeek,
                hasPlannedMeals = true,
                rows = listOf(
                    ShoppingRowUi(
                        "farine|MASS",
                        "Farine",
                        1.2,
                        MeasurementUnit.KILOGRAM,
                        checked = false,
                        recipeTitles = listOf("Crêpes", "Gâteau au yaourt")
                    ),
                    ShoppingRowUi("oeufs|PIECE", "Œufs", 6.0, MeasurementUnit.PIECE, checked = false),
                    ShoppingRowUi("manual-1", "Éponges", 2.0, MeasurementUnit.PIECE, checked = false, manualItemId = 1L),
                    ShoppingRowUi("lait|VOLUME", "Lait", 1.0, MeasurementUnit.LITER, checked = true)
                )
            ),
            actions = ShoppingActions()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ShoppingWithoutPlannerAndPantryPreview() {
    WeekDishTheme {
        ShoppingScreenContent(
            uiState = ShoppingUiState(
                isLoading = false,
                weekStart = previewWeek,
                today = previewWeek,
                usesPlanner = false,
                usesPantry = false,
                rows = listOf(
                    ShoppingRowUi("manual-1", "Éponges", 2.0, MeasurementUnit.PIECE, checked = false, manualItemId = 1L),
                    ShoppingRowUi("manual-2", "Lait", 1.0, MeasurementUnit.LITER, checked = true, manualItemId = 2L)
                )
            ),
            actions = ShoppingActions()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ShoppingEmptyPreview() {
    WeekDishTheme {
        ShoppingScreenContent(
            uiState = ShoppingUiState(isLoading = false, weekStart = previewWeek, today = previewWeek),
            actions = ShoppingActions()
        )
    }
}
