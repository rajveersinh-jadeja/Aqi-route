package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.ApiKeyPromptDialog
import com.example.ui.screens.AdviceScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AqiMapScreen

private data class NavItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun AirPulseApp(
    viewModel: AirPulseViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissionStates()
        if (granted) {
            viewModel.locateUserDevice()
        } else {
            viewModel.showMessage("Location permission denied — search or tap the map instead.")
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissionStates()
        if (granted) {
            viewModel.showMessage("Pollution push alerts enabled.")
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = state.isRouteMode || state.selectedTab != AppDestination.MAP) {
        if (state.isRouteMode && state.selectedTab == AppDestination.MAP) {
            viewModel.closeRoutePlanner()
        } else {
            viewModel.selectTab(AppDestination.MAP)
        }
    }

    val navItems = remember {
        listOf(
            NavItemSpec(
                destination = AppDestination.MAP,
                label = "Map",
                selectedIcon = Icons.Filled.Map,
                unselectedIcon = Icons.Outlined.Map
            ),
            NavItemSpec(
                destination = AppDestination.ADVICE,
                label = "Advice",
                selectedIcon = Icons.Filled.HealthAndSafety,
                unselectedIcon = Icons.Outlined.HealthAndSafety
            ),
            NavItemSpec(
                destination = AppDestination.ALERTS,
                label = "Alerts",
                selectedIcon = Icons.Filled.Notifications,
                unselectedIcon = Icons.Outlined.Notifications
            )
        )
    }

    val requestLocationAction = {
        if (state.hasLocationPermission) {
            viewModel.locateUserDevice()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    val requestNotificationAction = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshPermissionStates()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    Column {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 0.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = state.selectedTab == item.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${item.destination.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = Color.White.copy(alpha = 0.76f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navItems.forEach { item ->
                            val selected = state.selectedTab == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("nav_rail_${item.destination.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (state.selectedTab) {
                        AppDestination.MAP -> AqiMapScreen(
                            state = state,
                            onAdjustZoom = viewModel::adjustZoom,
                            onMapTap = viewModel::handleMapTap,
                            onSelectCity = { loc -> viewModel.selectCity(loc, recenterMap = true) },
                            onAddLocation = viewModel::addAndSelectLocation,
                            onRequestMyLocation = requestLocationAction,
                            onSearchQueryChange = viewModel::onSearchQueryChanged,
                            onSetSearchActive = viewModel::setSearchActive,
                            onToggleSaveActive = viewModel::toggleSaveActiveLocation,
                            onOpenRoutePlanner = { viewModel.openRoutePlanner() },
                            onCloseRoutePlanner = viewModel::closeRoutePlanner,
                            onSetActiveRouteField = viewModel::setActiveRouteField,
                            onRouteQueryChange = viewModel::onRouteQueryChanged,
                            onSelectRouteOrigin = viewModel::selectRouteOrigin,
                            onSelectRouteDestination = viewModel::selectRouteDestination,
                            onSwapRouteEndpoints = viewModel::swapRouteEndpoints,
                            onSetTravelMode = viewModel::setTravelMode,
                            onSelectRouteOption = viewModel::selectRouteOption,
                            onGenerateRoute = viewModel::generateRoute,
                            onOpenAdvice = { viewModel.selectTab(AppDestination.ADVICE) }
                        )

                        AppDestination.ADVICE -> AdviceScreen(
                            state = state,
                            onSelectProfile = viewModel::setSensitivityProfile,
                            onRefresh = viewModel::refreshActiveLocation
                        )

                        AppDestination.ALERTS -> AlertsScreen(
                            state = state,
                            onRequestNotificationPermission = requestNotificationAction,
                            onToggleAlertsEnabled = viewModel::setAlertsEnabled,
                            onThresholdChanged = viewModel::setAlertThreshold,
                            onCheckAlertsNow = viewModel::checkMonitoredCitiesForAlertsNow,
                            onSendTestAlert = {
                                if (!state.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    requestNotificationAction()
                                } else {
                                    viewModel.sendLiveTestAlert()
                                }
                            },
                            onSearchQueryChange = viewModel::onSearchQueryChanged,
                            onAddLocation = viewModel::addAndSelectLocation,
                            onSelectMonitoredCity = { loc ->
                                viewModel.selectCity(loc, recenterMap = true)
                                viewModel.selectTab(AppDestination.MAP)
                            },
                            onRouteToCity = { loc -> viewModel.openRoutePlanner(destination = loc) },
                            onRemoveMonitoredCity = viewModel::removeMonitoredLocation,
                            onClearAlertHistory = viewModel::clearAlertHistory
                        )
                    }
                }
            }
        }
        if (state.showApiKeyPrompt) {
            ApiKeyPromptDialog(
                initialKey = state.apiKey,
                onSave = viewModel::saveApiKey,
                onDismiss = viewModel::dismissApiKeyPrompt
            )
        }
    }
}
