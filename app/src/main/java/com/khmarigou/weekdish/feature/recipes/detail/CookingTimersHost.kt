package com.khmarigou.weekdish.feature.recipes.detail

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.domain.model.Recipe
import org.koin.androidx.compose.koinViewModel

/** Timers as shown over a recipe. */
data class CookingTimersUiState(
    val timers: List<CookingTimerUi> = emptyList(),
    /** Notifications are off, so the timers make no sound. */
    val isMuted: Boolean = false,
    val showExactAlarmPrompt: Boolean = false
)

class CookingTimerActions(
    val onStart: (stepIndex: Int, seconds: Long) -> Unit = { _, _ -> },
    val onPause: (Int) -> Unit = {},
    val onResume: (Int) -> Unit = {},
    val onExtend: (Int) -> Unit = {},
    val onStop: (Int) -> Unit = {},
    val onOpenNotificationSettings: () -> Unit = {},
    val onAllowExactAlarms: () -> Unit = {},
    val onDismissExactAlarmPrompt: () -> Unit = {}
)

/** Connects the timers to a recipe screen, and asks for what they need when the first one starts. */
@Composable
fun rememberCookingTimers(
    recipe: Recipe?,
    viewModel: CookingTimersViewModel = koinViewModel()
): Pair<CookingTimersUiState, CookingTimerActions> {
    val context = LocalContext.current
    val timers by viewModel.timers.collectAsStateWithLifecycle()
    val showExactAlarmPrompt by viewModel.showExactAlarmPrompt.collectAsStateWithLifecycle()
    var notificationsAllowed by remember { mutableStateOf(notificationsAllowed(context)) }

    fun updateNotificationsAllowed() {
        val allowed = notificationsAllowed(context)
        if (allowed && !notificationsAllowed) viewModel.onNotificationsAllowed()
        notificationsAllowed = allowed
    }
    // Back from the phone settings, for instance.
    LifecycleResumeEffect(context) {
        updateNotificationsAllowed()
        onPauseOrDispose {}
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        updateNotificationsAllowed()
        // Without notifications the timer cannot ring at all: being on time does not matter.
        if (granted) viewModel.onReadyForExactAlarmPrompt()
    }

    val actions = CookingTimerActions(
        onStart = { stepIndex, seconds ->
            if (recipe != null) {
                viewModel.onStart(recipe.id, recipe.title, stepIndex, seconds)
                when {
                    notificationsAllowed(context) -> viewModel.onReadyForExactAlarmPrompt()
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        },
        onPause = { viewModel.onPause(it) },
        onResume = { viewModel.onResume(it) },
        onExtend = { viewModel.onExtend(it) },
        onStop = { viewModel.onStop(it) },
        onOpenNotificationSettings = {
            context.openSettings(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        },
        onAllowExactAlarms = {
            viewModel.onExactAlarmPromptClosed()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.openSettings(
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${context.packageName}".toUri())
                )
            }
        },
        onDismissExactAlarmPrompt = viewModel::onExactAlarmPromptClosed
    )
    return CookingTimersUiState(
        timers = timers,
        isMuted = !notificationsAllowed,
        showExactAlarmPrompt = showExactAlarmPrompt
    ) to actions
}

private fun notificationsAllowed(context: Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

private fun Context.openSettings(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Some phones do not have this settings page; the timer works without it.
    }
}
