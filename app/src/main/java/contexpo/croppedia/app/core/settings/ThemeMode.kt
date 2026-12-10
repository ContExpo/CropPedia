package contexpo.croppedia.app.core.settings

/** User choice for the app theme. [SYSTEM] follows the device until the user picks one explicitly. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    ;

    companion object {
        /** Maps a stored value back to a mode; missing or unknown values fall back to [SYSTEM]. */
        fun fromStorage(value: String?): ThemeMode = entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}
