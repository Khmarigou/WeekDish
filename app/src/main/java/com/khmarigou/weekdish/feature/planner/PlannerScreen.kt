package com.khmarigou.weekdish.feature.planner

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarExitDirection
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.FrauncesFamily
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.CurrentWeekButton
import com.khmarigou.weekdish.core.ui.ListMotion
import com.khmarigou.weekdish.core.ui.RecipeVisualBackground
import com.khmarigou.weekdish.core.ui.SkeletonBlock
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.WeekCalendarSheet
import com.khmarigou.weekdish.core.ui.WeekToolbar
import com.khmarigou.weekdish.core.ui.WeekToolbarAction
import com.khmarigou.weekdish.core.ui.formatDayMonth
import com.khmarigou.weekdish.core.ui.weekSwipe
import com.khmarigou.weekdish.core.ui.recipeTitleScrimBrush
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.planner.CopyWeekMode
import java.time.DayOfWeek
import java.time.LocalDate
import org.koin.androidx.compose.koinViewModel

/** Callbacks of the planner screen, grouped to keep the stateless content previewable. */
data class PlannerActions(
    val onPreviousWeek: () -> Unit = {},
    val onNextWeek: () -> Unit = {},
    val onDateSelected: (LocalDate) -> Unit = {},
    val onGoToCurrentWeek: () -> Unit = {},
    val onOpenWeekCopy: () -> Unit = {},
    val onDismissWeekCopyCalendar: () -> Unit = {},
    val onWeekCopyTargetSelected: (LocalDate) -> Unit = {},
    val onWeekCopyModeChosen: (CopyWeekMode) -> Unit = {},
    val onDismissWeekCopyConflict: () -> Unit = {},
    val onIncrementServings: () -> Unit = {},
    val onDecrementServings: () -> Unit = {},
    val onOpenGenerator: () -> Unit = {},
    val onDismissGenerator: () -> Unit = {},
    val onToggleGeneratorSlot: (MealSlot) -> Unit = {},
    val onSelectAllSlots: () -> Unit = {},
    val onSelectMealTypeSlots: (MealType) -> Unit = {},
    val onToggleGeneratorTag: (String) -> Unit = {},
    val onToggleExcludedTag: (String) -> Unit = {},
    val onMaxTotalMinutesChange: (Int?) -> Unit = {},
    val onGenerate: () -> Unit = {},
    val onMealClick: (PlannedMeal) -> Unit = {},
    val onDismissMealSheet: () -> Unit = {},
    val onToggleLock: (PlannedMeal) -> Unit = {},
    val onRemoveMeal: (PlannedMeal) -> Unit = {},
    val onOpenRecipe: (PlannedMeal) -> Unit = {},
    val onReplaceRandomly: (PlannedMeal) -> Unit = {},
    val onIncrementMealServings: (PlannedMeal) -> Unit = {},
    val onDecrementMealServings: (PlannedMeal) -> Unit = {},
    val onEmptySlotClick: (MealSlot) -> Unit = {},
    val onChooseOtherRecipe: (PlannedMeal) -> Unit = {},
    val onPickerQueryChange: (String) -> Unit = {},
    val onDismissPicker: () -> Unit = {},
    val onRecipePicked: (Long) -> Unit = {},
    val onMessageShown: () -> Unit = {}
)

