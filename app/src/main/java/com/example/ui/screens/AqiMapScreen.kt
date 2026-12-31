package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableIntStateOf
import kotlin.math.roundToInt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RouteApiClient
import com.example.domain.AqiCategory
import com.example.domain.MonitoredLocation
import com.example.domain.TravelMode
import com.example.ui.AirPulseUiState
import com.example.ui.RouteField
import com.example.ui.components.AqiStatusPill
import com.example.ui.components.MapLibreAqiMapView
import com.example.ui.theme.AppleGrabHandle
import com.example.ui.theme.AppleSystemBlue
import com.example.ui.theme.AqiGoodColor

@Composable
fun AqiMapScreen(
    state: AirPulseUiState,
    onAdjustZoom: (Float) -> Unit,
    onMapTap: (Double, Double) -> Unit,
    onSelectCity: (MonitoredLocation) -> Unit,
    onAddLocation: (MonitoredLocation) -> Unit,
    onRequestMyLocation: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    onToggleSaveActive: () -> Unit,
    onOpenRoutePlanner: () -> Unit,
    onCloseRoutePlanner: () -> Unit,
    onSetActiveRouteField: (RouteField?) -> Unit,
    onRouteQueryChange: (String) -> Unit,
    onSelectRouteOrigin: (MonitoredLocation) -> Unit,
    onSelectRouteDestination: (MonitoredLocation) -> Unit,
    onSwapRouteEndpoints: () -> Unit,
    onSetTravelMode: (TravelMode) -> Unit,
    onSelectRouteOption: (Int) -> Unit,
    onGenerateRoute: () -> Unit,
    onOpenAdvice: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        // Native GPU-accelerated MapLibre MapView with label-free OSM tiles, route polylines, and single AQI pin
        MapLibreAqiMapView(
            centerLat = state.mapCenterLat,
            centerLon = state.mapCenterLon,
            zoom = state.mapZoom,
            cameraMoveToken = state.cameraMoveToken,
            zoomCommand = state.zoomCommand,
            savedLocations = state.monitoredLocations,
            savedSnapshots = state.monitoredSnapshots,
            activeLocation = state.activeLocation,
            activeAqi = state.activeSnapshot?.usAqi,
            isRouteMode = state.isRouteMode,
            routeOrigin = state.routeOrigin,
            routeDestination = state.routeDestination,
            routeOptions = state.routeOptions,
            selectedRouteIndex = state.selectedRouteIndex,
            onMapTap = onMapTap,
            onSelectSavedLocation = onSelectCity,
            modifier = Modifier.fillMaxSize()
        )

        // Top Bar: Either Clean Search Bar OR Apple Maps Route Planner
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isRouteMode) {
                RoutePlannerTopCard(
                    state = state,
                    onClose = onCloseRoutePlanner,
                    onSetField = onSetActiveRouteField,
                    onQueryChange = onRouteQueryChange,
                    onPickOrigin = onSelectRouteOrigin,
                    onPickDestination = onSelectRouteDestination,
                    onSwap = onSwapRouteEndpoints,
                    onModeChange = onSetTravelMode,
                    onGenerateRoute = onGenerateRoute
                )
            } else {
                ExploreSearchBar(
                    state = state,
                    onQueryChange = onSearchQueryChange,
                    onSetSearchActive = onSetSearchActive,
                    onSelectCity = onSelectCity,
                    onAddLocation = onAddLocation,
                    onOpenDirections = onOpenRoutePlanner
                )
            }
        }

        // Minimal Apple Maps Floating Control Capsule (My Location + Zoom)
        if (!state.isSearchActive && state.activeRouteField == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 5.dp,
                    modifier = Modifier.border(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                ) {
                    IconButton(
                        onClick = onRequestMyLocation,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("map_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "My location",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 5.dp,
                    modifier = Modifier.border(
                        0.5.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(12.dp)
                    )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = { onAdjustZoom(1.0f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_zoom_in")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Zoom in",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.width(28.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        IconButton(
                            onClick = { onAdjustZoom(-1.0f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_zoom_out")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Zoom out",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Bottom Card: Route Result Sheet OR Compact Place AQI Card
        if (state.isRouteMode) {
            RouteSummaryBottomCard(
                state = state,
                onSelectRouteOption = onSelectRouteOption,
                onClearRoute = onCloseRoutePlanner,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        } else {
            CompactPlaceBottomCard(
                state = state,
                onDirections = onOpenRoutePlanner,
                onToggleSave = onToggleSaveActive,
                onOpenAdvice = onOpenAdvice,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun ExploreSearchBar(
    state: AirPulseUiState,
    onQueryChange: (String) -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    onSelectCity: (MonitoredLocation) -> Unit,
    onAddLocation: (MonitoredLocation) -> Unit,
    onOpenDirections: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.96f),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = "Search or add location",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search places",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = {
                    if (state.isSearching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else if (state.searchQuery.isNotEmpty() || state.isSearchActive) {
                        IconButton(
                            onClick = { onSetSearchActive(false) },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("map_search_input")
            )

            if (!state.isSearchActive) {
                IconButton(
                    onClick = onOpenDirections,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("search_bar_directions_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Directions,
                        contentDescription = "Generate clean-air route",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    AnimatedVisibility(
        visible = state.isSearchActive && state.searchResults.isNotEmpty(),
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height((state.searchResults.size.coerceAtMost(5) * 62).dp)
            ) {
                items(state.searchResults, key = { it.id }) { city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCity(city) }
                            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                            .testTag("search_result_${city.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (city.displaySubtitle.isNotBlank()) {
                                Text(
                                    text = city.displaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        TextButton(
                            onClick = { onAddLocation(city) },
                            modifier = Modifier.testTag("add_location_result_${city.id}")
                        ) {
                            Text("+ Add")
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutePlannerTopCard(
    state: AirPulseUiState,
    onClose: () -> Unit,
    onSetField: (RouteField?) -> Unit,
    onQueryChange: (String) -> Unit,
    onPickOrigin: (MonitoredLocation) -> Unit,
    onPickDestination: (MonitoredLocation) -> Unit,
    onSwap: () -> Unit,
    onModeChange: (TravelMode) -> Unit,
    onGenerateRoute: () -> Unit
) {
    var isExpanded by remember(state.activeRouteField, state.routeOptions.isEmpty()) {
        mutableStateOf(state.activeRouteField != null || state.routeOptions.isEmpty())
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.97f),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .pointerInput(state.routeOptions.isNotEmpty()) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -18f && state.routeOptions.isNotEmpty()) isExpanded = false
                    if (dragAmount > 18f) isExpanded = true
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
               modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = state.routeOptions.isNotEmpty()) {
                        isExpanded = !isExpanded
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
               Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                ) {
                    Text(
                        text = "Directions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!isExpanded) {
                        Text(
                            text = "${state.routeOrigin?.name ?: "Start"} \u2192 ${state.routeDestination?.name ?: "Destination"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
               }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSwap,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("swap_route_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap start and destination",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("toggle_route_expand_button")
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse directions" else "Expand directions",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("close_route_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close route planner",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically(
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                RouteEndpointRow(
                    dotColor = AqiGoodColor,
                    label = "From",
                    value = state.routeOrigin?.name ?: "Choose start location",
                    isEditing = state.activeRouteField == RouteField.ORIGIN,
                    onClick = { onSetField(RouteField.ORIGIN) },
                    testTag = "route_origin_field"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                RouteEndpointRow(
                    dotColor = AppleSystemBlue,
                    label = "To",
                    value = state.routeDestination?.name ?: "Choose destination or tap map",
                    isEditing = state.activeRouteField == RouteField.DESTINATION,
                    onClick = { onSetField(RouteField.DESTINATION) },
                    testTag = "route_destination_field"
                )
            }

            if (state.activeRouteField != null) {
                OutlinedTextField(
                    value = state.routeQuery,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            text = if (state.activeRouteField == RouteField.ORIGIN) {
                                "Search starting place…"
                            } else {
                                "Search destination or tap anywhere on map…"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.isSearchingRoutePlace) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("route_place_search_input")
                )

                val suggestions = if (state.routeQuery.length >= 2) {
                    state.routeSearchResults
                } else {
                    state.monitoredLocations
                }

                if (suggestions.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((suggestions.size.coerceAtMost(4) * 52).dp)
                    ) {
                        items(suggestions, key = { it.id }) { place ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (state.activeRouteField == RouteField.ORIGIN) {
                                            onPickOrigin(place)
                                        } else {
                                            onPickDestination(place)
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (place.displaySubtitle.isNotBlank()) {
                                        Text(
                                            text = place.displaySubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TravelMode.entries.forEach { mode ->
                    val selected = state.travelMode == mode
                    val icon = when (mode) {
                        TravelMode.WALK -> Icons.AutoMirrored.Filled.DirectionsWalk
                        TravelMode.BIKE -> Icons.AutoMirrored.Filled.DirectionsBike
                        TravelMode.DRIVE -> Icons.Default.DirectionsCar
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onModeChange(mode) }
                            .testTag("travel_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (state.routeOrigin != null && state.routeDestination != null && state.routeOptions.isEmpty() && !state.isGeneratingRoute) {
                Button(
                    onClick = onGenerateRoute,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("generate_route_button")
                ) {
                    Text("Generate Route")
                }
            }
                }
            }
        }
    }
}

@Composable
private fun RouteEndpointRow(
    dotColor: Color,
    label: String,
    value: String,
    isEditing: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                if (isEditing) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else Color.Transparent
            )
            .padding(horizontal = 12.dp, vertical = 11.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun RouteSummaryBottomCard(
    state: AirPulseUiState,
    onSelectRouteOption: (Int) -> Unit,
    onClearRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AppleGrabHandle)
                )
            }

            when {
                state.isGeneratingRoute -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Finding cleanest-air route…",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                state.routeError != null -> {
                    Text(
                        text = state.routeError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                state.selectedRoute != null -> {
                    val route = state.selectedRoute!!
                    if (state.routeOptions.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.routeOptions.forEachIndexed { idx, opt ->
                                val selected = idx == state.selectedRouteIndex
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectRouteOption(idx) }
                                        .testTag("route_option_$idx")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = opt.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "AQI ${opt.averageAqi} • ${RouteApiClient.formatDuration(opt.durationSeconds)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = opt.category.accentColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${RouteApiClient.formatDuration(route.durationSeconds)}  •  ${RouteApiClient.formatDistance(route.distanceMeters)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Route Avg AQI ${route.averageAqi} (Peak ${route.peakAqi})",
                                style = MaterialTheme.typography.bodySmall,
                                color = route.category.accentColor,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        AqiStatusPill(category = route.category, compact = true)
                    }

                    Text(
                        text = route.adviceNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onClearRoute,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("done_route_button")
                    ) {
                        Text("Done")
                    }
                }

                else -> {
                    Text(
                        text = "Pick a destination above or tap anywhere on the map to generate a clean-air route.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactPlaceBottomCard(
    state: AirPulseUiState,
    onDirections: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenAdvice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.activeSnapshot
    val forecast = snapshot?.hourlyForecast.orEmpty()
var selectedHourIndex by remember(snapshot?.location?.id, snapshot?.updatedEpochMs) {
    mutableIntStateOf(0)
}
val safeIndex = if (forecast.isNotEmpty()) selectedHourIndex.coerceIn(0, forecast.lastIndex) else 0
val selectedPoint = forecast.getOrNull(safeIndex)
val displayedAqi = if (safeIndex == 0) snapshot?.usAqi else selectedPoint?.usAqi
val category = displayedAqi?.let { AqiCategory.fromUsAqi(it) } ?: AqiCategory.GOOD
val accentColor by animateColorAsState(
    targetValue = category.accentColor,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "aqiAccent"
)
val subtitleText = if (safeIndex == 0 || selectedPoint == null) {
    state.quickVerdict
} else {
    "${selectedPoint.hourLabel}  •  PM2.5 ${"%.1f".format(selectedPoint.pm25)} µg/m³  •  O₃ ${"%.0f".format(selectedPoint.ozone)}"
}

    Surface(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(22.dp))
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AppleGrabHandle)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAdvice),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (snapshot != null) accentColor.copy(alpha = 0.12f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoadingActive && snapshot == null) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
              AnimatedContent(
    targetState = displayedAqi,
    transitionSpec = { fadeIn() togetherWith fadeOut() },
    label = "aqiCounter"
) { aqiValue ->
                  Text(
                                text = aqiValue?.toString() ?: "--",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                            Text(
                                text = "AQI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.activeLocation.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (snapshot != null) {
                            AqiStatusPill(category = category, compact = true)
                        }
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
if (forecast.size > 1) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = { if (safeIndex > 0) selectedHourIndex = safeIndex - 1 },
            enabled = safeIndex > 0,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "Previous hour",
                modifier = Modifier.size(18.dp)
            )
        }
        Slider(
            value = safeIndex.toFloat(),
            onValueChange = { selectedHourIndex = it.roundToInt() },
            valueRange = 0f..forecast.lastIndex.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = { if (safeIndex < forecast.lastIndex) selectedHourIndex = safeIndex + 1 },
            enabled = safeIndex < forecast.lastIndex,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Next hour",
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = if (safeIndex == 0) "Now" else selectedPoint?.hourLabel.orEmpty(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accentColor,
            modifier = Modifier.widthIn(min = 42.dp)
        )
    }
}

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDirections,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("directions_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Directions")
                }

                FilledTonalButton(
                    onClick = onToggleSave,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("toggle_save_location_button")
                ) {
                    Icon(
                        imageVector = if (state.isActiveLocationSaved) Icons.Default.Bookmark else Icons.Outlined.AddLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (state.isActiveLocationSaved) "Saved" else "Add Place")
                }
            }
        }
    }
}
