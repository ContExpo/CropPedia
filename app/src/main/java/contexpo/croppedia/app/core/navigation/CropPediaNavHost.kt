package contexpo.croppedia.app.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import contexpo.croppedia.app.feature.ai.AssistantScreen
import contexpo.croppedia.app.feature.calendar.CalendarScreen
import contexpo.croppedia.app.feature.importexport.ImportExportScreen
import contexpo.croppedia.app.feature.seedcodes.SeedCodesScreen
import contexpo.croppedia.app.feature.settings.SettingsScreen
import contexpo.croppedia.app.feature.sowing.BatchEditScreen
import contexpo.croppedia.app.feature.sowing.SowingScreen
import contexpo.croppedia.app.feature.varieties.VarietiesScreen
import contexpo.croppedia.app.feature.varieties.VarietyDetailScreen
import contexpo.croppedia.app.feature.varieties.VarietyEditScreen

@Composable
fun CropPediaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    val varietyIdArgument = listOf(
        navArgument(Routes.ARG_VARIETY_ID) { type = NavType.LongType },
    )

    NavHost(
        navController = navController,
        startDestination = Routes.VARIETIES,
        modifier = modifier,
    ) {
        composable(Routes.VARIETIES) {
            VarietiesScreen(
                onOpenVariety = { id -> navController.navigate(Routes.varietyDetail(id)) },
                onAddVariety = { navController.navigate(Routes.varietyEdit(Routes.NEW_VARIETY_ID)) },
            )
        }
        composable(Routes.VARIETY_DETAIL, arguments = varietyIdArgument) {
            VarietyDetailScreen(
                onBack = { navController.navigateUp() },
                onEdit = { id -> navController.navigate(Routes.varietyEdit(id)) },
            )
        }
        composable(Routes.VARIETY_EDIT, arguments = varietyIdArgument) {
            VarietyEditScreen(
                onBack = { navController.navigateUp() },
                onSaved = { id, wasNew ->
                    if (wasNew) {
                        // Replace the form with the new variety's card.
                        navController.navigate(Routes.varietyDetail(id)) {
                            popUpTo(Routes.VARIETY_EDIT) { inclusive = true }
                        }
                    } else {
                        navController.navigateUp()
                    }
                },
            )
        }
        composable(Routes.SEED_CODES) {
            SeedCodesScreen(onOpenVariety = { id -> navController.navigate(Routes.varietyDetail(id)) })
        }
        composable(Routes.SOWING) {
            SowingScreen(
                onOpenBatch = { id -> navController.navigate(Routes.batchEdit(id)) },
                onAddBatch = { navController.navigate(Routes.batchEdit(Routes.NEW_BATCH_ID)) },
            )
        }
        composable(
            Routes.BATCH_EDIT,
            arguments = listOf(navArgument(Routes.ARG_BATCH_ID) { type = NavType.LongType }),
        ) {
            BatchEditScreen(onBack = { navController.navigateUp() })
        }
        composable(Routes.CALENDAR) {
            CalendarScreen(
                onOpenVariety = { id -> navController.navigate(Routes.varietyDetail(id)) },
                onOpenBatch = { id -> navController.navigate(Routes.batchEdit(id)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
            )
        }
        composable(Routes.ASSISTANT) { AssistantScreen() }
        composable(Routes.IMPORT_EXPORT) { ImportExportScreen() }
        composable(Routes.SETTINGS) { SettingsScreen() }
    }
}
