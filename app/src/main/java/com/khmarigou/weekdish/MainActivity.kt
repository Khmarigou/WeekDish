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
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.khmarigou.weekdish.core.navigation.WeekDishApp
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.data.share.IncomingRecipeFiles
import com.khmarigou.weekdish.domain.model.AppSettings
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import org.koin.android.ext.android.inject

// AppCompatActivity applies the language chosen in the settings, including before Android 13. The activity
// handles language changes itself (configChanges in the manifest): Compose redraws the texts in place instead
// of the activity being recreated, which flashed a black screen.
class MainActivity : AppCompatActivity() {

    private val settingsRepository: AppSettingsRepository by inject()
    private val incomingRecipeFiles: IncomingRecipeFiles by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity (rotation...) must not import the same file again.
        if (savedInstanceState == null) handleIncomingFile(intent)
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
                WeekDishApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingFile(intent)
    }

    private fun handleIncomingFile(intent: Intent?) {
        val uri = when (intent?.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (uri != null) incomingRecipeFiles.offer(uri.toString())
    }
}
