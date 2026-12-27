package com.khmarigou.weekdish.feature.recipes.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.recipetext.StepDurationFinder
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.KeepScreenOn
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.RecipeStep
import kotlinx.coroutines.launch

const val PREPARATION_FOCUS_TAG = "preparation_focus"

/** Full screen over the recipe, kept awake while cooking. */
@Composable
fun PreparationFocusDialog(
    steps: List<RecipeStep>,
    ingredients: List<ScaledIngredientUi>,
    servings: Int,
    onClose: () -> Unit,
    initialStep: Int = 0,
    recipeId: Long = 0L,
    timers: CookingTimersUiState = CookingTimersUiState(),
    timerActions: CookingTimerActions = CookingTimerActions()
) {
    // Timers of another recipe are not concerned by leaving this one.
    val activeTimers = timers.timers.filter { it.recipeId == recipeId && it.status != CookingTimerStatus.FINISHED }
    var askAboutTimers by rememberSaveable { mutableStateOf(false) }
    val leave = { if (activeTimers.isEmpty()) onClose() else askAboutTimers = true }
    Dialog(
        onDismissRequest = leave,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        KeepScreenOn()
        PreparationFocusContent(
            steps = steps,
            ingredients = ingredients,
            servings = servings,
            onClose = leave,
            initialStep = initialStep,
            recipeId = recipeId,
            timers = timers,
            timerActions = timerActions
        )
        if (askAboutTimers) {
            LeaveWithTimersDialog(
                timerCount = activeTimers.size.coerceAtLeast(1),
                onKeep = onClose,
                onStop = {
                    activeTimers.forEach { timerActions.onStop(it.id) }
                    onClose()
                },
                onDismiss = { askAboutTimers = false }
            )
        }
    }
}

/** One step at a time, in large type, so it can be read from a distance with busy hands. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreparationFocusContent(
    steps: List<RecipeStep>,
    ingredients: List<ScaledIngredientUi>,
    servings: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    initialStep: Int = 0,
    recipeId: Long = 0L,
    timers: CookingTimersUiState = CookingTimersUiState(),
    timerActions: CookingTimerActions = CookingTimerActions()
) {
    val pagerState = rememberPagerState(initialPage = initialStep.coerceIn(0, (steps.size - 1).coerceAtLeast(0))) {
        steps.size
    }
    val scope = rememberCoroutineScope()
    var showIngredients by rememberSaveable { mutableStateOf(false) }
    var showCustomTimer by rememberSaveable { mutableStateOf(false) }
    val durations = remember(steps) { steps.map { StepDurationFinder.find(it.instruction) } }
    val current = pagerState.currentPage
    val isLast = current >= steps.lastIndex

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag(PREPARATION_FOCUS_TAG),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.recipe_focus_step_counter, current + 1, steps.size))
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.recipe_focus_close_cd)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCustomTimer = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = stringResource(R.string.timer_custom_cd)
                        )
                    }
                    if (ingredients.isNotEmpty()) {
                        TextButton(onClick = { showIngredients = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Checklist,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.recipe_detail_ingredients_section))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .centeredMaxWidth(ContentWidth.Form)
        ) {
            LinearProgressIndicator(
                progress = { (current + 1f) / steps.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val step = steps[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    if (step.instruction.isNotBlank()) {
                        Text(
                            text = step.instruction,
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    if (durations[page].isNotEmpty()) {
                        StepTimers(
                            durations = durations[page],
                            recipeId = recipeId,
                            stepIndex = page,
                            timers = timers.timers,
                            actions = timerActions
                        )
                    }
                    step.imageUri?.let { imageUri ->
                        // Large, but short enough to leave the text and the buttons in view.
                        AsyncImage(
                            model = imageUri,
                            contentDescription = stringResource(R.string.recipe_edit_step_photo_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .heightIn(max = 360.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                    }
                }
            }
            val shownByStep = durations.getOrElse(current) { emptyList() }
                .mapNotNull { timers.timers.startedFrom(recipeId, current, it) }
            val otherTimers = timers.timers - shownByStep.toSet()
            val isMuted = timers.isMuted && timers.timers.isNotEmpty()
            if (otherTimers.isNotEmpty() || isMuted) {
                CookingTimersBand(
                    timers = otherTimers,
                    isMuted = isMuted,
                    actions = timerActions,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(current - 1) } },
                    enabled = current > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.recipe_focus_previous))
                }
                Button(
                    onClick = {
                        if (isLast) onClose() else scope.launch { pagerState.animateScrollToPage(current + 1) }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 64.dp)
                ) {
                    Text(stringResource(if (isLast) R.string.recipe_focus_done else R.string.recipe_focus_next))
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }

    if (showCustomTimer) {
        CustomTimerDialog(
            onStart = { seconds ->
                showCustomTimer = false
                timerActions.onStart(current, seconds)
            },
            onDismiss = { showCustomTimer = false }
        )
    }
    if (timers.showExactAlarmPrompt) {
        ExactAlarmDialog(
            onAllow = timerActions.onAllowExactAlarms,
            onDismiss = timerActions.onDismissExactAlarmPrompt
        )
    }

    if (showIngredients) {
        ModalBottomSheet(onDismissRequest = { showIngredients = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = stringResource(R.string.recipe_detail_ingredients_section),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = pluralStringResource(R.plurals.recipe_focus_ingredients_servings, servings, servings),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                ingredients.forEachIndexed { index, item ->
                    Text(
                        text = item.displayLine(),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    if (index < ingredients.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PreparationFocusPreview() {
    WeekDishTheme {
        PreparationFocusContent(
            steps = listOf(
                RecipeStep(1L, 1, "Préchauffer le four à 180 °C."),
                RecipeStep(2L, 2, "Mélanger les œufs et la crème, puis verser sur la pâte. Cuire 30 à 35 min.", "file:///step.jpg")
            ),
            ingredients = listOf(ScaledIngredientUi("Farine", 300.0, MeasurementUnit.GRAM, null)),
            servings = 4,
            onClose = {}
        )
    }
}
