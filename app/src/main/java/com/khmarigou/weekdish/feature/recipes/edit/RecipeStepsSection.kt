package com.khmarigou.weekdish.feature.recipes.edit

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SoftTextFieldPlaceholder
import com.khmarigou.weekdish.core.ui.softTextFieldColors
import com.khmarigou.weekdish.domain.steps.StepDraft
import com.khmarigou.weekdish.domain.steps.StepFocus
import kotlinx.coroutines.flow.first

data class RecipeStepActions(
    /** New text of a card and where its cursor is: a line break in it starts a new card. */
    val onTextChange: (key: Long, text: String, cursor: Int) -> Unit = { _, _, _ -> },
    val onBackspaceAtStart: (key: Long) -> Unit = {},
    val onAdd: () -> Unit = {},
    /** Moves a card to another place, while it is being dragged. */
    val onMove: (key: Long, toIndex: Int) -> Unit = { _, _ -> },
    val onTakePhoto: (key: Long) -> Unit = {},
    val onPickFromGallery: (key: Long) -> Unit = {},
    val onRemovePhoto: (key: Long) -> Unit = {},
    val onFocusHandled: () -> Unit = {}
)

/**
 * One numbered card per step: Enter starts the next step, erasing at the start joins the previous one.
 * Cards unfold when they appear and fold away when they leave, and their numbers roll to follow.
 * The number of a card is its handle: dragging it moves the step to another place. The photo button at
 * the end of each card adds an optional photo, then shows it.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecipeStepsSection(
    steps: List<StepDraft>,
    focus: StepFocus?,
    actions: RecipeStepActions,
    modifier: Modifier = Modifier,
    importingKeys: Set<Long> = emptySet()
) {
    var photoSheetStep by rememberSaveable { mutableStateOf<Long?>(null) }
    photoSheetStep?.let { key ->
        fun choose(action: (Long) -> Unit) {
            photoSheetStep = null
            action(key)
        }
        PhotoSourceSheet(
            hasImage = steps.any { it.key == key && it.imageUri != null },
            onDismiss = { photoSheetStep = null },
            onTakePhoto = { choose(actions.onTakePhoto) },
            onPickFromGallery = { choose(actions.onPickFromGallery) },
            onRemoveImage = { choose(actions.onRemovePhoto) }
        )
    }

    val cards = remember { CardsOnScreen(steps) }
    var departures by remember { mutableIntStateOf(0) }
    val shown = cards.update(steps, departures)

    val scope = rememberCoroutineScope()
    val drag = remember(scope) { StepDragState(scope) }
    drag.placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec()
    val haptics = LocalHapticFeedback.current
    val currentSteps by rememberUpdatedState(steps)
    val currentActions by rememberUpdatedState(actions)
    val moveLabel = stringResource(R.string.recipe_edit_move_step_cd)
    val moveUpLabel = stringResource(R.string.recipe_edit_move_step_up)
    val moveDownLabel = stringResource(R.string.recipe_edit_move_step_down)

    // No spacing between children: a leaving card would leave its gap behind once it has shrunk.
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.recipe_edit_steps_section),
            style = MaterialTheme.typography.titleMedium
        )
        shown.forEach { step ->
            key(step.key) {
                val number = cards.numberOf(step.key)
                val isStaying = step.key in cards.stayingKeys
                val visibleState = remember { MutableTransitionState(step.key in cards.initialKeys) }
                visibleState.targetState = isStaying
                if (!isStaying) {
                    LaunchedEffect(visibleState) {
                        snapshotFlow { visibleState.isIdle && !visibleState.currentState }.first { it }
                        cards.remove(step.key)
                        departures++
                    }
                }
                val isDragged = drag.draggedKey == step.key
                val index = steps.indexOfFirst { it.key == step.key }
                val handle = if (steps.size > 1 && isStaying) {
                    Modifier
                        .dragHandle(
                            key = step.key,
                            onStart = {
                                drag.start(step.key)
                                haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            },
                            onDrag = { delta ->
                                val target = drag.dragBy(delta, currentSteps.map { it.key })
                                if (target != null) {
                                    currentActions.onMove(step.key, target)
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                            },
                            onEnd = drag::end
                        )
                        .semantics {
                            contentDescription = moveLabel
                            customActions = listOfNotNull(
                                CustomAccessibilityAction(moveUpLabel) {
                                    currentActions.onMove(step.key, index - 1)
                                    true
                                }.takeIf { index > 0 },
                                CustomAccessibilityAction(moveDownLabel) {
                                    currentActions.onMove(step.key, index + 1)
                                    true
                                }.takeIf { index < steps.lastIndex }
                            )
                        }
                } else {
                    null
                }
                val lift by animateDpAsState(if (isDragged) 8.dp else 0.dp, label = "stepLift")
                AnimatedVisibility(
                    visibleState = visibleState,
                    modifier = Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .onPlaced { drag.onPlaced(step.key, it.positionInParent().y, it.size.height) }
                        .graphicsLayer { translationY = drag.translationOf(step.key) },
                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec(), Alignment.Top) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec(), Alignment.Top) +
                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    StepCard(
                        step = step,
                        focus = focus?.takeIf { it.key == step.key },
                        actions = actions,
                        number = { StepNumber(number, isDragged, handle ?: Modifier) },
                        photo = {
                            StepPhoto(
                                imageUri = step.imageUri,
                                isImporting = step.key in importingKeys,
                                onClick = { photoSheetStep = step.key }
                            )
                        },
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .graphicsLayer {
                                shadowElevation = lift.toPx()
                                shape = CardShape
                                val scale = 1f + lift.value / 400f
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }
            }
        }
        TextButton(onClick = actions.onAdd, modifier = Modifier.padding(top = 4.dp)) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(
                text = stringResource(R.string.recipe_edit_add_step),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

// The cursor is needed to split a card where it stands, so the field keeps a TextFieldValue, while the
// text itself stays in the ViewModel (same bookkeeping as SoftLongTextField).
@Composable
private fun StepCard(
    step: StepDraft,
    focus: StepFocus?,
    actions: RecipeStepActions,
    /** Number of the step, at the start of the card. */
    number: @Composable () -> Unit,
    /** Photo of the step, or the button to add one, at the end of the card. */
    photo: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    var fieldState by remember { mutableStateOf(TextFieldValue(step.text)) }
    val fieldValue = fieldState.copy(text = step.text)
    SideEffect {
        if (fieldValue.selection != fieldState.selection || fieldValue.composition != fieldState.composition) {
            fieldState = fieldValue
        }
    }
    var lastText by remember(step.text) { mutableStateOf(step.text) }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focus) {
        if (focus == null) return@LaunchedEffect
        fieldState = TextFieldValue(step.text, TextRange(focus.cursor.coerceIn(0, step.text.length)))
        runCatching { focusRequester.requestFocus() }
        actions.onFocusHandled()
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val colors = softTextFieldColors()
    val textStyle = MaterialTheme.typography.bodyLarge
    CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { newValue ->
                fieldState = newValue
                val textChanged = lastText != newValue.text
                lastText = newValue.text
                if (textChanged) actions.onTextChange(step.key, newValue.text, newValue.selection.end)
            },
            modifier = modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    val atStart = fieldState.selection == TextRange.Zero
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Backspace && atStart) {
                        actions.onBackspaceAtStart(step.key)
                        true
                    } else {
                        false
                    }
                },
            textStyle = textStyle.copy(
                color = if (isFocused) colors.focusedTextColor else colors.unfocusedTextColor
            ),
            cursorBrush = SolidColor(colors.cursorColor),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            interactionSource = interactionSource,
            decorationBox = { innerTextField ->
                TextFieldDefaults.DecorationBox(
                    value = step.text,
                    innerTextField = innerTextField,
                    enabled = true,
                    singleLine = false,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactionSource,
                    placeholder = {
                        SoftTextFieldPlaceholder(stringResource(R.string.recipe_edit_steps_hint), textStyle, maxLines = 1)
                    },
                    leadingIcon = number,
                    trailingIcon = photo,
                    shape = CardShape,
                    colors = colors,
                    contentPadding = TextFieldDefaults.contentPaddingWithoutLabel()
                )
            }
        )
    }
}