@Composable
fun PlannerScreen(
    modifier: Modifier = Modifier,
    onOpenRecipe: (recipeId: Long, servings: Int) -> Unit = { _, _ -> },
    viewModel: PlannerViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnOpenRecipe by rememberUpdatedState(onOpenRecipe)
    val actions = remember(viewModel) {
        PlannerActions(
            onOpenRecipe = { meal ->
                val servings = viewModel.uiState.value.servingsFor(meal)
                viewModel.onDismissMealSheet()
                currentOnOpenRecipe(meal.recipeId, servings)
            },
            onReplaceRandomly = viewModel::onReplaceRandomly,
            onIncrementMealServings = viewModel::onIncrementMealServings,
            onDecrementMealServings = viewModel::onDecrementMealServings,
            onPreviousWeek = viewModel::onPreviousWeek,
            onNextWeek = viewModel::onNextWeek,
            onDateSelected = viewModel::onDateSelected,
            onGoToCurrentWeek = viewModel::onGoToCurrentWeek,
            onOpenWeekCopy = viewModel::onOpenWeekCopy,
            onDismissWeekCopyCalendar = viewModel::onDismissWeekCopyCalendar,
            onWeekCopyTargetSelected = viewModel::onWeekCopyTargetSelected,
            onWeekCopyModeChosen = viewModel::onWeekCopyModeChosen,
            onDismissWeekCopyConflict = viewModel::onDismissWeekCopyConflict,
            onIncrementServings = viewModel::onIncrementServings,
            onDecrementServings = viewModel::onDecrementServings,
            onOpenGenerator = viewModel::onOpenGenerator,
            onDismissGenerator = viewModel::onDismissGenerator,
            onToggleGeneratorSlot = viewModel::onToggleGeneratorSlot,
            onSelectAllSlots = viewModel::onSelectAllSlots,
            onSelectMealTypeSlots = viewModel::onSelectMealTypeSlots,
            onToggleGeneratorTag = viewModel::onToggleGeneratorTag,
            onToggleExcludedTag = viewModel::onToggleExcludedTag,
            onMaxTotalMinutesChange = viewModel::onMaxTotalMinutesChange,
            onGenerate = viewModel::onGenerate,
            onMealClick = viewModel::onMealClick,
            onDismissMealSheet = viewModel::onDismissMealSheet,
            onToggleLock = viewModel::onToggleLock,
            onRemoveMeal = viewModel::onRemoveMeal,
            onEmptySlotClick = viewModel::onEmptySlotClick,
            onChooseOtherRecipe = viewModel::onChooseOtherRecipe,
            onPickerQueryChange = viewModel::onPickerQueryChange,
            onDismissPicker = viewModel::onDismissPicker,
            onRecipePicked = viewModel::onRecipePicked,
            onMessageShown = viewModel::onMessageShown
        )
    }
    PlannerScreenContent(uiState = uiState, actions = actions, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlannerScreenContent(
    uiState: PlannerUiState,
    actions: PlannerActions,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = uiState.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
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
            // Outside the grid: it stays in place while the days slide to another week.
            PlannerHeader(
                uiState = uiState,
                actions = actions,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
            )
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val layout = plannerLayoutFor(maxWidth)
                LazyVerticalGrid(
                    columns = layout.columns,
                    modifier = Modifier
                        .fillMaxSize()
                        .weekSwipe(uiState.weekStart, actions.onPreviousWeek, actions.onNextWeek)
                        .testTag(PLANNER_WEEK_TAG),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    horizontalArrangement = Arrangement.spacedBy(DAY_SPACING),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    gridItems(DayOfWeek.entries, key = { it.name }) { day ->
                        DayRow(
                            day = day,
                            date = uiState.weekStart.plusDays(day.value - 1L),
                            meals = uiState.meals,
                            selectedSlots = uiState.selectedSlots,
                            onMealClick = actions.onMealClick,
                            onToggleLock = actions.onToggleLock,
                            onEmptySlotClick = actions.onEmptySlotClick,
                            isLoading = uiState.isLoading,
                            stackedSlots = layout.stackedSlots
                        )
                    }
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
            action = WeekToolbarAction(
                icon = Icons.Rounded.AutoAwesome,
                contentDescription = stringResource(R.string.planner_generate),
                onClick = actions.onOpenGenerator
            ),
            scrollBehavior = toolbarScrollBehavior,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = FloatingToolbarDefaults.ScreenOffset)
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp)
        )
    }

    val generator = uiState.generator
    if (generator != null) {
        ModalBottomSheet(
            onDismissRequest = actions.onDismissGenerator,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            GeneratorSheetContent(
                state = generator,
                availableTags = uiState.availableTags,
                actions = actions
            )
        }
    }

    val selectedMeal = uiState.selectedMeal
    if (selectedMeal != null) {
        ModalBottomSheet(
            onDismissRequest = actions.onDismissMealSheet,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            MealActionsSheetContent(
                meal = selectedMeal,
                servings = uiState.servingsFor(selectedMeal),
                weekDefaultServings = uiState.defaultServings,
                actions = actions
            )
        }
    }

    val picker = uiState.picker
    if (picker != null) {
        ModalBottomSheet(
            onDismissRequest = actions.onDismissPicker,
            sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
            )
        ) {
            RecipePickerSheetContent(state = picker, actions = actions)
        }
    }

    val copySource = uiState.weekCopy.calendarSource
    if (copySource != null) {
        WeekCalendarSheet(
            weekStart = copySource,
            today = uiState.today,
            onDateSelected = actions.onWeekCopyTargetSelected,
            onDismiss = actions.onDismissWeekCopyCalendar,
            title = stringResource(R.string.planner_copy_calendar_title),
            shownWeekEnabled = false
        )
    }

    val copyConflict = uiState.weekCopy.conflict
    if (copyConflict != null) {
        WeekCopyConflictDialog(
            target = copyConflict.target,
            onModeChosen = actions.onWeekCopyModeChosen,
            onDismiss = actions.onDismissWeekCopyConflict
        )
    }
}

