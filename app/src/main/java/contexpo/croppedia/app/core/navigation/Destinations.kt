package contexpo.croppedia.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.ui.graphics.vector.ImageVector
import contexpo.croppedia.app.R

object Routes {
    const val VARIETIES = "varieties"
    const val SEED_CODES = "seed_codes"
    const val SOWING = "sowing"
    const val ASSISTANT = "assistant"
    const val IMPORT_EXPORT = "import_export"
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
    ASSISTANT(Routes.ASSISTANT, R.string.nav_assistant, Icons.Filled.Face),
}
