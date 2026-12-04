package com.khmarigou.weekdish.feature.recipes.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import android.content.ClipData
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import com.khmarigou.weekdish.domain.repository.RecipePdfExporter
import com.khmarigou.weekdish.domain.repository.RecipeSharing
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.print.PdfPrintAdapter
import com.khmarigou.weekdish.core.print.RecipePlainText
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.RecipeVisualBackground
import com.khmarigou.weekdish.core.ui.SkeletonBlock
import com.khmarigou.weekdish.core.ui.SkeletonLine
import com.khmarigou.weekdish.core.ui.formatIngredientMeasure
import com.khmarigou.weekdish.core.ui.isWrittenOut
import com.khmarigou.weekdish.core.ui.unitLabel
import com.khmarigou.weekdish.core.ui.recipeImageSharedBounds
import com.khmarigou.weekdish.core.ui.recipeTitleScrimBrush
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeStep
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RecipeDetailScreen(
    recipeId: Long,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    initialServings: Int = 0,
    /** Shown next to the recipe list on a tablet: no back arrow, pane background. */
    inPane: Boolean = false,
    viewModel: RecipeDetailViewModel = koinViewModel(key = "detail_${recipeId}_$initialServings") {
        parametersOf(recipeId, initialServings)
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val share by viewModel.share.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val chooserTitle = stringResource(R.string.recipe_share_chooser, share.title)
    val savePdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(RecipePdfExporter.MIME_TYPE)
    ) { destination ->
        destination?.let { viewModel.onSavePdf(it.toString()) }
    }
    LaunchedEffect(share.fileUri) {
        val ready = share
        val readyUri = ready.fileUri ?: return@LaunchedEffect
        viewModel.onShareLaunched()
        if (ready.format == ShareFormat.PRINT) {
            PdfPrintAdapter.print(context, readyUri, jobName = ready.title)
            return@LaunchedEffect
        }
        val fileUri = readyUri.toUri()
        val send = Intent(Intent.ACTION_SEND).apply {
            type = when (ready.format) {
                ShareFormat.WEEKDISH_FILE -> RecipeSharing.MIME_TYPE
                ShareFormat.PDF, ShareFormat.PRINT, ShareFormat.SAVE_PDF -> RecipePdfExporter.MIME_TYPE
                ShareFormat.TEXT -> TEXT_MIME_TYPE
            }
            putExtra(Intent.EXTRA_STREAM, fileUri)
            clipData = ClipData.newRawUri(null, fileUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onBackClick()
        }
    }

    RecipeDetailContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onEditClick = { onEditClick(recipeId) },
        onDeleteClick = viewModel::onRequestDelete,
        onDismissDelete = viewModel::onDismissDelete,
        onConfirmDelete = viewModel::onConfirmDelete,
        onIncrementServings = viewModel::onIncrementServings,
        onDecrementServings = viewModel::onDecrementServings,
        modifier = modifier,
        recipeId = recipeId,
        onShareClick = { format ->
            when (format) {
                ShareFormat.SAVE_PDF -> viewModel.pdfFileName()?.let(savePdfLauncher::launch)
                ShareFormat.TEXT -> viewModel.textContent()?.let { content ->
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = TEXT_MIME_TYPE
                        putExtra(Intent.EXTRA_SUBJECT, content.title)
                        putExtra(Intent.EXTRA_TEXT, RecipePlainText.format(content, resources))
                    }
                    context.startActivity(
                        Intent.createChooser(send, resources.getString(R.string.recipe_share_chooser, content.title))
                    )
                }
                else -> viewModel.onShare(format)
            }
        },
        inPane = inPane,
        isPreparingShare = share.isPreparing,
        showShareError = share.showError,
        shareErrorFormat = share.format,
        onShareErrorShown = viewModel::onShareErrorShown,
        showPdfSaved = share.showPdfSaved,
        onPdfSavedShown = viewModel::onPdfSavedShown
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailContent(
    uiState: RecipeDetailUiState,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onIncrementServings: () -> Unit,
    onDecrementServings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Known before the recipe loads, so the shared header can take part in the opening transition. */
    recipeId: Long = uiState.recipe?.id ?: 0L,
    onShareClick: (ShareFormat) -> Unit = {},
    inPane: Boolean = false,
    isPreparingShare: Boolean = false,
    showShareError: Boolean = false,
    shareErrorFormat: ShareFormat = ShareFormat.WEEKDISH_FILE,
    onShareErrorShown: () -> Unit = {},
    showPdfSaved: Boolean = false,
    onPdfSavedShown: () -> Unit = {}
) {
    val recipe = uiState.recipe
    val snackbarHostState = remember { SnackbarHostState() }
    var showFocusMode by rememberSaveable { mutableStateOf(false) }
    val shareErrorText = stringResource(
        when (shareErrorFormat) {
            ShareFormat.PRINT -> R.string.recipe_print_error
            ShareFormat.SAVE_PDF -> R.string.recipe_save_pdf_error
            ShareFormat.WEEKDISH_FILE, ShareFormat.PDF, ShareFormat.TEXT -> R.string.recipe_share_error
        }
    )
    val pdfSavedText = stringResource(R.string.recipe_pdf_saved)
    LaunchedEffect(showPdfSaved) {
        if (showPdfSaved) {
            snackbarHostState.showSnackbar(pdfSavedText)
            onPdfSavedShown()
        }
    }
    LaunchedEffect(showShareError) {
        if (showShareError) {
            snackbarHostState.showSnackbar(shareErrorText)
            onShareErrorShown()
        }
    }
    // One header instance moves from the loading layout to the loaded one, so the shared image
    // transition started from the recipe card is not interrupted when the data arrives.
    val header = remember(recipeId) {
        movableContentOf { headerRecipe: Recipe? -> RecipeHeader(recipeId = recipeId, recipe = headerRecipe) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (inPane) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    if (!inPane) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.recipe_detail_back_cd)
                            )
                        }
                    }
                },
                colors = if (inPane) {
                    TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                } else {
                    TopAppBarDefaults.topAppBarColors()
                },
                actions = {
                    if (recipe != null) {
                        ShareMenuButton(enabled = !isPreparingShare, onShareClick = onShareClick)
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(R.string.recipe_detail_edit_cd)
                            )
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.recipe_detail_delete_cd)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .centeredMaxWidth(ContentWidth.Form)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    header(null)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonLine(width = 320.dp)
                        SkeletonLine(width = 280.dp)
                        SkeletonLine(width = 200.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { SkeletonBlock(modifier = Modifier.size(width = 96.dp, height = 32.dp), shape = CircleShape) }
                    }
                    SkeletonBlock(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(24.dp)
                    )
                }
            }
            recipe == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(R.string.recipe_detail_not_found))
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .centeredMaxWidth(ContentWidth.Form)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    header(recipe)

                    if (recipe.description.isNotBlank()) {
                        Text(
                            text = recipe.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (recipe.prepTimeMinutes > 0 || recipe.cookTimeMinutes > 0 || recipe.tags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (recipe.prepTimeMinutes > 0) {
                                AssistChip(
                                    onClick = {},
                                    shape = CircleShape,
                                    label = {
                                        Text(stringResource(R.string.recipe_detail_prep_time, recipe.prepTimeMinutes))
                                    }
                                )
                            }
                            if (recipe.cookTimeMinutes > 0) {
                                AssistChip(
                                    onClick = {},
                                    shape = CircleShape,
                                    label = {
                                        Text(stringResource(R.string.recipe_detail_cook_time, recipe.cookTimeMinutes))
                                    }
                                )
                            }
                            recipe.tags.forEach { tag ->
                                AssistChip(
                                    onClick = {},
                                    shape = CircleShape,
                                    label = { Text(tag) }
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.recipe_detail_servings_label),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onDecrementServings,
                                    enabled = uiState.desiredServings > 1
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = stringResource(R.string.recipe_detail_decrease_servings_cd)
                                    )
                                }
                                Text(
                                    text = uiState.desiredServings.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(onClick = onIncrementServings) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.recipe_detail_increase_servings_cd)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.recipe_detail_ingredients_section),
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (uiState.scaledIngredients.isEmpty()) {
                        Text(
                            text = stringResource(R.string.recipe_detail_no_ingredients),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                                uiState.scaledIngredients.forEachIndexed { index, item ->
                                    Text(
                                        text = item.displayLine(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                    if (index < uiState.scaledIngredients.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.recipe_detail_steps_section),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (recipe.steps.isNotEmpty()) {
                            IconButton(onClick = { showFocusMode = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Fullscreen,
                                    contentDescription = stringResource(R.string.recipe_focus_open_cd)
                                )
                            }
                        }
                    }
                    if (recipe.steps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.recipe_detail_no_steps),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            recipe.steps.forEach { step ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 9.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Text(
                                        text = step.instruction,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        }
                    }
                    val sourceUrl = recipe.sourceUrl
                    if (!sourceUrl.isNullOrBlank()) {
                        val uriHandler = LocalUriHandler.current
                        AssistChip(
                            onClick = { runCatching { uriHandler.openUri(sourceUrl) } },
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(stringResource(R.string.recipe_detail_source_label)) }
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showFocusMode && recipe != null && recipe.steps.isNotEmpty()) {
        PreparationFocusDialog(
            steps = recipe.steps,
            ingredients = uiState.scaledIngredients,
            servings = uiState.desiredServings,
            onClose = { showFocusMode = false }
        )
    }

    if (uiState.showDeleteDialog && recipe != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(stringResource(R.string.recipe_detail_delete_title)) },
            text = { Text(stringResource(R.string.recipe_detail_delete_message, recipe.title)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(stringResource(R.string.recipe_detail_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(stringResource(R.string.recipe_detail_delete_cancel))
                }
            }
        )
    }
}

/** "300 g · Farine (tamisée)" or "4 Œufs", as listed in the recipe and in the focus mode. */
@Composable
internal fun ScaledIngredientUi.displayLine(): String {
    val measure = formatIngredientMeasure(
        quantity = quantity,
        unit = unit,
        unitLabel = unitLabel(unit, quantity)
    )
    return buildString {
        if (measure.isNotEmpty()) {
            append(measure)
            append(if (unit.isWrittenOut()) " · " else " ")
        }
        append(name)
        if (!note.isNullOrBlank()) {
            append(" (")
            append(note)
            append(")")
        }
    }
}

private val headerShape = RoundedCornerShape(28.dp)

/** Hero image with the title; an empty tinted block while the recipe is loading. */
@Composable
private fun RecipeHeader(recipeId: Long, recipe: Recipe?) {
    Box(
        modifier = Modifier
            .recipeImageSharedBounds(recipeId, headerShape)
            .fillMaxWidth()
            .height(190.dp)
            .clip(headerShape)
    ) {
        if (recipe == null) {
            SkeletonBlock(modifier = Modifier.fillMaxSize(), shape = RectangleShape)
        } else {
            RecipeVisualBackground(
                seed = recipe.id,
                imageUri = recipe.imageUri,
                contentDescription = recipe.title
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
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            )
        }
    }
}

private const val TEXT_MIME_TYPE = "text/plain"

/** Share opens a choice: a file for another WeekDish, a PDF to send or save, plain text, or printing. */
@Composable
private fun ShareMenuButton(
    enabled: Boolean,
    onShareClick: (ShareFormat) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = stringResource(R.string.recipe_detail_share_cd)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(22.dp)
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recipe_share_menu_weekdish_file)) },
                leadingIcon = { Icon(imageVector = Icons.Outlined.RestaurantMenu, contentDescription = null) },
                onClick = {
                    expanded = false
                    onShareClick(ShareFormat.WEEKDISH_FILE)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recipe_share_menu_pdf)) },
                leadingIcon = { Icon(imageVector = Icons.Outlined.PictureAsPdf, contentDescription = null) },
                onClick = {
                    expanded = false
                    onShareClick(ShareFormat.PDF)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recipe_share_menu_text)) },
                leadingIcon = { Icon(imageVector = Icons.AutoMirrored.Outlined.Notes, contentDescription = null) },
                onClick = {
                    expanded = false
                    onShareClick(ShareFormat.TEXT)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recipe_share_menu_save_pdf)) },
                leadingIcon = { Icon(imageVector = Icons.Outlined.FileDownload, contentDescription = null) },
                onClick = {
                    expanded = false
                    onShareClick(ShareFormat.SAVE_PDF)
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.recipe_share_menu_print)) },
                leadingIcon = { Icon(imageVector = Icons.Outlined.Print, contentDescription = null) },
                onClick = {
                    expanded = false
                    onShareClick(ShareFormat.PRINT)
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RecipeDetailPreview() {
    WeekDishTheme {
        RecipeDetailContent(
            uiState = RecipeDetailUiState(
                isLoading = false,
                desiredServings = 6,
                recipe = Recipe(
                    id = 1L,
                    title = "Quiche aux légumes",
                    description = "Idéale pour un dîner rapide.",
                    baseServings = 4,
                    prepTimeMinutes = 15,
                    cookTimeMinutes = 30,
                    tags = listOf("Rapide", "Végétarien"),
                    steps = listOf(
                        RecipeStep(1L, 1, "Préchauffer le four à 180 °C."),
                        RecipeStep(2L, 2, "Mélanger les œufs et la crème, puis verser sur la pâte.")
                    )
                ),
                scaledIngredients = listOf(
                    ScaledIngredientUi("Farine", 300.0, MeasurementUnit.GRAM, null),
                    ScaledIngredientUi("Œufs", 4.5, MeasurementUnit.PIECE, null),
                    ScaledIngredientUi("Sel", null, MeasurementUnit.PINCH, "au goût")
                )
            ),
            onBackClick = {},
            onEditClick = {},
            onDeleteClick = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onIncrementServings = {},
            onDecrementServings = {}
        )
    }
}