@Composable
private fun WeekCopyConflictDialog(
    target: LocalDate,
    onModeChosen: (CopyWeekMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.planner_copy_conflict_title)) },
        text = { Text(stringResource(R.string.planner_copy_conflict_message, target.formatDayMonth())) },
        confirmButton = {
            // Stacked: the three labels do not fit side by side.
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                TextButton(onClick = { onModeChosen(CopyWeekMode.REPLACE) }) {
                    Text(stringResource(R.string.planner_copy_replace))
                }
                TextButton(onClick = { onModeChosen(CopyWeekMode.FILL_FREE_SLOTS) }) {
                    Text(stringResource(R.string.planner_copy_fill))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.planner_copy_cancel))
                }
            }
        }
    )
}

/**
 * The servings always stay in the middle, between the button back to the current week and, for weeks
 * that have meals, the copy button.
 */
@Composable
private fun PlannerHeader(uiState: PlannerUiState, actions: PlannerActions, modifier: Modifier = Modifier) {
    Box(
        // Tall enough for the buttons, so that the days do not move when they appear.
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
    ) {
        CurrentWeekButton(
            isCurrentWeek = uiState.isCurrentWeek,
            onClick = actions.onGoToCurrentWeek,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        Box(modifier = Modifier.align(Alignment.Center)) {
            ServingsStepper(servings = uiState.defaultServings, actions = actions)
        }
        CopyWeekButton(
            visible = uiState.meals.isNotEmpty(),
            onClick = actions.onOpenWeekCopy,
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun CopyWeekButton(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn() + expandHorizontally(),
        exit = fadeOut() + shrinkHorizontally()
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = stringResource(R.string.planner_copy_week_cd)
            )
        }
    }
}

@Composable
private fun ServingsStepper(servings: Int, actions: PlannerActions) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.planner_servings_label),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        IconButton(onClick = actions.onDecrementServings, enabled = servings > 1) {
            Icon(
                imageVector = Icons.Rounded.Remove,
                contentDescription = stringResource(R.string.planner_decrease_servings_cd)
            )
        }
        Text(
            text = servings.toString(),
            style = MaterialTheme.typography.titleMedium
        )
        IconButton(onClick = actions.onIncrementServings) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.planner_increase_servings_cd)
            )
        }
    }
}

