package com.khmarigou.weekdish.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.data.backup.BackupFileGateway
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import com.khmarigou.weekdish.domain.repository.AppLanguage
import com.khmarigou.weekdish.domain.repository.AppLanguageRepository
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.domain.repository.UpdateRepository
import com.khmarigou.weekdish.domain.update.UpdateState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

enum class SettingsMessage { EXPORTED, IMPORTED, INVALID_BACKUP, INVALID_SITE, ERROR }

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val language: AppLanguage = AppLanguage.SYSTEM,
    val searchSiteInput: String = "",
    val isBackupInProgress: Boolean = false,
    /** Document chosen for restore, waiting for the user's confirmation. */
    val pendingImportUri: String? = null,
    val message: SettingsMessage? = null,
    val updates: UpdatesUiState = UpdatesUiState()
)

/** [isSupported] false: this build gets its updates elsewhere, the settings show nothing about them. */
data class UpdatesUiState(
    val isSupported: Boolean = false,
    val checkEnabled: Boolean = false,
    val state: UpdateState = UpdateState.None
)

class SettingsViewModel(
    private val settingsRepository: AppSettingsRepository,
    private val backupRepository: BackupRepository,
    private val backupFileGateway: BackupFileGateway,
    private val clock: Clock,
    private val languageRepository: AppLanguageRepository,
    private val updateRepository: UpdateRepository
) : ViewModel() {

    private val language = MutableStateFlow(languageRepository.selectedLanguage())

    private val isBackupInProgress = MutableStateFlow(false)
    private val pendingImportUri = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<SettingsMessage?>(null)
    private val searchSiteInput = MutableStateFlow("")

    private val updates = combine(updateRepository.observeCheckEnabled(), updateRepository.observeState()) { enabled, state ->
        UpdatesUiState(isSupported = updateRepository.isSupported, checkEnabled = enabled, state = state)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        combine(settingsRepository.observeSettings(), language, ::Pair),
        combine(searchSiteInput, updates, ::Pair),
        isBackupInProgress,
        pendingImportUri,
        message
    ) { (settings, currentLanguage), (siteInput, currentUpdates), inProgress, importUri, currentMessage ->
        SettingsUiState(settings, currentLanguage, siteInput, inProgress, importUri, currentMessage, currentUpdates)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    /** [prefix] comes from the resources, in the app language ("weekdish-sauvegarde"). */
    fun exportFileName(prefix: String): String = "$prefix-${LocalDate.now(clock)}.zip"

    fun onLanguageChange(selected: AppLanguage) {
        language.value = selected
        languageRepository.selectLanguage(selected)
    }

    fun onThemeModeChange(mode: ThemeMode) = launchSafely { settingsRepository.setThemeMode(mode) }

    fun onDynamicColorChange(enabled: Boolean) = launchSafely { settingsRepository.setDynamicColor(enabled) }

    fun onTabVisibilityChange(tab: OptionalTab, visible: Boolean) =
        launchSafely { settingsRepository.setTabVisible(tab, visible) }

    fun onIncrementDefaultServings() = changeDefaultServings(1)

    fun onDecrementDefaultServings() = changeDefaultServings(-1)

    private fun changeDefaultServings(delta: Int) {
        val target = (uiState.value.settings.defaultServings + delta).coerceIn(1, 50)
        launchSafely { settingsRepository.setDefaultServings(target) }
    }

    fun onSearchSiteInputChange(text: String) {
        searchSiteInput.value = text
    }

    fun onAddSearchSite() {
        val site = RecipeWebSearch.normalizeSite(searchSiteInput.value)
        if (site == null) {
            message.value = SettingsMessage.INVALID_SITE
            return
        }
        searchSiteInput.value = ""
        val current = uiState.value.settings.recipeSearchSites()
        if (site in current) return
        launchSafely { settingsRepository.setRecipeSearchSites(current + site) }
    }

    fun onRemoveSearchSite(site: String) {
        val remaining = uiState.value.settings.recipeSearchSites() - site
        launchSafely { settingsRepository.setRecipeSearchSites(remaining) }
    }

    fun onResetSearchSites() = launchSafely {
        settingsRepository.resetRecipeSearchSites()
    }

    fun onExportTo(uri: String) = runBackupTask(successMessage = SettingsMessage.EXPORTED) {
        backupFileGateway.write(uri) { backupRepository.exportArchive(it) }
    }

    fun onImportFileChosen(uri: String) {
        pendingImportUri.value = uri
    }

    fun onDismissImport() {
        pendingImportUri.value = null
    }

    fun onConfirmImport() {
        val uri = pendingImportUri.value ?: return
        pendingImportUri.value = null
        runBackupTask(successMessage = SettingsMessage.IMPORTED) {
            backupFileGateway.read(uri) { backupRepository.importArchive(it) }
        }
    }

    fun onCheckUpdatesChange(enabled: Boolean) = launchSafely {
        updateRepository.setCheckEnabled(enabled)
        if (enabled) updateRepository.checkIfDue()
    }

    /** The settings show the update: the badge on the settings button can go. */
    fun onUpdateShown(version: String) = launchSafely { updateRepository.markSeen(version) }

    fun onMessageShown() {
        message.value = null
    }

    private fun runBackupTask(successMessage: SettingsMessage, task: suspend () -> Unit) {
        if (isBackupInProgress.value) return
        isBackupInProgress.value = true
        viewModelScope.launch {
            try {
                task()
                message.value = successMessage
            } catch (e: CancellationException) {
                throw e
            } catch (_: InvalidBackupException) {
                message.value = SettingsMessage.INVALID_BACKUP
            } catch (_: Exception) {
                message.value = SettingsMessage.ERROR
            } finally {
                isBackupInProgress.value = false
            }
        }
    }

    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message.value = SettingsMessage.ERROR
            }
        }
    }
}