/**
 * Cards drawn by the section: the steps, plus the removed cards still shrinking away, kept where they were.
 * Plain fields, not state: [update] gives the same result for the same steps, whenever composition runs it.
 */
private class CardsOnScreen(initial: List<StepDraft>) {
    val initialKeys: Set<Long> = initial.mapTo(mutableSetOf()) { it.key }
    var stayingKeys: Set<Long> = initialKeys
        private set
    private var shown: List<StepDraft> = initial
    private val numbers = mutableMapOf<Long, Int>()

    /** [departures] only makes the caller read again once a leaving card is gone. */
    @Suppress("UNUSED_PARAMETER")
    fun update(steps: List<StepDraft>, departures: Int): List<StepDraft> {
        stayingKeys = steps.mapTo(mutableSetOf()) { it.key }
        steps.forEachIndexed { index, step -> numbers[step.key] = index + 1 }
        val result = steps.toMutableList()
        shown.forEachIndexed { index, card ->
            if (card.key in stayingKeys) return@forEachIndexed
            val before = shown.subList(0, index).lastOrNull { previous -> result.any { it.key == previous.key } }
            val position = if (before == null) 0 else result.indexOfFirst { it.key == before.key } + 1
            result.add(position, card)
        }
        shown = result
        return result
    }

    /** Position of the card among the steps, or its last one while it leaves. */
    fun numberOf(key: Long): Int = numbers[key] ?: 1

