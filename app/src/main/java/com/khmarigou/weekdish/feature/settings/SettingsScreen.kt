package com.khmarigou.weekdish.feature.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.core.ui.rememberRandomExample
import com.khmarigou.weekdish.core.ui.keyboardAwareContentWindowInsets
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.feature.donation.DonateButton
import com.khmarigou.weekdish.feature.donation.donationsAvailable
import com.khmarigou.weekdish.core.ui.ContentWidth
import com.khmarigou.weekdish.core.ui.centeredMaxWidth
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SoftTextField
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.repository.AppLanguage
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import com.khmarigou.weekdish.domain.update.UpdateState
import org.koin.androidx.compose.koinViewModel

/** Callbacks of the settings screen; file pickers stay in the stateful wrapper. */
data class SettingsActions(
    val onBackClick: () -> Unit = {},
    val onAboutClick: () -> Unit = {},
    val onWhatsNewClick: () -> Unit = {},
    val onTagsClick: () -> Unit = {},
    val onThemeModeChange: (ThemeMode) -> Unit = {},
    val onDynamicColorChange: (Boolean) -> Unit = {},
    val onLanguageChange: (AppLanguage) -> Unit = {},
    val onTabVisibilityChange: (OptionalTab, Boolean) -> Unit = { _, _ -> },
    val onIncrementDefaultServings: () -> Unit = {},
    val onDecrementDefaultServings: () -> Unit = {},
    val onSearchSiteInputChange: (String) -> Unit = {},
    val onAddSearchSite: () -> Unit = {},
    val onRemoveSearchSite: (String) -> Unit = {},
    val onResetSearchSites: () -> Unit = {},
    val onExportClick: () -> Unit = {},
    val onImportClick: () -> Unit = {},
    val onConfirmImport: () -> Unit = {},
    val onDismissImport: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onCheckUpdatesChange: (Boolean) -> Unit = {},
    val onDownloadUpdate: (AvailableUpdate) -> Unit = {}
)

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    onAboutClick: () -> Unit = {},
    onWhatsNewClick: () -> Unit = {},
    onTagsClick: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)
    ) { uri -> uri?.let { viewModel.onExportTo(it.toString()) } }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.onImportFileChosen(it.toString()) } }

    val updateState = uiState.updates.state
    LaunchedEffect(updateState) {
        if (updateState is UpdateState.Available && !updateState.seen) viewModel.onUpdateShown(updateState.update.version)
    }

    val startUpdate = rememberUpdateStarter()
    val backupFilePrefix = stringResource(R.string.settings_export_file_prefix)
    val actions = remember(viewModel, onBackClick, onAboutClick, onWhatsNewClick, onTagsClick, backupFilePrefix, startUpdate) {
        SettingsActions(
            onBackClick = onBackClick,
            onAboutClick = onAboutClick,
            onWhatsNewClick = onWhatsNewClick,
            onTagsClick = onTagsClick,
            onThemeModeChange = viewModel::onThemeModeChange,
            onDynamicColorChange = viewModel::onDynamicColorChange,
            onLanguageChange = viewModel::onLanguageChange,
            onTabVisibilityChange = viewModel::onTabVisibilityChange,
            onIncrementDefaultServings = viewModel::onIncrementDefaultServings,
            onDecrementDefaultServings = viewModel::onDecrementDefaultServings,
            onSearchSiteInputChange = viewModel::onSearchSiteInputChange,
            onAddSearchSite = viewModel::onAddSearchSite,
            onRemoveSearchSite = viewModel::onRemoveSearchSite,
            onResetSearchSites = viewModel::onResetSearchSites,
            onExportClick = { exportLauncher.launch(viewModel.exportFileName(backupFilePrefix)) },
            // Zip archives, plus the plain JSON backups of older versions; some file managers label
            // them as plain text or a generic binary.
            onImportClick = { importLauncher.launch(BACKUP_IMPORT_MIME_TYPES) },
            onConfirmImport = viewModel::onConfirmImport,
            onDismissImport = viewModel::onDismissImport,
            onMessageShown = viewModel::onMessageShown,
            onCheckUpdatesChange = viewModel::onCheckUpdatesChange,
            onDownloadUpdate = startUpdate
        )
    }
    SettingsScreenContent(
        uiState = uiState,
        actions = actions,
        isDynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
        appVersion = rememberAppVersion(),
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    actions: SettingsActions,
    isDynamicColorAvailable: Boolean,
    appVersion: String,
    modifier: Modifier = Modifier,
    /** Hidden in release builds while the donation link is provisional. */
    showDonation: Boolean = donationsAvailable()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val messageText = uiState.message?.let { stringResource(it.textRes()) }
    LaunchedEffect(uiState.message) {
        if (messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            actions.onMessageShown()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = keyboardAwareContentWindowInsets(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
                .verticalScroll(rememberScrollState())
                .centeredMaxWidth(ContentWidth.Form)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val updateState = uiState.updates.state
            if (updateState is UpdateState.Available) {
                UpdateCard(
                    update = updateState.update,
                    onDownloadClick = { actions.onDownloadUpdate(updateState.update) }
                )
            }

            SettingsSection(titleRes = R.string.settings_section_appearance) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.bodyLarge
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = uiState.settings.themeMode == mode,
                            onClick = { actions.onThemeModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)
                        ) {
                            Text(stringResource(mode.labelRes()))
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.bodyLarge
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    AppLanguage.entries.forEachIndexed { index, language ->
                        SegmentedButton(
                            selected = uiState.language == language,
                            onClick = { actions.onLanguageChange(language) },
                            shape = SegmentedButtonDefaults.itemShape(index, AppLanguage.entries.size)
                        ) {
                            Text(stringResource(language.labelRes()))
                        }
                    }
                }
                if (isDynamicColorAvailable) {
                    SwitchRow(
                        title = stringResource(R.string.settings_dynamic_color),
                        subtitle = stringResource(R.string.settings_dynamic_color_hint),
                        checked = uiState.settings.dynamicColor,
                        onCheckedChange = actions.onDynamicColorChange
                    )
                }
            }

            SettingsSection(titleRes = R.string.settings_section_tabs) {
                SwitchRow(
                    title = stringResource(R.string.nav_recipes),
                    subtitle = stringResource(R.string.settings_tab_recipes_hint),
                    checked = true,
                    onCheckedChange = {},
                    enabled = false
                )
                OptionalTab.entries.forEach { tab ->
                    SwitchRow(
                        title = stringResource(tab.labelRes()),
                        subtitle = stringResource(tab.hintRes()),
                        checked = uiState.settings.isTabVisible(tab),
                        onCheckedChange = { visible -> actions.onTabVisibilityChange(tab, visible) }
                    )
                }
            }

            SettingsSection(titleRes = R.string.settings_section_recipes) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(role = Role.Button, onClick = actions.onTagsClick),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = stringResource(R.string.tags_title), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = stringResource(R.string.settings_tags_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Servings only matter to the planner.
            if (uiState.settings.isTabVisible(OptionalTab.PLANNER)) SettingsSection(titleRes = R.string.settings_section_planner) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_default_servings),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.settings_default_servings_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = actions.onDecrementDefaultServings,
                        enabled = uiState.settings.defaultServings > 1
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.settings_decrease_servings_cd)
                        )
                    }
                    Text(
                        text = uiState.settings.defaultServings.toString(),
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = actions.onIncrementDefaultServings) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.settings_increase_servings_cd)
                        )
                    }
                }
            }

            SettingsSection(titleRes = R.string.settings_section_search) {
                Text(
                    text = stringResource(R.string.settings_search_sites_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Read from the configuration so that the default sites change with the language.
                    uiState.settings.recipeSearchSites(LocalConfiguration.current.locales[0].language).forEach { site ->
                        InputChip(
                            selected = false,
                            onClick = { actions.onRemoveSearchSite(site) },
                            label = { Text(site) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.settings_search_site_remove_cd, site),
                                    modifier = Modifier.size(InputChipDefaults.IconSize)
                                )
                            },
                            shape = CircleShape
                        )
                    }
                }
                SoftTextField(
                    value = uiState.searchSiteInput,
                    onValueChange = actions.onSearchSiteInputChange,
                    placeholder = stringResource(R.string.settings_search_site_placeholder, rememberRandomExample(R.array.examples_recipe_sites)),
                    singleLine = true,
                    shape = CircleShape,
                    trailingIcon = {
                        if (uiState.searchSiteInput.isNotBlank()) {
                            IconButton(onClick = actions.onAddSearchSite) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.settings_search_site_add_cd)
                                )
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { actions.onAddSearchSite() }),
                    modifier = Modifier.fillMaxWidth()
                )
                TextButton(onClick = actions.onResetSearchSites) {
                    Text(stringResource(R.string.settings_search_sites_reset))
                }
            }

            SettingsSection(titleRes = R.string.settings_section_data) {
                Text(
                    text = stringResource(R.string.settings_backup_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(
                    onClick = actions.onExportClick,
                    enabled = !uiState.isBackupInProgress,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.FileUpload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_export))
                }
                FilledTonalButton(
                    onClick = actions.onImportClick,
                    enabled = !uiState.isBackupInProgress,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(imageVector = Icons.Outlined.FileDownload, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.settings_import))
                }
                if (uiState.isBackupInProgress) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_backup_in_progress),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (showDonation) {
                SettingsSection(titleRes = R.string.support_section_title) {
                    Text(
                        text = stringResource(R.string.support_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DonateButton()
                }
            }

            SettingsSection(titleRes = R.string.settings_section_about) {
                Text(
                    text = stringResource(R.string.settings_about_title, appVersion),
                    style = MaterialTheme.typography.titleMedium
                )
                val uriHandler = LocalUriHandler.current
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = actions.onAboutClick) {
                        Text(stringResource(R.string.settings_about_more))
                    }
                    TextButton(onClick = actions.onWhatsNewClick) {
                        Icon(
                            imageVector = Icons.Outlined.NewReleases,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_whats_new))
                    }
                    TextButton(onClick = { uriHandler.openUri(SourceCodeLink.URL) }) {
                        Icon(
                            imageVector = Icons.Outlined.Code,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_source_code))
                    }
                }
                if (uiState.updates.isSupported) {
                    SwitchRow(
                        title = stringResource(R.string.settings_check_updates),
                        subtitle = stringResource(R.string.settings_check_updates_hint),
                        checked = uiState.updates.checkEnabled,
                        onCheckedChange = actions.onCheckUpdatesChange
                    )
                }
            }
        }
    }

    if (uiState.pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = actions.onDismissImport,
            title = { Text(stringResource(R.string.settings_import_confirm_title)) },
            text = { Text(stringResource(R.string.settings_import_confirm_message)) },
            confirmButton = {
                TextButton(onClick = actions.onConfirmImport) {
                    Text(stringResource(R.string.settings_import_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onDismissImport) {
                    Text(stringResource(R.string.settings_import_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(@StringRes titleRes: Int, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun rememberAppVersion(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty()
    }
}

private const val BACKUP_MIME_TYPE = "application/zip"
private val BACKUP_IMPORT_MIME_TYPES = arrayOf(
    BACKUP_MIME_TYPE,
    "application/x-zip-compressed",
    "application/json",
    "text/plain",
    "application/octet-stream"
)

@StringRes
private fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.settings_language_system
    AppLanguage.FRENCH -> R.string.settings_language_french
    AppLanguage.ENGLISH -> R.string.settings_language_english
}

@StringRes
private fun OptionalTab.labelRes(): Int = when (this) {
    OptionalTab.PLANNER -> R.string.nav_planner
    OptionalTab.SHOPPING -> R.string.nav_shopping
    OptionalTab.PANTRY -> R.string.nav_pantry
}

@StringRes
private fun OptionalTab.hintRes(): Int = when (this) {
    OptionalTab.PLANNER -> R.string.settings_tab_planner_hint
    OptionalTab.SHOPPING -> R.string.settings_tab_shopping_hint
    OptionalTab.PANTRY -> R.string.settings_tab_pantry_hint
}

private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}

@StringRes
private fun SettingsMessage.textRes(): Int = when (this) {
    SettingsMessage.EXPORTED -> R.string.settings_message_exported
    SettingsMessage.IMPORTED -> R.string.settings_message_imported
    SettingsMessage.INVALID_BACKUP -> R.string.settings_message_invalid_backup
    SettingsMessage.INVALID_SITE -> R.string.settings_message_invalid_site
    SettingsMessage.ERROR -> R.string.settings_message_error
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun SettingsScreenPreview() {
    WeekDishTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                settings = AppSettings(themeMode = ThemeMode.DARK, defaultServings = 3, hiddenTabs = setOf(OptionalTab.PANTRY)),
                updates = UpdatesUiState(
                    isSupported = true,
                    checkEnabled = true,
                    state = UpdateState.Available(AvailableUpdate("1.3.0", ""), seen = false)
                )
            ),
            actions = SettingsActions(),
            isDynamicColorAvailable = true,
            appVersion = "1.0"
        )
    }
}
