package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import kotlinx.coroutines.launch

/**
 * [SoftTextField] for texts that can grow taller than the screen, inside a scrolling form.
 *
 * Compose keeps the focused field in view when the keyboard opens, not its cursor: a field taller
 * than the screen already fills it, so nothing scrolls and the cursor stays behind the keyboard.
 * This field follows its cursor itself.
 */
// The replacement API owns its text, while the forms keep theirs as a String in the ViewModel: copying
// one into the other could drop characters typed in the meantime.
@Suppress("DEPRECATION")
@Composable
fun SoftLongTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    minLines: Int = 1,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    shape: Shape = RoundedCornerShape(22.dp)
) {
    // Same bookkeeping as the String version of BasicTextField, which does not expose the cursor.
    var fieldState by remember { mutableStateOf(TextFieldValue(value)) }
    val fieldValue = fieldState.copy(text = value)
    SideEffect {
        if (fieldValue.selection != fieldState.selection || fieldValue.composition != fieldState.composition) {
            fieldState = fieldValue
        }
    }
    var lastText by remember(value) { mutableStateOf(value) }

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val textLayout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val contentPadding = TextFieldDefaults.contentPaddingWithoutLabel()
    if (isFocused) {
        KeepCursorInView(
            selection = { fieldState.selection },
            textLayout = { textLayout.value },
            textTop = contentPadding.calculateTopPadding(),
            requester = bringIntoViewRequester
        )
    }

    val colors = softTextFieldColors()
    CompositionLocalProvider(LocalTextSelectionColors provides colors.textSelectionColors) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { newValue ->
                fieldState = newValue
                val textChanged = lastText != newValue.text
                lastText = newValue.text
                if (textChanged) onValueChange(newValue.text)
            },
            // Around the whole field, not its text: the field scrolls on its own too, and would push the
            // page down endlessly to reach the space asked below its last line.
            modifier = modifier
                .bringIntoViewRequester(bringIntoViewRequester)
                .defaultMinSize(
                    minWidth = TextFieldDefaults.MinWidth,
                    minHeight = TextFieldDefaults.MinHeight
                ),
            textStyle = textStyle.copy(
                color = if (isFocused) colors.focusedTextColor else colors.unfocusedTextColor
            ),
            cursorBrush = SolidColor(colors.cursorColor),
            keyboardOptions = KeyboardOptions.Default.withSentenceCapitalization(),
            interactionSource = interactionSource,
            minLines = minLines,
            onTextLayout = { textLayout.value = it },
            decorationBox = { innerTextField ->
                TextFieldDefaults.DecorationBox(
                    value = value,
                    innerTextField = innerTextField,
                    enabled = true,
                    singleLine = false,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interactionSource,
                    placeholder = placeholder?.let { { SoftTextFieldPlaceholder(it, textStyle) } },
                    shape = shape,
                    colors = colors,
                    contentPadding = contentPadding
                )
            }
        )
    }
}

/**
 * Scrolls to the cursor when it moves and while the keyboard opens. Scrolling by hand or closing the
 * keyboard changes neither, so the page then stays where the user left it.
 */
@Composable
private fun KeepCursorInView(
    selection: () -> TextRange,
    textLayout: () -> TextLayoutResult?,
    textTop: Dp,
    requester: BringIntoViewRequester
) {
    val keyboard = WindowInsets.ime
    val density = LocalDensity.current
    LaunchedEffect(keyboard, density, textTop, requester) {
        var lastSelection: TextRange? = null
        var lastKeyboardHeight = 0
        snapshotFlow { selection() to keyboard.getBottom(density) }.collect { (newSelection, keyboardHeight) ->
            // A range being selected is left alone: the page must not move under the finger.
            val cursorMoved = newSelection != lastSelection && newSelection.collapsed
            val keyboardOpening = keyboardHeight > lastKeyboardHeight
            lastSelection = newSelection
            lastKeyboardHeight = keyboardHeight
            if (cursorMoved || keyboardOpening) {
                // The new text and the space left by the keyboard are only laid out in the next frame.
                withFrameNanos { }
                val target = textLayout()?.cursorWithNextLine(selection().end)
                    ?.translate(0f, with(density) { textTop.toPx() })
                // In its own job: a scroll interrupted by the user is cancelled, which must not end the tracking.
                if (target != null) launch { requester.bringIntoView(target) }.join()
            }
        }
    }
}

/** The cursor and one line below it, so that the line being written does not stick to the keyboard. */
private fun TextLayoutResult.cursorWithNextLine(offset: Int): Rect {
    val cursor = getCursorRect(offset.coerceIn(0, layoutInput.text.length))
    return cursor.copy(bottom = cursor.bottom + cursor.height)
}

@Preview(showBackground = true)
@Composable
private fun SoftLongTextFieldPreview() {
    WeekDishTheme {
        SoftLongTextField(
            value = "Mélanger la farine et les œufs.\nIncorporer le lait progressivement.",
            onValueChange = {},
            minLines = 5
        )
    }
}
