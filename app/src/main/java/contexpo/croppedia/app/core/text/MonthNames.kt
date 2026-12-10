package contexpo.croppedia.app.core.text

import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/** Localized month name for [month] (1..12): "Marzo", or the one-letter "M" when [narrow]. */
fun monthLabel(month: Int, narrow: Boolean = false, short: Boolean = false): String {
    val locale = Locale.getDefault()
    val style = when {
        narrow -> TextStyle.NARROW
        short -> TextStyle.SHORT
        else -> TextStyle.FULL
    }
    return Month.of(month).getDisplayName(style, locale).replaceFirstChar { it.titlecase(locale) }
}
