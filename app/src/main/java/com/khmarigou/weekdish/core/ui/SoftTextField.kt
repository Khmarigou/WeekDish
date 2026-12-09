package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Lightweight, borderless, generously rounded text field aligned with Material 3 Expressive styling.
 */
@Composable
fun SoftTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    shape: Shape = RoundedCornerShape(22.dp),
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    /** Resting background; use a stronger one on surfaces as light as the default (bottom sheets). */
    unfocusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder?.let { { SoftTextFieldPlaceholder(it, textStyle, maxLines = if (singleLine) 1 else Int.MAX_VALUE) } },
        isError = isError,
        supportingText = supportingText,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = textStyle,
        shape = shape,
        keyboardOptions = keyboardOptions.withSentenceCapitalization(),
        keyboardActions = keyboardActions,
        colors = softTextFieldColors(unfocusedContainerColor)
    )
}

@Composable
internal fun SoftTextFieldPlaceholder(text: String, textStyle: TextStyle, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        style = textStyle,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    )
}

@Composable
internal fun softTextFieldColors(
    unfocusedContainerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow
): TextFieldColors = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = unfocusedContainerColor,
    errorContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent
)

/**
 * Free text starts with a capital letter, like a sentence: only the first letter, not every word.
 * Fields that ask for something else (a web address, a number, an explicit capitalization) keep it.
 */
internal fun KeyboardOptions.withSentenceCapitalization(): KeyboardOptions {
    val isFreeText = keyboardType == KeyboardType.Unspecified || keyboardType == KeyboardType.Text
    return if (isFreeText && capitalization == KeyboardCapitalization.Unspecified) {
        copy(capitalization = KeyboardCapitalization.Sentences)
    } else {
        this
    }
}