@Composable
private fun DayRow(
    day: DayOfWeek,
    date: LocalDate,
    meals: Map<MealSlot, PlannedMeal>,
    selectedSlots: Set<MealSlot>,
    onMealClick: (PlannedMeal) -> Unit,
    onToggleLock: (PlannedMeal) -> Unit,
    onEmptySlotClick: (MealSlot) -> Unit,
    isLoading: Boolean = false,
    /** Lunch above dinner, for the narrow columns of the whole-week layout. */
    stackedSlots: Boolean = false
) {
    Column(
        modifier = Modifier.testTag(dayTag(day)),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.planner_day_label, stringResource(day.fullNameRes()), date.dayOfMonth),
            // Day names use the title font: they give the week its rhythm.
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FrauncesFamily, fontSize = 18.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
        SlotsLayout(stacked = stackedSlots) { slotModifier ->
            MealType.entries.forEach { mealType ->
                val slot = MealSlot(day, mealType)
                Column(modifier = slotModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(mealType.labelRes()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val meal = meals[slot]
                    // Keyed by meal id: a new dish fades in, while lock or servings changes update in place.
                    AnimatedContent(
                        targetState = SlotState(isLoading, meal),
                        contentKey = { if (it.isLoading) SLOT_LOADING_KEY else it.meal?.id },
                        transitionSpec = { ListMotion.sequencedFade },
                        label = "mealSlot"
                    ) { state ->
                        val current = state.meal
                        when {
                            state.isLoading -> SkeletonBlock(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(SLOT_HEIGHT),
                                shape = slotCardShape
                            )
                            current != null -> MealCard(
                                meal = current,
                                onClick = { onMealClick(current) },
                                onToggleLock = { onToggleLock(current) }
                            )
                            else -> EmptySlotCard(
                                isSelected = slot in selectedSlots,
                                onClick = { onEmptySlotClick(slot) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val slotCardShape = RoundedCornerShape(20.dp)

/** Slots side by side (lunch | dinner), or stacked in the narrow columns of the week layout. */
@Composable
private fun SlotsLayout(stacked: Boolean, content: @Composable (slotModifier: Modifier) -> Unit) {
    if (stacked) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content(Modifier.fillMaxWidth()) }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { content(Modifier.weight(1f)) }
    }
}

private val DAY_SPACING = 12.dp

/** Day cards need about this width to show lunch and dinner side by side. */
private val DAY_MIN_WIDTH = 320.dp

/** Below this width, seven day columns would be too narrow to read the dishes. */
internal val WEEK_COLUMNS_MIN_WIDTH = 1040.dp

internal data class PlannerLayout(val columns: GridCells, val stackedSlots: Boolean)

/**
 * Phone: one day per row. Tablet in portrait: two or three days per row. Wide tablet in landscape:
 * the whole week in seven columns, like a calendar.
 */
internal fun plannerLayoutFor(width: Dp): PlannerLayout = when {
    width >= WEEK_COLUMNS_MIN_WIDTH -> PlannerLayout(GridCells.Fixed(7), stackedSlots = true)
    width >= 600.dp -> PlannerLayout(GridCells.Adaptive(DAY_MIN_WIDTH), stackedSlots = false)
    else -> PlannerLayout(GridCells.Fixed(1), stackedSlots = false)
}

internal fun dayTag(day: DayOfWeek) = "planner_day_${day.name}"

/** What a slot shows; the content key keeps lock or servings changes from re-animating the slot. */
const val PLANNER_WEEK_TAG = "planner_week"

private data class SlotState(val isLoading: Boolean, val meal: PlannedMeal?)

private const val SLOT_LOADING_KEY = -1L

@Composable
private fun MealCard(
    meal: PlannedMeal,
    onClick: () -> Unit,
    onToggleLock: () -> Unit
) {
    Surface(
        shape = slotCardShape,
        border = if (meal.locked) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier
            .fillMaxWidth()
            .height(SLOT_HEIGHT)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(slotCardShape)
                .clickable(onClick = onClick, role = Role.Button)
        ) {
            RecipeVisualBackground(seed = meal.recipeId, imageUri = meal.recipeImageUri)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(recipeTitleScrimBrush())
            )
            Text(
                text = meal.recipeTitle,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            )
            meal.servingsOverride?.let { servings ->
                ServingsBadge(
                    servings = servings,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            }
            IconButton(
                onClick = onToggleLock,
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = if (meal.locked) 0.55f else 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (meal.locked) Icons.Rounded.Lock else Icons.Outlined.LockOpen,
                        contentDescription = stringResource(
                            if (meal.locked) R.string.planner_unlock_cd else R.string.planner_lock_cd
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServingsBadge(servings: Int, modifier: Modifier = Modifier) {
    val description = pluralStringResource(R.plurals.planner_servings_badge_cd, servings, servings)
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Person,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = servings.toString(), style = MaterialTheme.typography.labelMedium, color = Color.White)
    }
}

@Composable
private fun EmptySlotCard(isSelected: Boolean, onClick: () -> Unit) {
    val contentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isSelected) 0.9f else 0.55f)
    Surface(
        onClick = onClick,
        shape = slotCardShape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(SLOT_HEIGHT)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = stringResource(R.string.planner_free_slot),
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}

@Composable
fun GeneratorSheetContent(
    state: GeneratorSheetState,
    availableTags: List<String>,
    actions: PlannerActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(R.string.planner_generator_title),
            style = MaterialTheme.typography.titleLarge
        )

        SectionLabel(R.string.planner_generator_slots)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = actions.onSelectAllSlots) { Text(stringResource(R.string.planner_generator_all)) }
            TextButton(onClick = { actions.onSelectMealTypeSlots(MealType.LUNCH) }) {
                Text(stringResource(R.string.planner_generator_lunches))
            }
            TextButton(onClick = { actions.onSelectMealTypeSlots(MealType.DINNER) }) {
                Text(stringResource(R.string.planner_generator_dinners))
            }
        }
        MealType.entries.forEach { mealType ->
            Text(
                text = stringResource(mealType.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                DayOfWeek.entries.forEach { day ->
                    val slot = MealSlot(day, mealType)
                    val selected = slot in state.slots
                    FilterChip(
                        selected = selected,
                        onClick = { actions.onToggleGeneratorSlot(slot) },
                        label = { Text(stringResource(day.shortNameRes())) },
                        leadingIcon = checkIconFor(selected),
                        shape = CircleShape
                    )
                }
            }
        }

        if (availableTags.isNotEmpty()) {
            SectionLabel(R.string.planner_generator_tags)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                availableTags.forEach { tag ->
                    val selected = state.selectedTags.any { it.equals(tag, ignoreCase = true) }
                    FilterChip(
                        selected = selected,
                        onClick = { actions.onToggleGeneratorTag(tag) },
                        label = { Text(tag) },
                        leadingIcon = checkIconFor(selected),
                        shape = CircleShape
                    )
                }
            }

            SectionLabel(R.string.planner_generator_excluded_tags)
            Text(
                text = stringResource(R.string.planner_generator_excluded_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                availableTags.forEach { tag ->
                    val excluded = state.excludedTags.any { it.equals(tag, ignoreCase = true) }
                    FilterChip(
                        selected = excluded,
                        onClick = { actions.onToggleExcludedTag(tag) },
                        label = { Text(tag) },
                        leadingIcon = if (excluded) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                                )
                            }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = CircleShape
                    )
                }
            }
        }

        SectionLabel(R.string.planner_generator_max_time)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            MAX_TIME_OPTIONS.forEach { minutes ->
                FilterChip(
                    selected = state.maxTotalMinutes == minutes,
                    onClick = { actions.onMaxTotalMinutesChange(minutes) },
                    label = {
                        Text(
                            if (minutes == null) {
                                stringResource(R.string.planner_generator_no_limit)
                            } else {
                                stringResource(R.string.planner_generator_minutes, minutes)
                            }
                        )
                    },
                    shape = CircleShape
                )
            }
        }

        Text(
            text = stringResource(
                if (state.showNoMatch) R.string.planner_generator_no_match else R.string.planner_generator_locked_hint
            ),
            style = MaterialTheme.typography.bodySmall,
            color = if (state.showNoMatch) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )

        Button(
            onClick = actions.onGenerate,
            enabled = state.slots.isNotEmpty() && !state.isGenerating,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            if (state.isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(stringResource(R.string.planner_generator_confirm))
            }
        }
    }
}

private fun checkIconFor(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize)
            )
        }
    } else {
        null
    }

