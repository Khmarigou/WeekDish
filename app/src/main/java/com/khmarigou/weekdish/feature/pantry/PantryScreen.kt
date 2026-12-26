package com.khmarigou.weekdish.feature.pantry

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxHeight
import com.khmarigou.weekdish.core.ui.rememberRandomExample
import com.khmarigou.weekdish.core.ui.isExpandedWindow
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent
import com.khmarigou.weekdish.core.ui.ListMotion
import com.khmarigou.weekdish.core.ui.ListSkeleton
import com.khmarigou.weekdish.core.ui.SelectionBar
import com.khmarigou.weekdish.core.ui.SelectionMark
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.dragSelect
import com.khmarigou.weekdish.core.ui.rememberDragSelectState
import com.khmarigou.weekdish.core.ui.selectOnLongClick
import com.khmarigou.weekdish.core.ui.formatFullDate
import com.khmarigou.weekdish.core.ui.formatIngredientMeasure
import com.khmarigou.weekdish.core.ui.isWrittenOut
import com.khmarigou.weekdish.core.ui.unitLabel
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.koin.androidx.compose.koinViewModel

@Composable
fun PantryScreen(
    modifier: Modifier = Modifier,
    viewModel: PantryViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PantryScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onAddClick = viewModel::onAddClick,
        onItemClick = viewModel::onItemClick,
        onEditorTextChange = viewModel::onEditorTextChange,
        onExpiryDateChange = viewModel::onExpiryDateChange,
        onDismissEditor = viewModel::onDismissEditor,
        onSave = viewModel::onSave,
        onDelete = viewModel::onDelete,
        modifier = modifier,
        onAddQuantityTextChange = viewModel::onAddQuantityTextChange,
        onAddQuantity = viewModel::onAddQuantity,
        onAddToShoppingList = viewModel::onAddToShoppingList,
        onMessageShown = viewModel::onMessageShown,
        onToggleShoppingForm = viewModel::onToggleShoppingForm,
        onShoppingQuantityTextChange = viewModel::onShoppingQuantityTextChange,
        onSelectionChange = viewModel::onSelectionChange,
        onToggleSelection = viewModel::onToggleSelection,
        onSelectAll = viewModel::onSelectAll,
        onClearSelection = viewModel::onClearSelection,
        onAddSelectionToShoppingList = viewModel::onAddSelectionToShoppingList,
        onDeleteSelection = viewModel::onDeleteSelection,
        onUndoDelete = viewModel::onUndoDelete,
        isTwoPane = isExpandedWindow()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryScreenContent(
    uiState: PantryUiState,
    onSearchQueryChange: (String) -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (PantryItem) -> Unit,
    onEditorTextChange: (String) -> Unit,
    onExpiryDateChange: (LocalDate?) -> Unit,
    onDismissEditor: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onAddQuantityTextChange: (String) -> Unit = {},
    onAddQuantity: () -> Unit = {},
    onAddToShoppingList: () -> Unit = {},
    onMessageShown: () -> Unit = {},
    onToggleShoppingForm: () -> Unit = {},
    onShoppingQuantityTextChange: (String) -> Unit = {},
    onSelectionChange: (Set<Long>) -> Unit = {},
    onToggleSelection: (Long) -> Unit = {},
    onSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onAddSelectionToShoppingList: () -> Unit = {},
    onDeleteSelection: () -> Unit = {},
    onUndoDelete: (List<PantryItem>) -> Unit = {},
    /** Wide screens: the editor sits in a pane next to the list instead of a bottom sheet. */
    isTwoPane: Boolean = false
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = when (val message = uiState.message) {
        is PantryMessage.QuantityAdded -> stringResource(R.string.pantry_message_quantity_added, message.name, message.total)
        is PantryMessage.AddedToShopping -> if (message.quantity.isEmpty()) {
            stringResource(R.string.pantry_message_added_to_shopping, message.name)
        } else {
            stringResource(R.string.pantry_message_added_to_shopping_quantity, message.name, message.quantity)
        }
        is PantryMessage.SelectionAddedToShopping -> selectionAddedText(message)
        is PantryMessage.SelectionDeleted ->
            pluralStringResource(R.plurals.pantry_selection_deleted, message.items.size, message.items.size)
        PantryMessage.Error -> stringResource(R.string.pantry_selection_error)
        null -> null
    }
    val undoLabel = stringResource(R.string.pantry_selection_undo)
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            val deleted = uiState.message as? PantryMessage.SelectionDeleted
            val result = snackbarHostState.showSnackbar(
                message = messageText,
                actionLabel = if (deleted != null) undoLabel else null,
                // Deleting does not ask first: leave time to notice a mistake.
                duration = if (deleted != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            onMessageShown()
            if (deleted != null && result == SnackbarResult.ActionPerformed) onUndoDelete(deleted.items)
        }
    }
    BackHandler(enabled = uiState.isSelectionMode, onBack = onClearSelection)

    val editor = uiState.editor
    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (uiState.isSelectionMode) {
                    val selectedCount = uiState.selectedItemIds.size
                    SelectionBar(
                        countText = pluralStringResource(R.plurals.pantry_selection_count, selectedCount, selectedCount),
                        allSelected = selectedCount == uiState.items.size,
                        onClose = onClearSelection,
                        onSelectAll = onSelectAll,
                        onDelete = onDeleteSelection,
                        // As tall as the search field, so the list does not move under the finger.
                        modifier = Modifier
                            .padding(start = 4.dp, end = 4.dp, top = 10.dp)
                            .heightIn(min = 56.dp)
                    ) {
                        IconButton(onClick = onAddSelectionToShoppingList) {
                            Icon(
                                imageVector = Icons.Outlined.AddShoppingCart,
                                contentDescription = stringResource(R.string.pantry_add_to_shopping)
                            )
                        }
                    }
                } else if (uiState.hasAnyItems || uiState.searchQuery.isNotEmpty()) {
                    PantrySearchField(
                        query = uiState.searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    )
                }
                val content = when {
                    uiState.isLoading -> PantryContent.LOADING
                    !uiState.hasAnyItems -> PantryContent.EMPTY
                    uiState.items.isEmpty() -> PantryContent.NO_RESULTS
                    else -> PantryContent.LIST
                }
                AnimatedContent(
                    targetState = content,
                    transitionSpec = { ListMotion.sequencedFade },
                    label = "pantryContent"
                ) { target ->
                    when (target) {
                        PantryContent.LOADING -> ListSkeleton(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp)
                        )
                        PantryContent.EMPTY -> EmptyTabContent(
                            icon = Icons.Outlined.Kitchen,
                            title = stringResource(R.string.pantry_empty_title),
                            subtitle = stringResource(R.string.pantry_empty_subtitle)
                        )
                        PantryContent.NO_RESULTS -> EmptyTabContent(
                            icon = Icons.Outlined.SearchOff,
                            title = stringResource(R.string.pantry_search_empty_title),
                            subtitle = stringResource(R.string.pantry_search_empty_subtitle)
                        )
                        PantryContent.LIST -> {
                            val listState = rememberLazyListState()
                            val dragSelectState = rememberDragSelectState(
                                listState = listState,
                                orderedIds = uiState.items.map { it.id },
                                selectedIds = uiState.selectedItemIds,
                                onSelectionChange = onSelectionChange
                            )
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .dragSelect(dragSelectState),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.items, key = { it.id }) { item ->
                                    PantryItemRow(
                                        item = item,
                                        selected = isTwoPane && item.id == editor?.editingItemId,
                                        checked = if (uiState.isSelectionMode) item.id in uiState.selectedItemIds else null,
                                        onClick = {
                                            if (uiState.isSelectionMode) onToggleSelection(item.id) else onItemClick(item)
                                        },
                                        onSelect = { onSelectionChange(uiState.selectedItemIds + item.id) },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = ListMotion.fade(),
                                            placementSpec = ListMotion.placement(),
                                            fadeOutSpec = ListMotion.fade()
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!uiState.isSelectionMode) {
                FloatingActionButton(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.pantry_add_cd)
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
            )
        }
        if (isTwoPane) {
            PantryEditorPane(
                editor = editor,
                onDismiss = onDismissEditor,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(top = 10.dp, end = 16.dp, bottom = 16.dp)
            ) { current ->
                PantryEditorContent(
                    editor = current,
                    onTextChange = onEditorTextChange,
                    onExpiryDateChange = onExpiryDateChange,
                    onSave = onSave,
                    onDelete = onDelete,
                    onAddQuantityTextChange = onAddQuantityTextChange,
                    onAddQuantity = onAddQuantity,
                    onAddToShoppingList = onAddToShoppingList,
                    onToggleShoppingForm = onToggleShoppingForm,
                    onShoppingQuantityTextChange = onShoppingQuantityTextChange,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .imePadding()
                )
            }
        }
    }

    if (editor != null && !isTwoPane) {
        ModalBottomSheet(
            onDismissRequest = onDismissEditor,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            PantryEditorContent(
                editor = editor,
                onTextChange = onEditorTextChange,
                onExpiryDateChange = onExpiryDateChange,
                onSave = onSave,
                onDelete = onDelete,
                onAddQuantityTextChange = onAddQuantityTextChange,
                onAddQuantity = onAddQuantity,
                onAddToShoppingList = onAddToShoppingList,
                onToggleShoppingForm = onToggleShoppingForm,
                onShoppingQuantityTextChange = onShoppingQuantityTextChange,
                modifier = Modifier.imePadding()
            )
        }
    }
}

@Composable
private fun selectionAddedText(message: PantryMessage.SelectionAddedToShopping): String {
    val (added, alreadyListed) = message
    return when {
        added == 0 -> pluralStringResource(R.plurals.pantry_selection_already_listed, alreadyListed, alreadyListed)
        alreadyListed == 0 -> pluralStringResource(R.plurals.pantry_selection_added, added, added)
        else -> pluralStringResource(R.plurals.pantry_selection_added_partly, added, added, alreadyListed)
    }
}

private enum class PantryContent { LOADING, EMPTY, NO_RESULTS, LIST }

const val PANTRY_EDITOR_PANE_TAG = "pantry_editor_pane"

/** Editor pane next to the list on wide screens; shows a hint until a product is chosen or added. */
@Composable
private fun PantryEditorPane(
    editor: PantryEditorState?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PantryEditorState) -> Unit
) {
    BackHandler(enabled = editor != null, onBack = onDismiss)
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.testTag(PANTRY_EDITOR_PANE_TAG)
    ) {
        // Keyed by item: another product fades in, while typing updates the editor in place.
        AnimatedContent(
            targetState = editor,
            contentKey = { it?.editingItemId ?: if (it == null) PANE_EMPTY_KEY else PANE_NEW_ITEM_KEY },
            transitionSpec = { ListMotion.sequencedFade },
            label = "pantryEditorPane"
        ) { current ->
            if (current == null) {
                EmptyTabContent(
                    icon = Icons.Outlined.Kitchen,
                    title = stringResource(R.string.pantry_pane_empty_title),
                    subtitle = stringResource(R.string.pantry_pane_empty_subtitle),
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    content(current)
                    IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd)) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.pantry_pane_close_cd)
                        )
                    }
                }
            }
        }
    }
}

