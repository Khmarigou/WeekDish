package com.khmarigou.weekdish.feature.recipes

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalResources
import com.khmarigou.weekdish.core.print.PdfPrintAdapter
import com.khmarigou.weekdish.core.print.RecipePlainText
import com.khmarigou.weekdish.core.ui.rememberShareChooser
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import androidx.activity.compose.BackHandler
import androidx.core.net.toUri
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.core.ui.rememberRandomExample
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent
import com.khmarigou.weekdish.core.ui.ListMotion
import com.khmarigou.weekdish.core.ui.ListSkeleton
import com.khmarigou.weekdish.core.ui.RecipeGridMinCardWidth
import com.khmarigou.weekdish.core.ui.RecipeGridSkeleton
import com.khmarigou.weekdish.core.ui.RecipeVisualBackground
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.recipeImageSharedBounds
import com.khmarigou.weekdish.core.ui.recipeTitleScrimBrush
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@Composable
fun RecipesScreen(
    onRecipeClick: (Long) -> Unit,
    onAddRecipeClick: () -> Unit,
    onImportedPreviewClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSettingsClick: () -> Unit = {},
    onWebSearch: (String) -> Unit = {},
    selectedRecipeId: Long? = null,
    /** A newer version the user has not looked at yet in the settings. */
    showSettingsBadge: Boolean = false,
    /** Recipes deleted from the selection, so a detail pane showing one of them can close. */
    onRecipesDeleted: (Set<Long>) -> Unit = {},
    viewModel: RecipesViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Any type: messaging apps and file managers rarely know the type of a .weekdish file.
    val recipeFileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onImportRecipeFile(it.toString()) }
    }

    // Resumed, not started: the window left behind by a share is paused before the new one is created.
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose { viewModel.onScreenPaused() }
    }

    val context = LocalContext.current
    val resources = LocalResources.current
    // The selection stays until an app is picked: closing the share sheet keeps it for another try.
    val openShareSheet = rememberShareChooser(onTargetChosen = viewModel::onShareTargetChosen)
    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(RecipePdfExporter.MIME_TYPE)
    ) { destination ->
        destination?.let { viewModel.onSaveSelectionPdf(it.toString()) }
    }
    LaunchedEffect(uiState.selectionShare) {
        val ready = uiState.selectionShare ?: return@LaunchedEffect
        val recipeCount = uiState.selectedRecipeIds.size
        val title = resources.getQuantityString(R.plurals.recipes_selection_share_chooser, recipeCount, recipeCount)
        viewModel.onSelectionShareLaunched()
        val uris = ready.fileUris.map { it.toUri() }
        when (ready.format) {
            ShareFormat.PRINT -> PdfPrintAdapter.print(context, ready.fileUris.first(), jobName = uris.first().lastPathSegment ?: title)
            ShareFormat.PDF -> openShareSheet(shareFilesIntent(uris, RecipePdfExporter.MIME_TYPE), title)
            else -> openShareSheet(shareFilesIntent(uris, RecipeSharing.MIME_TYPE), title)
        }
    }
    val onShareSelection: (ShareFormat) -> Unit = { format ->
        when (format) {
            ShareFormat.SAVE_PDF -> viewModel.selectionPdfFileName()?.let(savePdfLauncher::launch)
            ShareFormat.TEXT -> viewModel.selectionTextContents().takeIf { it.isNotEmpty() }?.let { contents ->
                val title = resources.getQuantityString(R.plurals.recipes_selection_share_chooser, contents.size, contents.size)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = TEXT_MIME_TYPE
                    putExtra(Intent.EXTRA_SUBJECT, contents.singleOrNull()?.title ?: title)
                    putExtra(Intent.EXTRA_TEXT, RecipePlainText.formatAll(contents, resources))
                }
                openShareSheet(send, title)
            }
            else -> viewModel.onShareSelection(format)
        }
    }

    LaunchedEffect(uiState.navigateToImportedPreview) {
        if (uiState.navigateToImportedPreview) {
            viewModel.onImportPreviewNavigated()
            onImportedPreviewClick()
        }
    }

    RecipesScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onTagSelected = viewModel::onTagSelected,
        onRecipeClick = onRecipeClick,
        onAddRecipeClick = onAddRecipeClick,
        onOpenImportClick = viewModel::onOpenImportDialog,
        onDismissImportDialog = viewModel::onDismissImportDialog,
        onImportUrlChange = viewModel::onImportUrlChange,
        onSubmitImport = viewModel::onSubmitImport,
        onSettingsClick = onSettingsClick,
        showSettingsBadge = showSettingsBadge,
        onToggleViewMode = viewModel::onToggleViewMode,
        onWebSearch = onWebSearch,
        selectedRecipeId = selectedRecipeId,
        onImportFileClick = { recipeFileLauncher.launch(arrayOf("*/*")) },
        onFileImportErrorShown = viewModel::onFileImportErrorShown,
        onOpenTextImportClick = viewModel::onOpenTextImport,
        onDismissTextImport = viewModel::onDismissTextImport,
        onImportTextChange = viewModel::onImportTextChange,
        onSubmitTextImport = viewModel::onSubmitTextImport,
        onRecipeLongClick = viewModel::onRecipeLongClick,
        onToggleRecipeSelection = viewModel::onToggleRecipeSelection,
        onSelectAllRecipes = viewModel::onSelectAllRecipes,
        onClearSelection = viewModel::onClearSelection,
        onRequestDeleteSelection = viewModel::onRequestDeleteSelection,
        onDismissDeleteSelection = viewModel::onDismissDeleteSelection,
        onConfirmDeleteSelection = viewModel::onConfirmDeleteSelection,
        onDeletedRecipesShown = { ids ->
            viewModel.onDeletedRecipesShown()
            onRecipesDeleted(ids)
        },
        onDeleteSelectionErrorShown = viewModel::onDeleteSelectionErrorShown,
        onShareSelection = onShareSelection,
        onSelectionShareErrorShown = viewModel::onSelectionShareErrorShown,
        onSelectionPdfSavedShown = viewModel::onSelectionPdfSavedShown,
        onFilesImportSummaryShown = viewModel::onFilesImportSummaryShown,
        modifier = modifier
    )
}