@Composable
private fun SectionLabel(@StringRes textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun MealActionsSheetContent(
    meal: PlannedMeal,
    servings: Int,
    weekDefaultServings: Int,
    actions: PlannerActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp)
            .navigationBarsPadding()
    ) {
        Text(
            text = meal.recipeTitle,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.planner_meal_servings),
                    style = MaterialTheme.typography.bodyLarge
                )
                if (meal.servingsOverride != null) {
                    Text(
                        text = stringResource(R.string.planner_meal_servings_default, weekDefaultServings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = { actions.onDecrementMealServings(meal) }, enabled = servings > 1) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = stringResource(R.string.planner_meal_decrease_servings_cd)
                )
            }
            Text(text = servings.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { actions.onIncrementMealServings(meal) }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.planner_meal_increase_servings_cd)
                )
            }
        }

        SheetAction(
            icon = Icons.Outlined.RestaurantMenu,
            label = stringResource(R.string.planner_open_recipe),
            onClick = { actions.onOpenRecipe(meal) }
        )
        SheetAction(
            icon = Icons.Rounded.Casino,
            label = stringResource(R.string.planner_replace_random),
            onClick = { actions.onReplaceRandomly(meal) }
        )
        SheetAction(
            icon = Icons.Rounded.SwapHoriz,
            label = stringResource(R.string.planner_choose_other_recipe),
            onClick = { actions.onChooseOtherRecipe(meal) }
        )
        SheetAction(
            icon = if (meal.locked) Icons.Outlined.LockOpen else Icons.Rounded.Lock,
            label = stringResource(if (meal.locked) R.string.planner_unlock else R.string.planner_lock),
            onClick = { actions.onToggleLock(meal) }
        )
        SheetAction(
            icon = Icons.Outlined.Delete,
            label = stringResource(R.string.planner_remove_meal),
            color = MaterialTheme.colorScheme.error,
            onClick = { actions.onRemoveMeal(meal) }
        )
    }
}

