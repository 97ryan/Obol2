package app.obol.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.di.AppContainer
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserSettings
import app.obol.ui.navigation.ObolApp
import app.obol.ui.theme.ObolTheme
import app.obol.ui.theme.isDarkTheme

/**
 * The whole app below the Activity: settings-driven theme + navigation.
 * Shared by MainActivity and the screenshot tests so both render the same UI.
 */
@Composable
fun ObolRoot(container: AppContainer, onDarkThemeChanged: (Boolean) -> Unit = {}) {
    val settings: UserSettings? by container.settingsRepository.settings
        .collectAsStateWithLifecycle(initialValue = null)
    val themeMode = settings?.themeMode ?: ThemeMode.SYSTEM
    val dark = isDarkTheme(themeMode)
    LaunchedEffect(dark) { onDarkThemeChanged(dark) }

    ObolTheme(
        themeMode = themeMode,
        accent = settings?.accent ?: AccentPalette.DYNAMIC,
        amoledBlack = settings?.amoledBlack ?: false,
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // DataStore loads in milliseconds; render nothing until the first
            // value so returning users never see a flash of onboarding.
            settings?.let { ObolApp(settings = it) }
        }
    }
}
