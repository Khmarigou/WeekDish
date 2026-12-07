package com.khmarigou.weekdish.feature.tags

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.ListMotion
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.TagNameDialog
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import com.khmarigou.weekdish.core.ui.keyboardAwareContentWindowInsets
import com.khmarigou.weekdish.domain.model.RecipeTag
import org.koin.androidx.compose.koinViewModel

data class TagsActions(
    val onBackClick: () -> Unit = {},
    val onInputChange: (String) -> Unit = {},
    val onAddTag: () -> Unit = {},
    val onDeleteClick: (RecipeTag) -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onDismissDelete: () -> Unit = {},
    val onRenameClick: (RecipeTag) -> Unit = {},
    val onRenameTextChange: (String) -> Unit = {},
    val onConfirmRename: () -> Unit = {},
    val onDismissRename: () -> Unit = {},
    val onRestoreDefaults: () -> Unit = {},
    val onErrorShown: () -> Unit = {}
)

@Composable
fun TagsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TagsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBackClick) {
        TagsActions(
            onBackClick = onBackClick,
            onInputChange = viewModel::onInputChange,
            onAddTag = viewModel::onAddTag,
            onDeleteClick = viewModel::onDeleteClick,
            onConfirmDelete = viewModel::onConfirmDelete,
            onDismissDelete = viewModel::onDismissDelete,
            onRenameClick = viewModel::onRenameClick,
            onRenameTextChange = viewModel::onRenameTextChange,
            onConfirmRename = viewModel::onConfirmRename,
            onDismissRename = viewModel::onDismissRename,
            onRestoreDefaults = viewModel::onRestoreDefaults,
            onErrorShown = viewModel::onErrorShown
        )
    }
    TagsScreenContent(uiState = uiState, actions = actions, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TagsScreenContent(
    uiState: TagsUiState,
    actions: TagsActions,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = stringResource(R.string.settings_message_error)
    LaunchedEffect(uiState.showError) {
        if (uiState.showError) {
            snackbarHostState.showSnackbar(errorText)
            actions.onErrorShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = keyboardAwareContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tags_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.settings_back_cd)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .centeredMaxWidth(ContentWidth.Form)
        ) {
            SoftTextField(
                value = uiState.input,
                onValueChange = actions.onInputChange,
                placeholder = stringResource(R.string.tags_add_placeholder),
                isError = uiState.inputAlreadyExists,
                supportingText = if (uiState.inputAlreadyExists) {
                    { Text(stringResource(R.string.tags_already_exists)) }
                } else {
                    null
                },
                singleLine = true,
                shape = CircleShape,
                trailingIcon = {
                    if (uiState.input.isNotBlank()) {
                        IconButton(onClick = actions.onAddTag) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.tag_add_cd)
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { actions.onAddTag() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (!uiState.isLoading) TagsList(uiState, actions)
        }
    }

    uiState.pendingDelete?.let { tag ->
        AlertDialog(
            onDismissRequest = actions.onDismissDelete,
            shape = RoundedCornerShape(28.dp),
            title = { Text(stringResource(R.string.tags_delete_title, tag.name)) },
            text = { Text(pluralStringResource(R.plurals.tags_delete_message, tag.recipeCount, tag.recipeCount)) },
            confirmButton = {
                TextButton(onClick = actions.onConfirmDelete) {
                    Text(stringResource(R.string.tags_delete_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onDismissDelete) { Text(stringResource(R.string.tag_cancel)) }
            }
        )
    }

    uiState.rename?.let { rename ->
        TagNameDialog(
            title = stringResource(R.string.tags_rename_title),
            value = rename.text,
            onValueChange = actions.onRenameTextChange,
            confirmLabel = stringResource(
                if (rename.mergeInto != null) R.string.tags_merge_confirm else R.string.tags_rename_confirm
            ),
            supportingText = rename.mergeInto?.let { stringResource(R.string.tags_merge_hint, it, rename.from) },
            onConfirm = actions.onConfirmRename,
            onDismiss = actions.onDismissRename
        )
    }
}

@Composable
private fun TagsList(uiState: TagsUiState, actions: TagsActions) {
    val fade = ListMotion.fade()
    val placement = ListMotion.placement()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp)
    ) {
        item(key = "hint", contentType = "hint") {
            Text(
                text = stringResource(if (uiState.tags.isEmpty()) R.string.tags_empty else R.string.tags_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        items(uiState.tags, key = { "tag_${it.name}" }, contentType = { "tag" }) { tag ->
            TagRow(
                tag = tag,
                onRenameClick = { actions.onRenameClick(tag) },
                onDeleteClick = { actions.onDeleteClick(tag) },
                modifier = Modifier.animateItem(fadeInSpec = fade, placementSpec = placement, fadeOutSpec = fade)
            )
        }
        if (uiState.canRestoreDefaults) {
            item(key = "restore", contentType = "restore") {
                TextButton(onClick = actions.onRestoreDefaults, modifier = Modifier.padding(top = 8.dp)) {
                    Text(stringResource(R.string.tags_restore_defaults))
                }
            }
        }
    }
}

@Composable
private fun TagRow(
    tag: RecipeTag,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClickLabel = stringResource(R.string.tags_rename_title), onClick = onRenameClick)
            .heightIn(min = 56.dp)
            .padding(start = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = tag.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(
            text = if (tag.recipeCount == 0) {
                stringResource(R.string.tags_no_recipe)
            } else {
                pluralStringResource(R.plurals.tags_recipe_count, tag.recipeCount, tag.recipeCount)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(onClick = onDeleteClick) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.tags_delete_cd, tag.name),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val previewTags = listOf(RecipeTag("Dessert", 12), RecipeTag("Fête"), RecipeTag("Rapide", 1))

@Preview(showBackground = true)
@Composable
private fun TagsScreenPreview() {
    WeekDishTheme {
        TagsScreenContent(
            uiState = TagsUiState(isLoading = false, tags = previewTags, canRestoreDefaults = true),
            actions = TagsActions()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TagsScreenMergePreview() {
    WeekDishTheme {
        TagsScreenContent(
            uiState = TagsUiState(
                isLoading = false,
                tags = previewTags,
                rename = RenameTagState(from = "Fête", text = "dessert", mergeInto = "Dessert")
            ),
            actions = TagsActions()
        )
    }
}
