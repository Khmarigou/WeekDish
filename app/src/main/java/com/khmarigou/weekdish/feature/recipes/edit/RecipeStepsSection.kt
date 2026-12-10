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
    val onFocusHandled: () -> Unit = {}
)

/**
 * One numbered card per step: Enter starts the next step, erasing at the start joins the previous one.
 * Cards unfold when they appear and fold away when they leave, and their numbers roll to follow.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RecipeStepsSection(
    steps: List<StepDraft>,
    focus: StepFocus?,
    actions: RecipeStepActions,
    modifier: Modifier = Modifier
) {
    val cards = remember { CardsOnScreen(steps) }
    var departures by remember { mutableIntStateOf(0) }
    val shown = cards.update(steps, departures)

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
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec(), Alignment.Top) +
                        fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
                    exit = shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec(), Alignment.Top) +
                        fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
                ) {
                    StepCard(
                        number = number,
                        step = step,
                        focus = focus?.takeIf { it.key == step.key },
                        actions = actions,
                        modifier = Modifier.padding(top = 8.dp)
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
    number: Int,
    step: StepDraft,
    focus: StepFocus?,
    actions: RecipeStepActions,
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
                    leadingIcon = { StepNumber(number) },
                    shape = RoundedCornerShape(24.dp),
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

@Composable
private fun StepNumber(number: Int) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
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
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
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
