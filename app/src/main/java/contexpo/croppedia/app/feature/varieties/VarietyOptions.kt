package contexpo.croppedia.app.feature.varieties

import androidx.annotation.StringRes
import contexpo.croppedia.app.R

/**
 * A fixed choice for a text field. The stored [value] is the same Italian word used in
 * the CSV format; [labelRes] is what the person sees.
 */
data class ChoiceOption(val value: String, @StringRes val labelRes: Int)

object VarietyOptions {
    val categories = listOf(
        ChoiceOption("ortaggio", R.string.option_category_vegetable),
        ChoiceOption("aromatica", R.string.option_category_herb),
        ChoiceOption("fiore", R.string.option_category_flower),
    )

    val sunExposure = listOf(
        ChoiceOption("pieno sole", R.string.option_sun_full),
        ChoiceOption("mezz'ombra", R.string.option_sun_partial),
        ChoiceOption("ombra", R.string.option_sun_shade),
    )

    val waterNeeds = listOf(
        ChoiceOption("basso", R.string.option_water_low),
        ChoiceOption("medio", R.string.option_water_medium),
        ChoiceOption("alto", R.string.option_water_high),
    )
}
