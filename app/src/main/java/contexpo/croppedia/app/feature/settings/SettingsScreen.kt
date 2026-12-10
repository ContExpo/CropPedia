package contexpo.croppedia.app.feature.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import contexpo.croppedia.app.R
import contexpo.croppedia.app.core.text.formatDateTime
import contexpo.croppedia.app.core.ui.theme.CropPediaTheme
import contexpo.croppedia.app.feature.weather.GeoPlace

/** Location (typed in, no GPS) and the daily weather alerts. */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Notifications can be switched off from the system settings: re-check whenever the screen is shown again.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    val notificationsAllowed = remember(resumeTick, permissionAsked, state.alertsEnabled) { viewModel.notificationsAllowed() }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        permissionAsked = true
        resumeTick++
    }
    val requestNotifications = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionAsked) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Asked already (or blocked at system level): only the system settings can change it now.
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
    }

    SettingsContent(
        state = state,
        notificationsAllowed = notificationsAllowed,
        onSearchPlaces = viewModel::onSearchPlaces,
        onPickPlace = viewModel::onPickPlace,
        onClearLocation = viewModel::onClearLocation,
        onAlertsEnabledChange = { enabled ->
            viewModel.onAlertsEnabledChange(enabled)
            if (enabled && !viewModel.notificationsAllowed()) requestNotifications()
        },
        onRequestNotifications = requestNotifications,
        onCheckNow = viewModel::onCheckNow,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsContent(
    state: SettingsUiState,
    notificationsAllowed: Boolean,
    onSearchPlaces: (String) -> Unit,
    onPickPlace: (GeoPlace) -> Unit,
    onClearLocation: () -> Unit,
    onAlertsEnabledChange: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onCheckNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LocationCard(state, onSearchPlaces, onPickPlace, onClearLocation)
        AlertsCard(state, notificationsAllowed, onAlertsEnabledChange, onRequestNotifications, onCheckNow)
    }
}

@Composable
private fun SectionCard(@StringRes titleRes: Int, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun LocationCard(
    state: SettingsUiState,
    onSearchPlaces: (String) -> Unit,
    onPickPlace: (GeoPlace) -> Unit,
    onClearLocation: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    SectionCard(R.string.settings_section_location) {
        val location = state.location
        if (location != null) {
            Text(text = location.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.settings_location_coordinates, location.latitude, location.longitude),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text = stringResource(R.string.settings_location_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.settings_location_search_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearchPlaces(query) }),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
            if (location != null) {
                TextButton(onClick = onClearLocation) { Text(stringResource(R.string.settings_location_remove)) }
            }
            Button(onClick = { onSearchPlaces(query) }, enabled = query.isNotBlank()) {
                Text(stringResource(R.string.action_search))
            }
        }

        when (val search = state.placeSearch) {
            PlaceSearchState.Idle -> Unit
            PlaceSearchState.Searching -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            PlaceSearchState.NoResults -> Text(
                text = stringResource(R.string.settings_location_no_results),
                style = MaterialTheme.typography.bodyMedium,
            )
            is PlaceSearchState.Failed -> Text(
                text = stringResource(search.kind.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            is PlaceSearchState.Results -> Column {
                Text(stringResource(R.string.settings_location_pick), style = MaterialTheme.typography.labelLarge)
                search.places.forEach { place ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPickPlace(place) }
                            .padding(vertical = 10.dp),
                    ) {
                        Text(place.name, style = MaterialTheme.typography.bodyLarge)
                        place.detail?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlertsCard(
    state: SettingsUiState,
    notificationsAllowed: Boolean,
    onAlertsEnabledChange: (Boolean) -> Unit,
    onRequestNotifications: () -> Unit,
    onCheckNow: () -> Unit,
) {
    SectionCard(R.string.settings_section_alerts) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.settings_alerts_switch), style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = stringResource(R.string.settings_alerts_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = state.alertsEnabled, onCheckedChange = onAlertsEnabledChange)
        }

        if (state.alertsEnabled && !notificationsAllowed) {
            Text(
                text = stringResource(R.string.settings_notifications_blocked),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            OutlinedButton(onClick = onRequestNotifications) {
                Text(stringResource(R.string.settings_notifications_allow))
            }
        }

        if (state.alertsEnabled && state.location == null) {
            Text(
                text = stringResource(R.string.settings_alerts_need_location),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }

        state.lastCheckMillis?.let {
            Text(
                text = stringResource(R.string.settings_last_check, formatDateTime(it)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        OutlinedButton(
            onClick = onCheckNow,
            enabled = state.location != null && state.check != CheckState.Checking,
        ) { Text(stringResource(R.string.settings_check_now)) }

        when (val check = state.check) {
            CheckState.Idle -> Unit
            CheckState.Checking -> CircularProgressIndicator()
            CheckState.NoLocation -> Text(stringResource(R.string.settings_alerts_need_location))
            is CheckState.Done -> Text(
                text = if (check.alertCount == 0) {
                    stringResource(R.string.settings_check_done_none)
                } else {
                    stringResource(R.string.settings_check_done_alerts, check.alertCount)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            is CheckState.Failed -> Text(
                text = stringResource(check.kind.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@StringRes
private fun WeatherErrorKind.messageRes(): Int = when (this) {
    WeatherErrorKind.OFFLINE -> R.string.weather_error_offline
    WeatherErrorKind.SERVICE -> R.string.weather_error_service
}

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    CropPediaTheme {
        Surface {
            SettingsContent(
                state = SettingsUiState(
                    location = GeoPlace("Verona", 45.4386, 10.9928),
                    lastCheckMillis = 1_765_000_000_000L,
                    placeSearch = PlaceSearchState.Results(
                        listOf(GeoPlace("Verona", 45.4386, 10.9928, "Veneto, Italia"), GeoPlace("Verona", 40.8, -74.2, "New Jersey, Stati Uniti")),
                    ),
                    check = CheckState.Done(2),
                ),
                notificationsAllowed = false,
                onSearchPlaces = {},
                onPickPlace = {},
                onClearLocation = {},
                onAlertsEnabledChange = {},
                onRequestNotifications = {},
                onCheckNow = {},
            )
        }
    }
}