private const val PANE_EMPTY_KEY = -1L
private const val PANE_NEW_ITEM_KEY = -2L

@Composable
private fun PantrySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    SoftTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = stringResource(R.string.pantry_search_placeholder),
        leadingIcon = {
            Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = stringResource(R.string.pantry_search_clear_cd)
                    )
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = CircleShape,
        modifier = modifier
    )
}

/**
 * @param selected product open in the editor pane next to the list.
 * @param checked state in selection mode; null outside of it.
 */
@Composable
private fun PantryItemRow(
    item: PantryItem,
    onClick: () -> Unit,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    checked: Boolean? = null
) {
    val highlighted = checked ?: selected
    val measure = formatIngredientMeasure(
        quantity = item.quantity,
        unit = item.unit,
        unitLabel = unitLabel(item.unit, item.quantity)
    )
    Surface(
        selected = highlighted,
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectOnLongClick(stringResource(R.string.selection_long_click_label), onSelect)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (checked != null) {
                SelectionMark(checked = checked)
                Spacer(modifier = Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.ingredient.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                item.expiryDate?.let { date ->
                    Text(
                        text = stringResource(R.string.pantry_expiry_value, date.formatFullDate()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (measure.isNotEmpty()) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = measure,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Adds an amount to the stored quantity in one tap, instead of creating a second item. */
@Composable
private fun AddQuantityRow(
    text: String,
    error: AddQuantityError?,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(R.string.pantry_add_quantity_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = stringResource(R.string.pantry_add_quantity_placeholder, rememberRandomExample(R.array.examples_quantities)),
                singleLine = true,
                isError = error != null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            FilledTonalButton(
                onClick = onAdd,
                enabled = enabled && text.isNotBlank(),
                shape = CircleShape
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.pantry_add_quantity_button))
            }
        }
        if (error != null) {
            Text(
                text = stringResource(
                    when (error) {
                        AddQuantityError.INVALID -> R.string.pantry_add_quantity_invalid
                        AddQuantityError.INCOMPATIBLE_UNIT -> R.string.pantry_add_quantity_incompatible
                    }
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** Optional amount to buy, then the product goes on this week's shopping list. */
@Composable
private fun ShoppingQuantityRow(
    text: String,
    showError: Boolean,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
    onAdd: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SoftTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = stringResource(R.string.pantry_shopping_quantity_placeholder),
                singleLine = true,
                isError = showError,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onAdd() }),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            FilledTonalButton(onClick = onAdd, enabled = enabled, shape = CircleShape) {
                Text(stringResource(R.string.pantry_shopping_add_button))
            }
        }
        if (showError) {
            Text(
                text = stringResource(R.string.pantry_add_quantity_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantryEditorContent(
    editor: PantryEditorState,
    onTextChange: (String) -> Unit,
    onExpiryDateChange: (LocalDate?) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onAddQuantityTextChange: (String) -> Unit = {},
    onAddQuantity: () -> Unit = {},
    onAddToShoppingList: () -> Unit = {},
    onToggleShoppingForm: () -> Unit = {},
    onShoppingQuantityTextChange: (String) -> Unit = {}
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val nameFocusRequester = remember { FocusRequester() }
    // A new product is typed right away; when editing, the keyboard would hide the quick actions.
    if (!editor.isEditing) {
        LaunchedEffect(Unit) { nameFocusRequester.requestFocus() }
    }

    // Scrollable: with the quick actions, the sheet can exceed a small screen or one with the keyboard open.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(
                if (editor.isEditing) R.string.pantry_editor_title_edit else R.string.pantry_editor_title_add
            ),
            style = MaterialTheme.typography.titleLarge
        )

        // A label and a stronger background: on the sheet, the default field looked like plain text.
        Text(
            text = stringResource(R.string.pantry_editor_field_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        SoftTextField(
            value = editor.text,
            onValueChange = onTextChange,
            placeholder = stringResource(R.string.pantry_editor_placeholder, rememberRandomExample(R.array.examples_ingredient_lines)),
            singleLine = true,
            isError = editor.showEmptyError,
            supportingText = editorSupportingText(editor),
            trailingIcon = {
                Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
            },
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onSave() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(nameFocusRequester)
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            val expiryDate = editor.expiryDate
            AssistChip(
                onClick = { showDatePicker = true },
                label = {
                    Text(
                        if (expiryDate != null) {
                            stringResource(R.string.pantry_expiry_value, expiryDate.formatFullDate())
                        } else {
                            stringResource(R.string.pantry_expiry_add)
                        }
                    )
                },
                leadingIcon = { Icon(imageVector = Icons.Outlined.Event, contentDescription = null) },
                shape = CircleShape
            )
            if (expiryDate != null) {
                IconButton(onClick = { onExpiryDateChange(null) }) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = stringResource(R.string.pantry_expiry_clear_cd)
                    )
                }
            }
        }

        if (editor.isEditing) {
            AddQuantityRow(
                text = editor.addQuantityText,
                error = editor.addQuantityError,
                enabled = !editor.isSaving,
                onTextChange = onAddQuantityTextChange,
                onAdd = onAddQuantity
            )
            OutlinedButton(
                onClick = onToggleShoppingForm,
                enabled = !editor.isSaving,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddShoppingCart,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.pantry_add_to_shopping))
            }
            AnimatedVisibility(visible = editor.showShoppingForm) {
                ShoppingQuantityRow(
                    text = editor.shoppingQuantityText,
                    showError = editor.showShoppingQuantityError,
                    enabled = !editor.isSaving,
                    onTextChange = onShoppingQuantityTextChange,
                    onAdd = onAddToShoppingList
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editor.isEditing) {
                TextButton(onClick = onDelete, enabled = !editor.isSaving) {
                    Text(
                        text = stringResource(R.string.pantry_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }
            Button(onClick = onSave, enabled = !editor.isSaving, shape = CircleShape) {
                Text(stringResource(R.string.pantry_save))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (editor.expiryDate ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            // The Material date picker reports the selected day as UTC midnight.
                            onExpiryDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    }
                ) { Text(stringResource(R.string.pantry_date_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.pantry_date_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun editorSupportingText(editor: PantryEditorState): (@Composable () -> Unit)? {
    val message = when {
        editor.showSaveError -> stringResource(R.string.pantry_editor_save_error)
        editor.showEmptyError -> stringResource(R.string.pantry_editor_empty_error)
        else -> editor.preview?.let { parsed ->
            val measure = formatIngredientMeasure(
                quantity = parsed.quantity,
                unit = parsed.unit,
                unitLabel = unitLabel(parsed.unit, parsed.quantity)
            )
            when {
                measure.isEmpty() -> parsed.name
                parsed.unit.isWrittenOut() -> "$measure · ${parsed.name}"
                else -> "$measure ${parsed.name}"
            }
        }
    } ?: return null
    return { Text(message) }
}

private val previewItems = listOf(
    PantryItem(
        id = 1L,
        ingredient = Ingredient(name = "Farine"),
        quantity = 1.2,
        unit = MeasurementUnit.KILOGRAM
    ),
    PantryItem(
        id = 2L,
        ingredient = Ingredient(name = "Lait demi-écrémé"),
        quantity = 1.0,
        unit = MeasurementUnit.LITER,
        expiryDate = LocalDate.of(2026, 12, 12)
    ),
    PantryItem(
        id = 3L,
        ingredient = Ingredient(name = "Sel"),
        quantity = null,
        unit = MeasurementUnit.NONE
    )
)

@Preview(showBackground = true)
@Composable
private fun PantryScreenPreview() {
    WeekDishTheme {
        PantryScreenContent(
            uiState = PantryUiState(isLoading = false, items = previewItems, hasAnyItems = true),
            onSearchQueryChange = {},
            onAddClick = {},
            onItemClick = {},
            onEditorTextChange = {},
            onExpiryDateChange = {},
            onDismissEditor = {},
            onSave = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PantrySelectionPreview() {
    WeekDishTheme {
        PantryScreenContent(
            uiState = PantryUiState(
                isLoading = false,
                items = previewItems,
                hasAnyItems = true,
                selectedItemIds = setOf(1L, 2L)
            ),
            onSearchQueryChange = {},
            onAddClick = {},
            onItemClick = {},
            onEditorTextChange = {},
            onExpiryDateChange = {},
            onDismissEditor = {},
            onSave = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PantryEmptyPreview() {
    WeekDishTheme {
        PantryScreenContent(
            uiState = PantryUiState(isLoading = false),
            onSearchQueryChange = {},
            onAddClick = {},
            onItemClick = {},
            onEditorTextChange = {},
            onExpiryDateChange = {},
            onDismissEditor = {},
            onSave = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PantryNoResultsPreview() {
    WeekDishTheme {
        PantryScreenContent(
            uiState = PantryUiState(isLoading = false, hasAnyItems = true, searchQuery = "chocolat"),
            onSearchQueryChange = {},
            onAddClick = {},
            onItemClick = {},
            onEditorTextChange = {},
            onExpiryDateChange = {},
            onDismissEditor = {},
            onSave = {},
            onDelete = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PantryEditorPreview() {
    val text = "500 g de farine"
    WeekDishTheme {
        PantryEditorContent(
            editor = PantryEditorState(
                editingItemId = 1L,
                addQuantityText = "250 g",
                text = text,
                expiryDate = LocalDate.of(2026, 12, 12),
                preview = IngredientParser.parseLine(text)
            ),
            onTextChange = {},
            onExpiryDateChange = {},
            onSave = {},
            onDelete = {}
        )
    }
}
