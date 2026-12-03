package org.uyghurai.hyrplayer

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import org.uyghurai.hyrplayer.core.i18n.LocaleManager
import org.uyghurai.hyrplayer.data.model.ThemeMode
import org.uyghurai.hyrplayer.ui.navigation.HyrNavGraph
import org.uyghurai.hyrplayer.ui.theme.HyrPlayerTheme

class MainActivity : AppCompatActivity() {

    private var externalVideoUri by mutableStateOf<String?>(null)
    private var isInPipMode by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val app = application as HyrPlayerApp
        setContent {
            val settings by app.preferences.settingsFlow.collectAsState(
                initial = org.uyghurai.hyrplayer.data.prefs.UserSettings()
            )
            LaunchedEffect(settings.language) {
                LocaleManager.applyLanguage(settings.language)
            }

            val darkTheme = when (settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides LocaleManager.layoutDirectionFor(settings.language)
            ) {
                HyrPlayerTheme(darkTheme = darkTheme) {
                    HyrNavGraph(
                        app = app,
                        settings = settings,
                        externalVideoUri = externalVideoUri,
                        isInPipMode = isInPipMode,
                        onEnterPip = { enterHyrPipMode() },
                        onConsumeExternalUri = { externalVideoUri = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
            externalVideoUri = intent.data.toString()
        }
    }

    fun enterHyrPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }
}
