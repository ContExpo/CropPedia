package contexpo.croppedia.app.core.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.settings.SettingsRepository
import contexpo.croppedia.app.core.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    /** `null` until the saved preference has been read (avoids a flash of the wrong theme). */
    val themeMode: StateFlow<ThemeMode?> = settings.themeMode
        .stateIn<ThemeMode?>(viewModelScope, SharingStarted.Eagerly, null)

    fun setDarkTheme(dark: Boolean) {
        viewModelScope.launch {
            settings.setThemeMode(if (dark) ThemeMode.DARK else ThemeMode.LIGHT)
        }
    }
}
