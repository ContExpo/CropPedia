package contexpo.croppedia.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import contexpo.croppedia.app.feature.ai.AssistantScreen
import contexpo.croppedia.app.feature.importexport.ImportExportScreen
import contexpo.croppedia.app.feature.seedcodes.SeedCodesScreen
import contexpo.croppedia.app.feature.sowing.SowingScreen
import contexpo.croppedia.app.feature.varieties.VarietiesScreen

@Composable
fun CropPediaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        navController = navController,
        startDestination = Routes.VARIETIES,
        modifier = modifier,
    ) {
        composable(Routes.VARIETIES) { VarietiesScreen() }
        composable(Routes.SEED_CODES) { SeedCodesScreen() }
        composable(Routes.SOWING) { SowingScreen() }
        composable(Routes.ASSISTANT) { AssistantScreen() }
        composable(Routes.IMPORT_EXPORT) { ImportExportScreen() }
    }
}