    fun remove(key: Long) {
        shown = shown.filterNot { it.key == key && it.key !in stayingKeys }
        if (key !in stayingKeys) numbers.remove(key)
    }
}

private val CardShape = RoundedCornerShape(24.dp)

/**
 * Vertical drag of a card. The handle sits inside the text field, whose own gestures would cancel a
 * drag: it takes the pointer first, which also keeps a touch on it from focusing the field or scrolling.
 */
private fun Modifier.dragHandle(
    key: Long,
    onStart: () -> Unit,
    onDrag: (delta: Float) -> Unit,
    onEnd: () -> Unit
): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        down.consume()
        var started = false
        var pending = 0f
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
            if (change == null || !change.pressed) break
            val delta = change.positionChange().y
            change.consume()
            if (started) {
                onDrag(delta)
            } else {
                pending += delta
                if (abs(pending) > viewConfiguration.touchSlop) {
                    started = true
                    onStart()
                    onDrag(pending)
                }
            }
        }
        if (started) onEnd()
    }
}

/** Thumbnail of the step photo, or a quiet button to add one. */
@Composable
private fun StepPhoto(imageUri: String?, isImporting: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(end = 6.dp)
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !isImporting, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        when {
            isImporting -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            imageUri != null -> AsyncImage(
                model = imageUri,
                contentDescription = stringResource(R.string.recipe_edit_step_photo_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Icon(
                imageVector = Icons.Outlined.AddPhotoAlternate,
                contentDescription = stringResource(R.string.recipe_edit_step_photo_add_cd),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/** Number of a step in a circle, which fills while the card is dragged by it. */
@Composable
private fun StepNumber(number: Int, isDragged: Boolean, modifier: Modifier = Modifier) {
    val circleColor by animateColorAsState(
        if (isDragged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
        label = "stepNumberColor"
    )
    val numberColor by animateColorAsState(
        if (isDragged) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
        label = "stepNumberTextColor"
    )
    // Larger than the circle: the finger needs room to grab it.
    Box(modifier = modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            // The number rolls up or down when a card is added or removed above.
            AnimatedContent(
                targetState = number,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInVertically { it * direction } + fadeIn()) togetherWith
                        (slideOutVertically { -it * direction } + fadeOut())
                },
                label = "stepNumber"
            ) { shownNumber ->
                Text(
                    text = shownNumber.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = numberColor
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipeStepsSectionPreview() {
    WeekDishTheme {
        RecipeStepsSection(
            steps = listOf(
                StepDraft(1, "Préchauffer le four à 180 °C."),
                StepDraft(2, "Mélanger les œufs et la crème, puis verser sur la pâte."),
                StepDraft(3, "")
            ),
            focus = null,
            actions = RecipeStepActions()
        )
    }
}
