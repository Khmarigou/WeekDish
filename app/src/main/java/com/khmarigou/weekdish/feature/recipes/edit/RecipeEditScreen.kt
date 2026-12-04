package com.khmarigou.weekdish.feature.recipes.edit

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.core.net.toUri
import com.khmarigou.weekdish.core.ui.rememberRandomExample
import com.khmarigou.weekdish.core.ui.RecipeVisualBackground
import com.khmarigou.weekdish.core.ui.keyboardAwareContentWindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.core.ui.suggestedTagLabelRes
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun RecipeEditScreen(
    recipeId: Long,
    fromImport: Boolean,
    onBackClick: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipeEditViewModel = koinViewModel(key = "edit_${recipeId}_$fromImport") {
        parametersOf(recipeId, fromImport)
    }
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        viewModel.onCameraResult(success)
    }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onImagePicked(uri?.toString())
    }
    LaunchedEffect(uiState.cameraTargetUri) {
        val target = uiState.cameraTargetUri ?: return@LaunchedEffect
        viewModel.onCameraLaunched()
        try {
            cameraLauncher.launch(target.toUri())
        } catch (_: ActivityNotFoundException) {
            viewModel.onCameraUnavailable()
        }
    }

    LaunchedEffect(uiState.savedRecipeId) {
        val savedId = uiState.savedRecipeId
        if (savedId != null) {
            onSaved(savedId)
        }
    }

    RecipeEditContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onSaveClick = viewModel::onSave,
        onTitleChange = viewModel::onTitleChange,
        onIngredientsTextChange = viewModel::onIngredientsTextChange,
        onStepsTextChange = viewModel::onStepsTextChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onIncrementServings = viewModel::onIncrementServings,
        onDecrementServings = viewModel::onDecrementServings,
        onPrepTimeChange = viewModel::onPrepTimeChange,
        onCookTimeChange = viewModel::onCookTimeChange,
        onToggleTag = viewModel::onToggleTag,
        onCustomTagInputChange = viewModel::onCustomTagInputChange,
        onAddCustomTag = viewModel::onAddCustomTag,
        modifier = modifier,
        onSaveErrorShown = viewModel::onSaveErrorShown,
        onTakePhoto = viewModel::onTakePhoto,
        onPickFromGallery = {
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemoveImage = viewModel::onRemoveImage,
        onImageErrorShown = viewModel::onImageErrorShown
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditContent(
    uiState: RecipeEditUiState,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onTitleChange: (String) -> Unit,
    onIngredientsTextChange: (String) -> Unit,
    onStepsTextChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onIncrementServings: () -> Unit,
    onDecrementServings: () -> Unit,
    onPrepTimeChange: (String) -> Unit,
    onCookTimeChange: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onCustomTagInputChange: (String) -> Unit,
    onAddCustomTag: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveErrorShown: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    onPickFromGallery: () -> Unit = {},
    onRemoveImage: () -> Unit = {},
    onImageErrorShown: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val saveErrorText = stringResource(R.string.recipe_edit_save_error)
    LaunchedEffect(uiState.showSaveError) {
        if (uiState.showSaveError) {
            snackbarHostState.showSnackbar(saveErrorText)
            onSaveErrorShown()
        }
    }
    val imageErrorText = stringResource(R.string.recipe_edit_photo_error)
    LaunchedEffect(uiState.showImageError) {
        if (uiState.showImageError) {
            snackbarHostState.showSnackbar(imageErrorText)
            onImageErrorShown()
        }
    }
    var showPhotoSheet by rememberSaveable { mutableStateOf(false) }
    if (showPhotoSheet) {
        PhotoSourceSheet(
            hasImage = !uiState.imageUri.isNullOrBlank(),
            onDismiss = { showPhotoSheet = false },
            onTakePhoto = {
                showPhotoSheet = false
                onTakePhoto()
            },
            onPickFromGallery = {
                showPhotoSheet = false
                onPickFromGallery()
            },
            onRemoveImage = {
                showPhotoSheet = false
                onRemoveImage()
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = keyboardAwareContentWindowInsets(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isEditMode) R.string.recipe_edit_existing_title
                            else R.string.recipe_edit_new_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.recipe_detail_back_cd)
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onSaveClick,
                        enabled = !uiState.isSaving && !uiState.isLoading,
                        shape = CircleShape,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(stringResource(R.string.recipe_edit_save))
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val suggestedTags = suggestedTagLabelRes.map { stringResource(it) }
            val allTagChoices = (suggestedTags + uiState.existingTags + uiState.selectedTags)
                .distinctBy { it.lowercase() }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .centeredMaxWidth(ContentWidth.Form)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                RecipePhotoHeader(
                    imageUri = uiState.imageUri,
                    isImporting = uiState.isImportingImage,
                    onClick = { showPhotoSheet = true }
                )

                SoftTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    placeholder = stringResource(R.string.recipe_edit_title_placeholder),
                    isError = uiState.showTitleError,
                    supportingText = if (uiState.showTitleError) {
                        { Text(stringResource(R.string.recipe_edit_title_error)) }
                    } else null,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.recipe_edit_ingredients_section),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SoftTextField(
                        value = uiState.ingredientsText,
                        onValueChange = onIngredientsTextChange,
                        placeholder = stringResource(R.string.recipe_edit_ingredients_hint, rememberRandomExample(R.array.examples_ingredient_lines)),
                        minLines = 4,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.recipe_edit_steps_section),
                        style = MaterialTheme.typography.titleMedium
                    )
                    SoftTextField(
                        value = uiState.stepsText,
                        onValueChange = onStepsTextChange,
                        placeholder = stringResource(R.string.recipe_edit_steps_hint),
                        minLines = 5,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    modifier = Modifier.padding(top = 8.dp)
                )

                SecondaryDetailsSection(
                    baseServings = uiState.baseServings,
                    prepTimeText = uiState.prepTimeText,
                    cookTimeText = uiState.cookTimeText,
                    allTagChoices = allTagChoices,
                    selectedTags = uiState.selectedTags,
                    customTagInput = uiState.customTagInput,
                    description = uiState.description,
                    onIncrementServings = onIncrementServings,
                    onDecrementServings = onDecrementServings,
                    onPrepTimeChange = onPrepTimeChange,
                    onCookTimeChange = onCookTimeChange,
                    onToggleTag = onToggleTag,
                    onCustomTagInputChange = onCustomTagInputChange,
                    onAddCustomTag = onAddCustomTag,
                    onDescriptionChange = onDescriptionChange
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SecondaryDetailsSection(
    baseServings: Int,
    prepTimeText: String,
    cookTimeText: String,
    allTagChoices: List<String>,
    selectedTags: List<String>,
    customTagInput: String,
    description: String,
    onIncrementServings: () -> Unit,
    onDecrementServings: () -> Unit,
    onPrepTimeChange: (String) -> Unit,
    onCookTimeChange: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onCustomTagInputChange: (String) -> Unit,
    onAddCustomTag: () -> Unit,
    onDescriptionChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(R.string.recipe_edit_details_section),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.weight(1.1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.recipe_edit_servings_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDecrementServings,
                            enabled = baseServings > 1
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.recipe_detail_decrease_servings_cd)
                            )
                        }
                        Text(
                            text = baseServings.toString(),
                            style = MaterialTheme.typography.titleMedium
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

            SoftTextField(
                value = prepTimeText,
                onValueChange = onPrepTimeChange,
                placeholder = stringResource(R.string.recipe_edit_prep_minutes_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(0.75f)
            )

            SoftTextField(
                value = cookTimeText,
                onValueChange = onCookTimeChange,
                placeholder = stringResource(R.string.recipe_edit_cook_minutes_label),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.weight(0.75f)
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            allTagChoices.forEach { tag ->
                val selected = selectedTags.any { it.equals(tag, ignoreCase = true) }
                FilterChip(
                    selected = selected,
                    onClick = { onToggleTag(tag) },
                    label = { Text(tag) },
                    shape = CircleShape
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftTextField(
                value = customTagInput,
                onValueChange = onCustomTagInputChange,
                placeholder = stringResource(R.string.recipe_edit_custom_tag_placeholder),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(
                onClick = onAddCustomTag,
                enabled = customTagInput.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.recipe_edit_add_tag_cd)
                )
            }
        }

        SoftTextField(
            value = description,
            onValueChange = onDescriptionChange,
            placeholder = stringResource(R.string.recipe_edit_description_placeholder),
            minLines = 2,
            maxLines = 4,
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Photo at the top of the form, always shown: tapping it offers the camera, the gallery or removal. */
@Composable
private fun RecipePhotoHeader(
    imageUri: String?,
    isImporting: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasImage = !imageUri.isNullOrBlank()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(28.dp))
            .clickable(
                enabled = !isImporting,
                onClickLabel = stringResource(R.string.recipe_edit_photo_change_cd),
                onClick = onClick
            )
            .testTag(RECIPE_PHOTO_TAG)
    ) {
        RecipeVisualBackground(
            seed = PHOTO_PLACEHOLDER_SEED,
            imageUri = imageUri,
            contentDescription = if (hasImage) stringResource(R.string.recipe_edit_photo_cd) else null,
            modifier = Modifier.fillMaxSize()
        )
        if (hasImage) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = Icons.Rounded.PhotoCamera, contentDescription = null)
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.AddAPhoto, contentDescription = null)
                    Text(
                        text = stringResource(R.string.recipe_edit_photo_add),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        if (isImporting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSourceSheet(
    hasImage: Boolean,
    onDismiss: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRemoveImage: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 16.dp)) {
            PhotoSourceRow(Icons.Rounded.PhotoCamera, stringResource(R.string.recipe_edit_photo_camera), onTakePhoto)
            PhotoSourceRow(Icons.Rounded.PhotoLibrary, stringResource(R.string.recipe_edit_photo_gallery), onPickFromGallery)
            if (hasImage) {
                PhotoSourceRow(Icons.Outlined.Delete, stringResource(R.string.recipe_edit_photo_remove), onRemoveImage)
            }
        }
    }
}

@Composable
private fun PhotoSourceRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}

const val RECIPE_PHOTO_TAG = "recipe_photo"
private const val PHOTO_PLACEHOLDER_SEED = 0L

@Preview(showBackground = true)
@Composable
private fun RecipeEditPreview() {
    WeekDishTheme {
        RecipeEditContent(
            uiState = RecipeEditUiState(
                title = "Crêpes maison",
                ingredientsText = "250 g de farine\n4 œufs\n50 cl de lait\n1 pincée de sel",
                stepsText = "Mélanger la farine et les œufs.\nIncorporer le lait progressivement.\nCuire à la poêle.",
                selectedTags = listOf("Rapide")
            ),
            onBackClick = {},
            onSaveClick = {},
            onTitleChange = {},
            onIngredientsTextChange = {},
            onStepsTextChange = {},
            onDescriptionChange = {},
            onIncrementServings = {},
            onDecrementServings = {},
            onPrepTimeChange = {},
            onCookTimeChange = {},
            onToggleTag = {},
            onCustomTagInputChange = {},
            onAddCustomTag = {}
        )
    }
}
