package com.khmarigou.weekdish.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.data.backup.BackupFileGateway
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

enum class SettingsMessage { EXPORTED, IMPORTED, INVALID_BACKUP, ERROR }

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isBackupInProgress: Boolean = false,
    /** Document chosen for restore, waiting for the user's confirmation. */
    val pendingImportUri: String? = null,
    val message: SettingsMessage? = null
)

class SettingsViewModel(
    private val settingsRepository: AppSettingsRepository,
    private val backupRepository: BackupRepository,
    private val backupFileGateway: BackupFileGateway,
    private val clock: Clock
) : ViewModel() {

    private val isBackupInProgress = MutableStateFlow(false)
    private val pendingImportUri = MutableStateFlow<String?>(null)
    private val message = MutableStateFlow<SettingsMessage?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        isBackupInProgress,
        pendingImportUri,
        message
    ) { settings, inProgress, importUri, currentMessage ->
        SettingsUiState(settings, inProgress, importUri, currentMessage)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun exportFileName(): String = "weekdish-sauvegarde-${LocalDate.now(clock)}.json"

    fun onThemeModeChange(mode: ThemeMode) = launchSafely { settingsRepository.setThemeMode(mode) }

    fun onDynamicColorChange(enabled: Boolean) = launchSafely { settingsRepository.setDynamicColor(enabled) }

    fun onIncrementDefaultServings() = changeDefaultServings(1)

    fun onDecrementDefaultServings() = changeDefaultServings(-1)

    private fun changeDefaultServings(delta: Int) {
        val target = (uiState.value.settings.defaultServings + delta).coerceIn(1, 50)
        launchSafely { settingsRepository.setDefaultServings(target) }
    }

    fun onExportTo(uri: String) = runBackupTask(successMessage = SettingsMessage.EXPORTED) {
        backupFileGateway.write(uri, backupRepository.exportJson())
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
            backupRepository.importJson(backupFileGateway.read(uri))
        }
    }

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
