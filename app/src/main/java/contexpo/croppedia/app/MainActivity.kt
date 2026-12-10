package contexpo.croppedia.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.core.navigation.CropPediaRoot
import contexpo.croppedia.app.core.settings.ThemeMode
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.core.ui.theme.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val themeViewModel: ThemeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // Wait for the saved preference so the first frame already has the right theme.
            val themeMode = themeViewModel.themeMode.collectAsStateWithLifecycle().value ?: return@setContent
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // System bar icons must follow the app theme, not the device one.
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { darkTheme },
                )
                onDispose { }
            }

            CropPediaTheme(darkTheme = darkTheme) {
                CropPediaRoot(
                    darkTheme = darkTheme,
                    onToggleTheme = { themeViewModel.setDarkTheme(!darkTheme) },
                )
            }
        }
    }

    private companion object {
        // Same scrims the platform uses for the default edge-to-edge navigation bar.
        val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