@Composable
fun RecipePickerSheetContent(
    state: RecipePickerState,
    actions: PlannerActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(R.string.planner_picker_title),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(
                    R.string.planner_picker_slot,
                    stringResource(state.slot.day.fullNameRes()),
                    stringResource(state.slot.mealType.labelRes())
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        SoftTextField(
            value = state.query,
            onValueChange = actions.onPickerQueryChange,
            placeholder = stringResource(R.string.planner_picker_search),
            leadingIcon = { Icon(imageVector = Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        )
        if (state.results.isEmpty()) {
            Text(
                text = stringResource(R.string.planner_picker_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                items(state.results, key = { it.id }) { recipe ->
                    PickerRecipeRow(
                        recipe = recipe,
                        onClick = { actions.onRecipePicked(recipe.id) },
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

@Composable
private fun PickerRecipeRow(recipe: Recipe, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
        ) {
            RecipeVisualBackground(seed = recipe.id, imageUri = recipe.imageUri)
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (recipe.tags.isNotEmpty()) {
                Text(
                    text = recipe.tags.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick, role = Role.Button)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = color)
    }
}

private val SLOT_HEIGHT = 96.dp

private val MAX_TIME_OPTIONS: List<Int?> = listOf(null, 15, 30, 45, 60)

@StringRes
private fun MealType.labelRes(): Int = when (this) {
    MealType.LUNCH -> R.string.planner_lunch
    MealType.DINNER -> R.string.planner_dinner
}

@StringRes
private fun DayOfWeek.fullNameRes(): Int = when (this) {
    DayOfWeek.MONDAY -> R.string.day_monday
    DayOfWeek.TUESDAY -> R.string.day_tuesday
    DayOfWeek.WEDNESDAY -> R.string.day_wednesday
    DayOfWeek.THURSDAY -> R.string.day_thursday
    DayOfWeek.FRIDAY -> R.string.day_friday
    DayOfWeek.SATURDAY -> R.string.day_saturday
    DayOfWeek.SUNDAY -> R.string.day_sunday
}

@StringRes
private fun DayOfWeek.shortNameRes(): Int = when (this) {
    DayOfWeek.MONDAY -> R.string.day_short_monday
    DayOfWeek.TUESDAY -> R.string.day_short_tuesday
    DayOfWeek.WEDNESDAY -> R.string.day_short_wednesday
    DayOfWeek.THURSDAY -> R.string.day_short_thursday
    DayOfWeek.FRIDAY -> R.string.day_short_friday
    DayOfWeek.SATURDAY -> R.string.day_short_saturday
    DayOfWeek.SUNDAY -> R.string.day_short_sunday
}

@StringRes
private fun PlannerMessage.textRes(): Int = when (this) {
    PlannerMessage.GENERATED -> R.string.planner_message_generated
    PlannerMessage.GENERATED_WITH_DUPLICATES -> R.string.planner_message_duplicates
    PlannerMessage.NO_RECIPES -> R.string.planner_message_no_recipes
    PlannerMessage.NO_OTHER_RECIPE -> R.string.planner_message_no_other_recipe
    PlannerMessage.WEEK_COPIED -> R.string.planner_message_week_copied
    PlannerMessage.ERROR -> R.string.planner_message_error
}

private val previewWeekStart: LocalDate = LocalDate.of(2026, 11, 30)

private val previewMeals = listOf(
    PlannedMeal(
        id = 1L,
        slot = MealSlot(DayOfWeek.MONDAY, MealType.DINNER),
        recipeId = 1L,
        recipeTitle = "Gratin dauphinois",
        locked = true
    ),
    PlannedMeal(
        id = 2L,
        slot = MealSlot(DayOfWeek.TUESDAY, MealType.DINNER),
        recipeId = 2L,
        recipeTitle = "Risotto aux champignons"
    ),
    PlannedMeal(
        id = 3L,
        slot = MealSlot(DayOfWeek.SATURDAY, MealType.LUNCH),
        recipeId = 3L,
        recipeTitle = "Salade César"
    )
).associateBy { it.slot }

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun PlannerScreenPreview() {
    WeekDishTheme {
        PlannerScreenContent(
            uiState = PlannerUiState(
                isLoading = false,
                hasRecipes = true,
                weekStart = previewWeekStart,
                today = previewWeekStart,
                meals = previewMeals
            ),
            actions = PlannerActions()
        )
    }
}

@Preview
@Composable
private fun WeekCopyConflictDialogPreview() {
    WeekDishTheme {
        WeekCopyConflictDialog(target = previewWeekStart, onModeChosen = {}, onDismiss = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun MealActionsSheetPreview() {
    WeekDishTheme {
        MealActionsSheetContent(
            meal = previewMeals.values.first().copy(servingsOverride = 6),
            servings = 6,
            weekDefaultServings = 2,
            actions = PlannerActions()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GeneratorSheetPreview() {
    WeekDishTheme {
        GeneratorSheetContent(
            state = GeneratorSheetState(slots = MealSlot.DINNERS, selectedTags = setOf("Rapide"), maxTotalMinutes = 30),
            availableTags = listOf("Healthy", "Rapide", "Végétarien"),
            actions = PlannerActions()
        )
    }
}
