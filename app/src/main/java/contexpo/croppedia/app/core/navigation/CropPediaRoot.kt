package contexpo.croppedia.app.core.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import contexpo.croppedia.app.R
import contexpo.croppedia.app.feature.seedcodes.QuickSearchDialog

/** App shell: top bar (with the Import/Export action), bottom bar and the nav host. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropPediaRoot(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val topLevel = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }
    // Secondary screens: top bar with a back arrow, no bottom bar.
    val isSecondary = currentRoute == Routes.IMPORT_EXPORT || currentRoute == Routes.SETTINGS

    // Detail/edit screens bring their own top bar (title, back, actions) and no bottom bar.
    val hasChrome = topLevel != null || isSecondary

    val titleRes = when {
        topLevel != null -> topLevel.labelRes
        currentRoute == Routes.IMPORT_EXPORT -> R.string.import_export_title
        currentRoute == Routes.SETTINGS -> R.string.settings_title
        else -> R.string.app_name
    }

    // Quick search by nursery code, reachable from every main screen.
    var quickSearchOpen by remember { mutableStateOf(false) }

    fun openTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        contentWindowInsets = if (hasChrome) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        topBar = {
            if (hasChrome) CenterAlignedTopAppBar(
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    if (isSecondary) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
                    if (topLevel != null) {
                        IconButton(onClick = { quickSearchOpen = true }) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.action_quick_search),
                            )
                        }
                    }
                    // The icon shows the theme the tap will switch to.
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            painter = painterResource(
                                if (darkTheme) R.drawable.ic_theme_light else R.drawable.ic_theme_dark,
                            ),
                            contentDescription = stringResource(
                                if (darkTheme) R.string.action_theme_to_light else R.string.action_theme_to_dark,
                            ),
                        )
                    }
                    if (topLevel != null) {
                        IconButton(
                            onClick = {
                                navController.navigate(Routes.IMPORT_EXPORT) { launchSingleTop = true }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_import_export),
                            )
                        }
                        IconButton(
                            onClick = {
                                navController.navigate(Routes.SETTINGS) { launchSingleTop = true }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (topLevel != null) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = destination == topLevel,
                            onClick = { openTopLevel(destination.route) },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = null,
                                )
                            },
                            label = { Text(stringResource(destination.labelRes)) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        CropPediaNavHost(
            navController = navController,
            modifier = Modifier.padding(innerPadding),
        )
    }

    if (quickSearchOpen) {
        QuickSearchDialog(
            onDismiss = { quickSearchOpen = false },
            onOpenVariety = { id -> navController.navigate(Routes.varietyDetail(id)) },
            onOpenSeedCodes = { openTopLevel(Routes.SEED_CODES) },
        )
    }
}
