package contexpo.croppedia.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import contexpo.croppedia.app.R

object Routes {
    const val VARIETIES = "varieties"
    const val SEED_CODES = "seed_codes"
    const val SOWING = "sowing"
    const val CALENDAR = "calendar"
    const val ASSISTANT = "assistant"
    const val IMPORT_EXPORT = "import_export"
    const val SETTINGS = "settings"

    const val ARG_VARIETY_ID = "varietyId"
    const val VARIETY_DETAIL = "variety/{$ARG_VARIETY_ID}"
    const val VARIETY_EDIT = "variety_edit/{$ARG_VARIETY_ID}"

    /** Id passed to the edit route to create a new variety. */
    const val NEW_VARIETY_ID = -1L

    const val ARG_BATCH_ID = "batchId"
    const val BATCH_EDIT = "batch_edit/{$ARG_BATCH_ID}"

    /** Id passed to the batch edit route to create a new sowing batch. */
    const val NEW_BATCH_ID = -1L

    fun varietyDetail(id: Long) = "variety/$id"

    fun varietyEdit(id: Long) = "variety_edit/$id"

    fun batchEdit(id: Long) = "batch_edit/$id"
}

/** Destinations shown in the bottom navigation bar. */
enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    VARIETIES(Routes.VARIETIES, R.string.nav_varieties, Icons.AutoMirrored.Filled.List),
    SEED_CODES(Routes.SEED_CODES, R.string.nav_seed_codes, Icons.Filled.Search),
    SOWING(Routes.SOWING, R.string.nav_sowing, Icons.Filled.Home),
    CALENDAR(Routes.CALENDAR, R.string.nav_calendar, Icons.Filled.DateRange),
    ASSISTANT(Routes.ASSISTANT, R.string.nav_assistant, Icons.Filled.Face),
}