@Composable
fun RecipesScreenContent(
    uiState: RecipesUiState,
    onSearchQueryChange: (String) -> Unit,
    onTagSelected: (String?) -> Unit,
    onRecipeClick: (Long) -> Unit,
    onAddRecipeClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenImportClick: () -> Unit = {},
    onDismissImportDialog: () -> Unit = {},
    onImportUrlChange: (String) -> Unit = {},
    onSubmitImport: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    showSettingsBadge: Boolean = false,
    onToggleViewMode: () -> Unit = {},
    onWebSearch: (String) -> Unit = {},
    /** Recipe shown in the detail pane next to the list, highlighted in it. */
    selectedRecipeId: Long? = null,
    onImportFileClick: () -> Unit = {},
    onFileImportErrorShown: () -> Unit = {},
    onOpenTextImportClick: () -> Unit = {},
    onDismissTextImport: () -> Unit = {},
    onImportTextChange: (String) -> Unit = {},
    onSubmitTextImport: () -> Unit = {},
    onRecipeLongClick: (Long) -> Unit = {},
    onToggleRecipeSelection: (Long) -> Unit = {},
    onSelectAllRecipes: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onRequestDeleteSelection: () -> Unit = {},
    onDismissDeleteSelection: () -> Unit = {},
    onConfirmDeleteSelection: () -> Unit = {},
    onDeletedRecipesShown: (Set<Long>) -> Unit = {},
    onDeleteSelectionErrorShown: () -> Unit = {},
    onShareSelection: (ShareFormat) -> Unit = {},
    onSelectionShareErrorShown: () -> Unit = {},
    onSelectionPdfSavedShown: () -> Unit = {},
    onFilesImportSummaryShown: () -> Unit = {}
) {
    var addMenuExpanded by remember { mutableStateOf(false) }
    var showWebSearchDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val fileErrorText = stringResource(R.string.recipes_import_file_error)
    LaunchedEffect(uiState.showFileImportError) {
        if (uiState.showFileImportError) {
            snackbarHostState.showSnackbar(fileErrorText)
            onFileImportErrorShown()
        }
    }
    val deletedIds = uiState.deletedRecipeIds
    val deletedText = deletedIds?.let {
        pluralStringResource(R.plurals.recipes_selection_deleted, it.size, it.size)
    }
    LaunchedEffect(deletedIds) {
        if (deletedIds != null && deletedText != null) {
            onDeletedRecipesShown(deletedIds)
            snackbarHostState.showSnackbar(deletedText)
        }
    }
    val deleteErrorText = stringResource(R.string.recipes_selection_delete_error)
    LaunchedEffect(uiState.showDeleteSelectionError) {
        if (uiState.showDeleteSelectionError) {
            onDeleteSelectionErrorShown()
            snackbarHostState.showSnackbar(deleteErrorText)
        }
    }
    val shareError = uiState.selectionShareError
    val shareErrorText = stringResource(
        when (shareError) {
            ShareFormat.PRINT -> R.string.recipes_selection_print_error
            ShareFormat.SAVE_PDF -> R.string.recipes_selection_save_pdf_error
            else -> R.string.recipes_selection_share_error
        }
    )
    LaunchedEffect(shareError) {
        if (shareError != null) {
            onSelectionShareErrorShown()
            snackbarHostState.showSnackbar(shareErrorText)
        }
    }
    val pdfSavedText = stringResource(R.string.recipe_pdf_saved)
    LaunchedEffect(uiState.showSelectionPdfSaved) {
        if (uiState.showSelectionPdfSaved) {
            onSelectionPdfSavedShown()
            snackbarHostState.showSnackbar(pdfSavedText)
        }
    }
    val filesSummary = uiState.filesImportSummary
    val filesSummaryText = filesSummary?.let { filesImportSummaryText(it) }
    LaunchedEffect(filesSummary) {
        if (filesSummary != null && filesSummaryText != null) {
            onFilesImportSummaryShown()
            snackbarHostState.showSnackbar(filesSummaryText)
        }
    }
    BackHandler(enabled = uiState.isSelectionMode, onBack = onClearSelection)
    val haptics = LocalHapticFeedback.current
    val onCardClick: (Long) -> Unit = { recipeId ->
        if (uiState.isSelectionMode) onToggleRecipeSelection(recipeId) else onRecipeClick(recipeId)
    }
    val onCardLongClick: (Long) -> Unit = { recipeId ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onRecipeLongClick(recipeId)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            val showSearch = uiState.hasAnyRecipes || uiState.searchQuery.isNotEmpty() || uiState.selectedTag != null
            if (uiState.isSelectionMode) {
                SelectionBar(
                    selectedCount = uiState.selectedRecipeIds.size,
                    allSelected = uiState.selectedRecipeIds.size == uiState.recipes.size,
                    onClose = onClearSelection,
                    onSelectAll = onSelectAllRecipes,
                    isPreparingShare = uiState.isPreparingSelectionShare,
                    onShare = onShareSelection,
                    onDelete = onRequestDeleteSelection
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showSearch) {
                        SoftTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = if (uiState.searchableCount > 0) {
                                pluralStringResource(
                                    R.plurals.recipes_search_placeholder_count,
                                    uiState.searchableCount,
                                    uiState.searchableCount
                                )
                            } else {
                                stringResource(R.string.recipes_search_placeholder)
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Clear,
                                            contentDescription = stringResource(R.string.recipes_clear_search)
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = CircleShape,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (uiState.hasAnyRecipes) {
                        IconButton(onClick = onToggleViewMode) {
                            // The icon shows the layout the button switches to.
                            val showGrid = uiState.viewMode == RecipeViewMode.LIST
                            Icon(
                                imageVector = if (showGrid) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                                contentDescription = stringResource(
                                    if (showGrid) R.string.recipes_view_grid_cd else R.string.recipes_view_list_cd
                                )
                            )
                        }
                    }
                    IconButton(onClick = onSettingsClick) {
                        BadgedBox(
                            badge = {
                                if (showSettingsBadge) Badge { Text(stringResource(R.string.update_badge)) }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(
                                    if (showSettingsBadge) R.string.settings_open_update_cd else R.string.settings_open_cd
                                )
                            )
                        }
                    }
                }
            }

            // The tag chips are hidden while selecting: changing the filter would hide selected recipes.
            if (showSearch && !uiState.isSelectionMode) {
                if (uiState.availableTags.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.selectedTag == null,
                                onClick = { onTagSelected(null) },
                                label = { Text(stringResource(R.string.recipes_filter_all)) },
                                shape = CircleShape
                            )
                        }
                        items(uiState.availableTags, key = { it }) { tag ->
                            FilterChip(
                                selected = uiState.selectedTag.equals(tag, ignoreCase = true),
                                onClick = { onTagSelected(tag) },
                                label = { Text(tag) },
                                shape = CircleShape
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            val content = when {
                uiState.isLoading -> RecipesContent.LOADING
                uiState.recipes.isEmpty() -> RecipesContent.EMPTY
                uiState.viewMode == RecipeViewMode.GRID -> RecipesContent.GRID
                else -> RecipesContent.LIST
            }
            AnimatedContent(
                targetState = content,
                transitionSpec = { ListMotion.sequencedFade },
                label = "recipesContent",
                modifier = Modifier.weight(1f)
            ) { target ->
                when (target) {
                    RecipesContent.LOADING -> if (uiState.viewMode == RecipeViewMode.GRID) {
                        RecipeGridSkeleton()
                    } else {
                        ListSkeleton(leadingSize = 48.dp, showTrailing = false)
                    }
                    RecipesContent.EMPTY -> {
                        val isFiltered = uiState.hasAnyRecipes
                        EmptyTabContent(
                            icon = Icons.Outlined.RestaurantMenu,
                            title = stringResource(
                                if (isFiltered) R.string.recipes_empty_filtered_title
                                else R.string.recipes_empty_title
                            ),
                            subtitle = stringResource(
                                if (isFiltered) R.string.recipes_empty_filtered_subtitle
                                else R.string.recipes_empty_subtitle
                            ),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    RecipesContent.GRID -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = RecipeGridMinCardWidth),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 96.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(uiState.recipes, key = { it.id }) { recipe ->
                            RecipeGridCard(
                                recipe = recipe,
                                selected = recipe.id == selectedRecipeId,
                                checked = if (uiState.isSelectionMode) recipe.id in uiState.selectedRecipeIds else null,
                                onClick = { onCardClick(recipe.id) },
                                onLongClick = { onCardLongClick(recipe.id) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = ListMotion.fade(),
                                    placementSpec = ListMotion.placement(),
                                    fadeOutSpec = ListMotion.fade()
                                )
                            )
                        }
                    }
                    RecipesContent.LIST -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 96.dp)
                    ) {
                        items(uiState.recipes, key = { it.id }) { recipe ->
                            RecipeListRow(
                                recipe = recipe,
                                selected = recipe.id == selectedRecipeId,
                                checked = if (uiState.isSelectionMode) recipe.id in uiState.selectedRecipeIds else null,
                                onClick = { onCardClick(recipe.id) },
                                onLongClick = { onCardLongClick(recipe.id) },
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

        if (!uiState.isSelectionMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                FloatingActionButton(
                    onClick = { addMenuExpanded = true },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.recipes_add_cd)
                    )
                }

                DropdownMenu(
                    expanded = addMenuExpanded,
                    onDismissRequest = { addMenuExpanded = false },
                    shape = RoundedCornerShape(22.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.recipes_add_manual)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Edit, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            onAddRecipeClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.recipes_add_import)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Link, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            onOpenImportClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.recipes_add_from_text)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.Notes, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            onOpenTextImportClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.recipes_add_import_file)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.FileOpen, contentDescription = null)
                        },
                        enabled = !uiState.isImportingFile,
                        onClick = {
                            addMenuExpanded = false
                            onImportFileClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.recipes_add_web_search)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.TravelExplore, contentDescription = null)
                        },
                        onClick = {
                            addMenuExpanded = false
                            showWebSearchDialog = true
                        }
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
        )
    }

    if (showWebSearchDialog) {
        WebSearchDialog(
            onDismiss = { showWebSearchDialog = false },
            onSearch = { query ->
                showWebSearchDialog = false
                onWebSearch(query)
            }
        )
    }

    if (uiState.showImportDialog) {
        ImportRecipeDialog(
            url = uiState.importUrl,
            isImporting = uiState.isImporting,
            error = uiState.importError,
            onUrlChange = onImportUrlChange,
            onDismiss = onDismissImportDialog,
            onSubmit = onSubmitImport,
            onManualFallback = {
                onDismissImportDialog()
                onAddRecipeClick()
            },
            onTextFallback = onOpenTextImportClick
        )
    }

    if (uiState.showDeleteSelectionDialog) {
        val count = uiState.selectedRecipeIds.size
        AlertDialog(
            onDismissRequest = onDismissDeleteSelection,
            shape = RoundedCornerShape(28.dp),
            title = { Text(pluralStringResource(R.plurals.recipes_selection_delete_title, count, count)) },
            text = { Text(stringResource(R.string.recipes_selection_delete_message)) },
            confirmButton = {
                Button(onClick = onConfirmDeleteSelection, shape = CircleShape) {
                    Text(stringResource(R.string.recipe_detail_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteSelection) {
                    Text(stringResource(R.string.recipe_detail_delete_cancel))
                }
            }
        )
    }

    if (uiState.showTextImportDialog) {
        ImportTextDialog(
            text = uiState.importText,
            isAnalyzing = uiState.isAnalyzingText,
            notRecognized = uiState.textImportNotRecognized,
            onTextChange = onImportTextChange,
            onDismiss = onDismissTextImport,
            onSubmit = onSubmitTextImport,
            onManualFallback = {
                onDismissTextImport()
                onAddRecipeClick()
            }
        )
    }
}

@Composable
private fun ImportTextDialog(
    text: String,
    isAnalyzing: Boolean,
    notRecognized: Boolean,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onManualFallback: () -> Unit
) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.import_text_dialog_title)) },
        text = {
            // Scrolls on small screens, where the keyboard leaves little room under the text field.
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SoftTextField(
                    value = text,
                    onValueChange = onTextChange,
                    placeholder = stringResource(R.string.import_text_placeholder),
                    isError = notRecognized,
                    minLines = 6,
                    maxLines = 12,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(
                    onClick = {
                        scope.launch {
                            val pasted = clipboard.getClipEntry()?.clipData
                                ?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                            if (!pasted.isNullOrBlank()) onTextChange(pasted)
                        }
                    },
                    enabled = !isAnalyzing
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.import_text_paste))
                }
                if (isAnalyzing) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.import_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (notRecognized) {
                    Text(
                        text = stringResource(R.string.import_text_not_recognized),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    TextButton(onClick = onManualFallback) {
                        Text(stringResource(R.string.import_manual_fallback))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !isAnalyzing && text.isNotBlank(),
                shape = CircleShape
            ) {
                Text(stringResource(R.string.import_text_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isAnalyzing) {
                Text(stringResource(R.string.import_cancel))
            }
        }
    )
}

private enum class RecipesContent { LOADING, EMPTY, GRID, LIST }

/** Replaces the search bar while recipes are selected, like the action bar of a photo gallery. */
@Composable
private fun SelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    isPreparingShare: Boolean,
    onShare: (ShareFormat) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.recipes_selection_close_cd)
            )
        }
        Text(
            text = pluralStringResource(R.plurals.recipes_selection_count, selectedCount, selectedCount),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .testTag(RECIPES_SELECTION_COUNT_TAG)
        )
        IconButton(onClick = onSelectAll, enabled = !allSelected) {
            Icon(
                imageVector = Icons.Outlined.SelectAll,
                contentDescription = stringResource(R.string.recipes_selection_select_all_cd)
            )
        }
        RecipeShareMenuButton(
            enabled = true,
            contentDescription = stringResource(R.string.recipes_selection_share_cd),
            onShareClick = onShare,
            isPreparing = isPreparingShare
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.recipes_selection_delete_cd)
            )
        }
    }
}

