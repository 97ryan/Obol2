package app.obol

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.obol.domain.model.AccentPalette
import app.obol.domain.model.ThemeMode
import app.obol.domain.model.UserSettings
import app.obol.ui.navigation.ObolApp
import app.obol.ui.theme.ObolTheme
import app.obol.ui.theme.isDarkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as ObolApplication).container

        setContent {
            val settings: UserSettings? by container.settingsRepository.settings
                .collectAsStateWithLifecycle(initialValue = null)
            val themeMode = settings?.themeMode ?: ThemeMode.SYSTEM
            val dark = isDarkTheme(themeMode)

            // Keep status/navigation bar icons legible when the in-app theme
            // differs from the system's.
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            ObolTheme(
                themeMode = themeMode,
                accent = settings?.accent ?: AccentPalette.DYNAMIC,
                amoledBlack = settings?.amoledBlack ?: false,
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    // DataStore loads in milliseconds; render nothing until the
                    // first value so we never flash onboarding at returning users.
                    settings?.let { ObolApp(settings = it) }
                }
            }
        }
    }
}
