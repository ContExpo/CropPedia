package contexpo.croppedia.app.core.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import contexpo.croppedia.app.R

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
    val isImportExport = currentRoute == Routes.IMPORT_EXPORT

    // Detail/edit screens bring their own top bar (title, back, actions) and no bottom bar.
    val hasChrome = topLevel != null || isImportExport

    val titleRes = when {
        topLevel != null -> topLevel.labelRes
        isImportExport -> R.string.import_export_title
        else -> R.string.app_name
    }

    Scaffold(
        contentWindowInsets = if (hasChrome) ScaffoldDefaults.contentWindowInsets else WindowInsets(0, 0, 0, 0),
        topBar = {
            if (hasChrome) CenterAlignedTopAppBar(
                title = { Text(stringResource(titleRes)) },
                navigationIcon = {
                    if (isImportExport) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.action_back),
                            )
                        }
                    }
                },
                actions = {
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
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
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
}