/** Check mark of a recipe in selection mode: filled when [checked], an empty circle otherwise. */
@Composable
private fun SelectionMark(checked: Boolean, modifier: Modifier = Modifier, onImage: Boolean = false) {
    Icon(
        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
        // The card itself announces its selected state.
        contentDescription = null,
        tint = when {
            checked -> MaterialTheme.colorScheme.primary
            onImage -> Color.White
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
            .size(28.dp)
            .then(
                if (checked) Modifier.background(MaterialTheme.colorScheme.onPrimary, CircleShape) else Modifier
            )
    )
}

const val RECIPES_SELECTION_COUNT_TAG = "recipes_selection_count"

@Composable
private fun filesImportSummaryText(summary: FilesImportSummary): String {
    val imported = pluralStringResource(R.plurals.recipes_import_files_imported, summary.imported, summary.imported)
    val unreadable = pluralStringResource(R.plurals.recipes_import_files_unreadable, summary.unreadable, summary.unreadable)
    return when {
        summary.imported == 0 -> stringResource(R.string.recipes_import_file_error)
        summary.unreadable == 0 -> imported
        else -> stringResource(R.string.recipes_import_files_summary, imported, unreadable)
    }
}

private const val TEXT_MIME_TYPE = "text/plain"

/** One file goes as a plain share, several as a multiple one; both grant read access. */
private fun shareFilesIntent(uris: List<Uri>, mimeType: String): Intent {
    val clip = ClipData.newRawUri(null, uris.first())
    uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
    val intent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    }
    return intent.apply {
        type = mimeType
        clipData = clip
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

@Composable
private fun WebSearchDialog(
    onDismiss: () -> Unit,
    onSearch: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val submit = { if (query.isNotBlank()) onSearch(query.trim()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.web_search_dialog_title)) },
        text = {
            SoftTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.web_search_placeholder, rememberRandomExample(R.array.examples_dishes)),
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = submit, enabled = query.isNotBlank(), shape = CircleShape) {
                Text(stringResource(R.string.web_search_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.import_cancel))
            }
        }
    )
}

