package com.khmarigou.weekdish

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.core.navigation.WeekDishApp
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.data.share.IncomingRecipe
import com.khmarigou.weekdish.data.share.IncomingRecipeContent
import com.khmarigou.weekdish.data.timer.CookingStepLink
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.CookingTimerRepository
import com.khmarigou.weekdish.domain.repository.UpdateRepository
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

// AppCompatActivity applies the language chosen in the settings, including before Android 13. The activity
// handles language changes itself (configChanges in the manifest): Compose redraws the texts in place instead
// of the activity being recreated, which flashed a black screen.
class MainActivity : AppCompatActivity() {

    private val settingsRepository: AppSettingsRepository by inject()
    private val incomingRecipeContent: IncomingRecipeContent by inject()
    private val updateRepository: UpdateRepository by inject()
    private val cookingTimerRepository: CookingTimerRepository by inject()

    /** Step to show after a tap on the notification of a timer, until it is on screen. */
    private var cookingStepToOpen by mutableStateOf<CookingStepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity (rotation...) must not import the same content again.
        if (savedInstanceState == null) {
            handleIncomingContent(intent)
            cookingStepToOpen = CookingStepLink.from(intent)
        }
        // At most once a day (see UpdateCheckPolicy); the result shows up later as a badge on the settings button.
        lifecycleScope.launch { updateRepository.checkIfDue() }
        // The system drops the alarms of an app that was force-stopped.
        if (savedInstanceState == null) lifecycleScope.launch { cookingTimerRepository.restore() }
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.observeSettings()
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // The status bar icons (time, battery) follow the app theme, not the phone's: in dark theme
            // on a light phone they would otherwise stay dark on a dark background.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                )
                onDispose {}
            }
            WeekDishTheme(darkTheme = darkTheme, dynamicColor = settings.dynamicColor) {
                WeekDishApp(
                    cookingStepToOpen = cookingStepToOpen,
                    onCookingStepOpened = { cookingStepToOpen = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingContent(intent)
        CookingStepLink.from(intent)?.let { cookingStepToOpen = it }
    }

    private fun handleIncomingContent(intent: Intent?) {
        val content = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data?.let { IncomingRecipe.File(it.toString()) }
            Intent.ACTION_SEND -> {
                // A shared file comes as a stream; a shared text, link or note as text.
                val stream = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                val text = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                when {
                    stream != null -> IncomingRecipe.File(stream.toString())
                    !text.isNullOrBlank() -> IncomingRecipe.Text(text, intent.getStringExtra(Intent.EXTRA_SUBJECT))
                    else -> null
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streams = IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    .orEmpty().map { it.toString() }
                when (streams.size) {
                    0 -> null
                    1 -> IncomingRecipe.File(streams.single())
                    else -> IncomingRecipe.Files(streams)
                }
            }
            else -> null
        }
        if (content != null) incomingRecipeContent.offer(content)
    }
}
