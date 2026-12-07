package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme

/** Asks for the name of a tag, new or renamed. */
@Composable
fun TagNameDialog(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    supportingText: String? = null,
    /** Opens the keyboard right away, for an empty field. */
    autoFocus: Boolean = false
) {
    val focusRequester = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = {
            if (autoFocus) LaunchedEffect(Unit) { focusRequester.requestFocus() }
            SoftTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = stringResource(R.string.tag_name_placeholder),
                supportingText = supportingText?.let { { Text(it) } },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (value.isNotBlank()) onConfirm() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        },
        confirmButton = {
            Button(onClick = onConfirm, enabled = value.isNotBlank(), shape = CircleShape) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.tag_cancel)) }
        },
        // Lighter than the default dialog color, which is also the color of a focused field.
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Preview
@Composable
private fun TagNameDialogPreview() {
    WeekDishTheme {
        TagNameDialog(
            title = stringResource(R.string.tag_new_title),
            value = "Dessert",
            onValueChange = {},
            confirmLabel = stringResource(R.string.tag_add),
            onConfirm = {},
            onDismiss = {}
        )
    }
}