@Composable
private fun ImportRecipeDialog(
    url: String,
    isImporting: Boolean,
    error: ImportFailureReason?,
    onUrlChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit,
    onManualFallback: () -> Unit,
    onTextFallback: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text(stringResource(R.string.import_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftTextField(
                    value = url,
                    onValueChange = onUrlChange,
                    placeholder = stringResource(R.string.import_url_placeholder),
                    isError = error != null,
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.import_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (error != null) {
                    val errorRes = error.messageRes()
                    Text(
                        text = stringResource(errorRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    when (error) {
                        ImportFailureReason.INVALID_URL -> Unit
                        ImportFailureReason.SOCIAL_NETWORK,
                        ImportFailureReason.NO_RECIPE_IN_VIDEO -> TextButton(onClick = onTextFallback) {
                            Text(stringResource(R.string.import_text_dialog_title))
                        }
                        else -> TextButton(onClick = onManualFallback) {
                            Text(stringResource(R.string.import_manual_fallback))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !isImporting && url.isNotBlank(),
                shape = CircleShape
            ) {
                Text(stringResource(R.string.import_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isImporting) {
                Text(stringResource(R.string.import_cancel))
            }
        }
    )
}

/**
 * @param selected recipe shown in the detail pane next to the list.
 * @param checked state in selection mode; null outside of it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecipeGridCard(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    checked: Boolean? = null,
    onLongClick: () -> Unit = {}
) {
    val cardShape = RoundedCornerShape(24.dp)
    // A checked card shrinks a little, as in a photo gallery.
    val scale by animateFloatAsState(targetValue = if (checked == true) 0.92f else 1f, label = "recipeCardScale")
    Box(
        modifier = modifier
            .recipeImageSharedBounds(recipe.id, cardShape)
            .fillMaxWidth()
            .aspectRatio(0.82f)
            .scale(scale)
            .clip(cardShape)
            .then(
                if (selected || checked == true) {
                    Modifier.border(3.dp, MaterialTheme.colorScheme.primary, cardShape)
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.recipes_selection_long_click_label)
            )
            .semantics { this.selected = checked ?: selected }
    ) {
        RecipeVisualBackground(
            seed = recipe.id,
            imageUri = recipe.imageUri
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .align(Alignment.BottomCenter)
                .background(recipeTitleScrimBrush())
        )

        Text(
            text = recipe.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp)
        )

        if (checked != null) {
            SelectionMark(
                checked = checked,
                onImage = true,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
        }
    }
}

/** Same parameters as [RecipeGridCard]. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecipeListRow(
    recipe: Recipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    checked: Boolean? = null,
    onLongClick: () -> Unit = {}
) {
    val highlighted = checked ?: selected
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = stringResource(R.string.recipes_selection_long_click_label)
            )
            .semantics { this.selected = highlighted }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .recipeImageSharedBounds(recipe.id, CircleShape)
                .size(48.dp)
                .clip(CircleShape)
        ) {
            RecipeVisualBackground(seed = recipe.id, imageUri = recipe.imageUri)
            if (checked != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    SelectionMark(checked = checked, onImage = true)
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = recipe.title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenEmptyPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenGridPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                hasAnyRecipes = true,
                availableTags = listOf("Rapide", "Végétarien"),
                recipes = listOf(
                    Recipe(id = 1L, title = "Pâtes aux légumes grillés"),
                    Recipe(id = 2L, title = "Quiche lorraine maison"),
                    Recipe(id = 3L, title = "Velouté de potimarron")
                )
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenListPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                hasAnyRecipes = true,
                viewMode = RecipeViewMode.LIST,
                recipes = listOf(
                    Recipe(id = 1L, title = "Pâtes aux légumes grillés"),
                    Recipe(id = 2L, title = "Quiche lorraine maison avec une salade verte et des noix"),
                    Recipe(id = 3L, title = "Velouté de potimarron")
                )
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenSelectionPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                hasAnyRecipes = true,
                recipes = listOf(
                    Recipe(id = 1L, title = "Pâtes aux légumes grillés"),
                    Recipe(id = 2L, title = "Quiche lorraine maison"),
                    Recipe(id = 3L, title = "Velouté de potimarron")
                ),
                selectedRecipeIds = setOf(1L, 3L)
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenSelectionListPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                hasAnyRecipes = true,
                viewMode = RecipeViewMode.LIST,
                recipes = listOf(
                    Recipe(id = 1L, title = "Pâtes aux légumes grillés"),
                    Recipe(id = 2L, title = "Quiche lorraine maison")
                ),
                selectedRecipeIds = setOf(2L),
                showDeleteSelectionDialog = true
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipesScreenTextImportPreview() {
    WeekDishTheme {
        RecipesScreenContent(
            uiState = RecipesUiState(
                showTextImportDialog = true,
                importText = "Crêpes\n250 g de farine\n4 œufs\n50 cl de lait\nMélanger le tout.",
                textImportNotRecognized = false
            ),
            onSearchQueryChange = {},
            onTagSelected = {},
            onRecipeClick = {},
            onAddRecipeClick = {}
        )
    }
}
