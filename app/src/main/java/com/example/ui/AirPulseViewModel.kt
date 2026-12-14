package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alerts.AlertScheduler
import com.example.alerts.PollutionNotificationHelper
import com.example.data.AirQualityApiClient
import com.example.data.LocationHelper
import com.example.data.PreferencesRepository
import com.example.data.RouteApiClient
import com.example.domain.AirQualitySnapshot
import com.example.domain.AlertEvent
import com.example.domain.AlertSettings
import com.example.domain.AqiRouteOption
import com.example.domain.HealthGuidanceEngine
import com.example.domain.HealthPrecaution
import com.example.domain.MapStationPin
import com.example.domain.MonitoredLocation
import com.example.domain.OutdoorActivityAdvice
import com.example.domain.SensitivityProfile
import com.example.domain.TravelMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow

enum class AppDestination(val route: String) {
    MAP("aqi_map"),
    ADVICE("advice"),
    ALERTS("alerts")
}

enum class RouteField {
    ORIGIN,
    DESTINATION
}

data class AirPulseUiState(
    val selectedTab: AppDestination = AppDestination.MAP,
    val activeLocation: MonitoredLocation = PreferencesRepository.DEFAULT_MONITORED_LOCATIONS.first(),
    val activeSnapshot: AirQualitySnapshot? = null,
    val isLoadingActive: Boolean = true,
    val errorMessage: String? = null,
    val monitoredLocations: List<MonitoredLocation> = PreferencesRepository.DEFAULT_MONITORED_LOCATIONS,
    val monitoredSnapshots: Map<String, AirQualitySnapshot> = emptyMap(),
    val mapCenterLat: Double = 37.7749,
    val mapCenterLon: Double = -122.4194,
    val mapZoom: Float = 11.0f,
    val cameraMoveToken: Long = 0L,
    val zoomCommand: Pair<Long, Float>? = null,
    // Search & Add Location
    val searchQuery: String = "",
    val searchResults: List<MonitoredLocation> = emptyList(),
    val isSearching: Boolean = false,
    val isSearchActive: Boolean = false,
    // Clean-Air Route Planner
    val isRouteMode: Boolean = false,
    val routeOrigin: MonitoredLocation? = null,
    val routeDestination: MonitoredLocation? = null,
    val activeRouteField: RouteField? = null,
    val routeQuery: String = "",
    val routeSearchResults: List<MonitoredLocation> = emptyList(),
    val isSearchingRoutePlace: Boolean = false,
    val travelMode: TravelMode = TravelMode.WALK,
    val routeOptions: List<AqiRouteOption> = emptyList(),
    val selectedRouteIndex: Int = 0,
    val isGeneratingRoute: Boolean = false,
    val routeError: String? = null,
    // Alerts & Guidance
    val alertSettings: AlertSettings = AlertSettings(),
    val alertHistory: List<AlertEvent> = emptyList(),
    val hasNotificationPermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isCheckingAlertsNow: Boolean = false,
    val activityAdvice: List<OutdoorActivityAdvice> = emptyList(),
    val healthPrecautions: List<HealthPrecaution> = emptyList(),
    val quickVerdict: String = "Loading live air quality…",
    val snackbarMessage: String? = null,
    // API Key
    val apiKey: String = "",
    val isApiKeyLoaded: Boolean = false,
    val showApiKeyPrompt: Boolean = false
) {
    val isActiveLocationSaved: Boolean
        get() = monitoredLocations.any {
            it.id == activeLocation.id ||
                (abs(it.latitude - activeLocation.latitude) < 0.02 &&
                    abs(it.longitude - activeLocation.longitude) < 0.02)
        }

    val selectedRoute: AqiRouteOption?
        get() = routeOptions.getOrNull(selectedRouteIndex) ?: routeOptions.firstOrNull()
}

class AirPulseViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val apiClient = AirQualityApiClient()
    private val routeClient = RouteApiClient()
    private val prefsRepo = PreferencesRepository(appContext)
    private val locationHelper = LocationHelper(appContext)

    private val _uiState = MutableStateFlow(
        AirPulseUiState(
            hasNotificationPermission = PollutionNotificationHelper.hasNotificationPermission(appContext),
            hasLocationPermission = locationHelper.hasLocationPermission()
        )
    )
    val uiState: StateFlow<AirPulseUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var routeSearchJob: Job? = null
    private var initialized = false

    init {
        PollutionNotificationHelper.ensureNotificationChannel(appContext)
        observePreferences()
        observeApiKey()
    }

    private fun observeApiKey() {
        viewModelScope.launch {
            prefsRepo.apiKeyFlow.collect { storedKey ->
                _uiState.update { state ->
                    val shouldPrompt = !state.isApiKeyLoaded && storedKey.isBlank()
                    state.copy(
                        apiKey = storedKey,
                        isApiKeyLoaded = true,
                        showApiKeyPrompt = if (shouldPrompt) true else state.showApiKeyPrompt
                    )
                }
            }
        }
    }

    fun saveApiKey(key: String) {
        val trimmed = key.trim()
        viewModelScope.launch {
            prefsRepo.updateApiKey(trimmed)
            _uiState.update {
                it.copy(
                    apiKey = trimmed,
                    showApiKeyPrompt = false,
                    snackbarMessage = if (trimmed.isNotEmpty()) "API key saved." else "API key cleared."
                )
            }
        }
    }

    fun dismissApiKeyPrompt() {
        _uiState.update { it.copy(showApiKeyPrompt = false) }
    }

    fun openApiKeyPrompt() {
        _uiState.update { it.copy(showApiKeyPrompt = true) }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            combine(
                prefsRepo.alertSettingsFlow,
                prefsRepo.monitoredLocationsFlow,
                prefsRepo.alertHistoryFlow,
                prefsRepo.activeLocationIdFlow
            ) { settings, locations, history, activeId ->
                Quadruple(settings, locations, history, activeId)
            }.collect { (settings, locations, history, activeId) ->
                _uiState.update { state ->
                    val resolvedActive = if (!initialized) {
                        locations.firstOrNull { it.id == activeId } ?: locations.first()
                    } else {
                        state.activeLocation
                    }
                    val snapshot = state.activeSnapshot
                    state.copy(
                        alertSettings = settings,
                        monitoredLocations = locations,
                        alertHistory = history,
                        activeLocation = resolvedActive,
                        activityAdvice = snapshot?.let {
                            HealthGuidanceEngine.buildActivityRecommendations(it, settings.sensitivityProfile)
                        } ?: state.activityAdvice,
                        healthPrecautions = snapshot?.let {
                            HealthGuidanceEngine.buildHealthPrecautions(it, settings.sensitivityProfile)
                        } ?: state.healthPrecautions,
                        quickVerdict = snapshot?.let {
                            HealthGuidanceEngine.quickVerdictSummary(it, settings.sensitivityProfile)
                        } ?: state.quickVerdict
                    )
                }

                AlertScheduler.syncPeriodicMonitoring(
                    context = appContext,
                    enabled = settings.alertsEnabled,
                    intervalMinutes = settings.intervalMinutes
                )

                if (!initialized) {
                    initialized = true
                    val startLoc = _uiState.value.activeLocation
                    _uiState.update {
                        it.copy(
                            mapCenterLat = startLoc.latitude,
                            mapCenterLon = startLoc.longitude
                        )
                    }
                    loadAirQualityForLocation(startLoc, recenterMap = true)
                    refreshMonitoredLocationsBatch(locations)
                }
            }
        }
    }

    fun selectTab(tab: AppDestination) {
        _uiState.update { it.copy(selectedTab = tab, isSearchActive = false) }
    }

    fun refreshPermissionStates() {
        _uiState.update {
            it.copy(
                hasNotificationPermission = PollutionNotificationHelper.hasNotificationPermission(appContext),
                hasLocationPermission = locationHelper.hasLocationPermission()
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun adjustZoom(delta: Float) {
        _uiState.update { state ->
            val nextToken = (state.zoomCommand?.first ?: 0L) + 1L
            state.copy(zoomCommand = nextToken to delta)
        }
    }

    fun handleMapTap(lat: Double, lon: Double) {
        val state = _uiState.value
        if (state.isRouteMode) {
            val tapped = MonitoredLocation(
                id = "route_pt_${String.format(Locale.US, "%.3f_%.3f", lat, lon)}",
                name = String.format(Locale.US, "Map Pin (%.3f, %.3f)", lat, lon),
                region = "",
                country = "",
                latitude = lat,
                longitude = lon
            )
            if (state.activeRouteField == RouteField.ORIGIN) {
                selectRouteOrigin(tapped)
            } else {
                selectRouteDestination(tapped)
            }
            return
        }

        val location = MonitoredLocation(
            id = "pin_${String.format(Locale.US, "%.3f_%.3f", lat, lon)}",
            name = String.format(Locale.US, "Pin %.2f°, %.2f°", lat, lon),
            region = "",
            country = "",
            latitude = lat,
            longitude = lon
        )
        loadAirQualityForLocation(location, recenterMap = false)
    }

    fun selectCity(location: MonitoredLocation, recenterMap: Boolean = true) {
        _uiState.update {
            it.copy(
                isSearchActive = false,
                searchQuery = "",
                searchResults = emptyList()
            )
        }
        viewModelScope.launch {
            prefsRepo.setActiveLocationId(location.id)
        }
        loadAirQualityForLocation(location, recenterMap = recenterMap)
    }

    fun addAndSelectLocation(location: MonitoredLocation) {
        viewModelScope.launch {
            prefsRepo.addOrUpdateLocation(location)
            prefsRepo.setActiveLocationId(location.id)
            showMessage("Added ${location.name}")
            selectCity(location, recenterMap = true)
            refreshMonitoredLocationsBatch()
        }
    }

    fun refreshActiveLocation() {
        loadAirQualityForLocation(_uiState.value.activeLocation, recenterMap = false)
        refreshMonitoredLocationsBatch(_uiState.value.monitoredLocations)
    }

    private fun loadAirQualityForLocation(location: MonitoredLocation, recenterMap: Boolean) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    activeLocation = location,
                    isLoadingActive = true,
                    errorMessage = null,
                    mapCenterLat = if (recenterMap) location.latitude else state.mapCenterLat,
                    mapCenterLon = if (recenterMap) location.longitude else state.mapCenterLon,
                    mapZoom = if (recenterMap) 11.0f else state.mapZoom,
                    cameraMoveToken = if (recenterMap) state.cameraMoveToken + 1 else state.cameraMoveToken
                )
            }

            val result = apiClient.fetchAirQuality(location)
            result.onSuccess { snapshot ->
                val profile = _uiState.value.alertSettings.sensitivityProfile
                val advice = HealthGuidanceEngine.buildActivityRecommendations(snapshot, profile)
                val precautions = HealthGuidanceEngine.buildHealthPrecautions(snapshot, profile)
                val quick = HealthGuidanceEngine.quickVerdictSummary(snapshot, profile)

                _uiState.update { state ->
                    val updatedMap = state.monitoredSnapshots.toMutableMap()
                    updatedMap[location.id] = snapshot
                    state.copy(
                        activeSnapshot = snapshot,
                        monitoredSnapshots = updatedMap,
                        isLoadingActive = false,
                        errorMessage = null,
                        activityAdvice = advice,
                        healthPrecautions = precautions,
                        quickVerdict = quick
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingActive = false,
                        errorMessage = err.message ?: "Unable to load live air quality."
                    )
                }
            }
        }
    }

    fun refreshMonitoredLocationsBatch(locations: List<MonitoredLocation> = _uiState.value.monitoredLocations) {
        viewModelScope.launch {
            apiClient.fetchBatchAirQuality(locations).onSuccess { batch ->
                _uiState.update { state ->
                    val merged = state.monitoredSnapshots.toMutableMap()
                    batch.forEach { (id, snap) ->
                        val existing = merged[id]
                        merged[id] = if (existing != null && snap.hourlyForecast.isEmpty()) {
                            snap.copy(
                                hourlyForecast = existing.hourlyForecast,
                                bestOutdoorWindow = existing.bestOutdoorWindow,
                                bestWindowAqi = existing.bestWindowAqi
                            )
                        } else {
                            snap
                        }
                    }
                    state.copy(monitoredSnapshots = merged)
                }
            }
        }
    }

    fun locateUserDevice() {
        viewModelScope.launch {
            refreshPermissionStates()
            val locResult = locationHelper.getCurrentLocation()
            locResult.onSuccess { gpsLocation ->
                prefsRepo.addOrUpdateLocation(gpsLocation)
                prefsRepo.setActiveLocationId(gpsLocation.id)
                loadAirQualityForLocation(gpsLocation, recenterMap = true)
                if (_uiState.value.isRouteMode && _uiState.value.routeOrigin == null) {
                    _uiState.update { it.copy(routeOrigin = gpsLocation) }
                }
                showMessage("Located: ${gpsLocation.name}")
            }.onFailure {
                showMessage("Could not get location right now. Try searching a city.")
            }
        }
    }

    // --- Place Search ---
    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isSearchActive = active,
                searchQuery = if (!active) "" else it.searchQuery,
                searchResults = if (!active) emptyList() else it.searchResults
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearchActive = true) }
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(260)
            _uiState.update { it.copy(isSearching = true) }
            apiClient.searchCities(query)
                .onSuccess { cities ->
                    _uiState.update { it.copy(searchResults = cities, isSearching = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isSearching = false) }
                }
        }
    }

    // --- Clean-Air Route Planner ---
    fun openRoutePlanner(destination: MonitoredLocation? = null) {
        val state = _uiState.value
        val start = state.routeOrigin ?: state.activeLocation
        _uiState.update {
            it.copy(
                selectedTab = AppDestination.MAP,
                isSearchActive = false,
                isRouteMode = true,
                routeOrigin = start,
                routeDestination = destination ?: it.routeDestination,
                activeRouteField = if (destination == null) RouteField.DESTINATION else null,
                routeQuery = "",
                routeSearchResults = emptyList(),
                routeError = null
            )
        }
        if (destination != null) {
            generateRoute()
        }
    }

    fun closeRoutePlanner() {
        _uiState.update {
            it.copy(
                isRouteMode = false,
                activeRouteField = null,
                routeQuery = "",
                routeSearchResults = emptyList(),
                routeOptions = emptyList(),
                selectedRouteIndex = 0,
                routeError = null,
                isGeneratingRoute = false
            )
        }
    }

    fun setActiveRouteField(field: RouteField?) {
        _uiState.update {
            it.copy(
                activeRouteField = field,
                routeQuery = "",
                routeSearchResults = emptyList()
            )
        }
    }

    fun onRouteQueryChanged(query: String) {
        _uiState.update { it.copy(routeQuery = query) }
        routeSearchJob?.cancel()
        if (query.trim().length < 2) {
            _uiState.update { it.copy(routeSearchResults = emptyList(), isSearchingRoutePlace = false) }
            return
        }
        routeSearchJob = viewModelScope.launch {
            delay(260)
            _uiState.update { it.copy(isSearchingRoutePlace = true) }
            apiClient.searchCities(query)
                .onSuccess { places ->
                    _uiState.update { it.copy(routeSearchResults = places, isSearchingRoutePlace = false) }
                }
                .onFailure {
                    _uiState.update { it.copy(isSearchingRoutePlace = false) }
                }
        }
    }

    fun selectRouteOrigin(location: MonitoredLocation) {
        _uiState.update {
            it.copy(
                routeOrigin = location,
                activeRouteField = if (it.routeDestination == null) RouteField.DESTINATION else null,
                routeQuery = "",
                routeSearchResults = emptyList(),
                routeError = null
            )
        }
        if (_uiState.value.routeDestination != null) {
            generateRoute()
        }
    }

    fun selectRouteDestination(location: MonitoredLocation) {
        _uiState.update {
            it.copy(
                routeDestination = location,
                activeRouteField = null,
                routeQuery = "",
                routeSearchResults = emptyList(),
                routeError = null
            )
        }
        if (_uiState.value.routeOrigin != null) {
            generateRoute()
        }
    }

    fun swapRouteEndpoints() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                routeOrigin = state.routeDestination,
                routeDestination = state.routeOrigin,
                routeError = null
            )
        }
        if (_uiState.value.routeOrigin != null && _uiState.value.routeDestination != null) {
            generateRoute()
        }
    }

    fun setTravelMode(mode: TravelMode) {
        _uiState.update { it.copy(travelMode = mode) }
        if (_uiState.value.routeOrigin != null && _uiState.value.routeDestination != null) {
            generateRoute()
        }
    }

    fun selectRouteOption(index: Int) {
        _uiState.update { it.copy(selectedRouteIndex = index) }
    }

    fun generateRoute() {
        val state = _uiState.value
        val origin = state.routeOrigin ?: return
        val dest = state.routeDestination ?: return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingRoute = true,
                    routeError = null,
                    activeRouteField = null
                )
            }
            val result = routeClient.generateCleanAirRoutes(origin, dest, state.travelMode)
            result.onSuccess { routes ->
                val primary = routes.first()
                val minLat = primary.points.minOf { it.latitude }
                val maxLat = primary.points.maxOf { it.latitude }
                val minLon = primary.points.minOf { it.longitude }
                val maxLon = primary.points.maxOf { it.longitude }
                val centerLat = (minLat + maxLat) / 2.0
                val centerLon = (minLon + maxLon) / 2.0
                val latSpan = max(0.015, (maxLat - minLat) * 1.9)
                val lonSpan = max(0.015, (maxLon - minLon) * 1.9)
                val maxSpan = max(latSpan, lonSpan)
                val fitZoom = (ln(360.0 / maxSpan) / ln(2.0)).toFloat().coerceIn(4.0f, 14.0f)

                _uiState.update {
                    it.copy(
                        routeOptions = routes,
                        selectedRouteIndex = 0,
                        isGeneratingRoute = false,
                        routeError = null,
                        mapCenterLat = centerLat,
                        mapCenterLon = centerLon,
                        mapZoom = fitZoom
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isGeneratingRoute = false,
                        routeOptions = emptyList(),
                        routeError = err.message ?: "No route found between these places."
                    )
                }
            }
        }
    }

    // --- Saved Locations & Alerts ---
    fun toggleSaveActiveLocation() {
        val state = _uiState.value
        val active = state.activeLocation
        viewModelScope.launch {
            if (state.isActiveLocationSaved) {
                if (state.monitoredLocations.size <= 1) {
                    showMessage("Keep at least one saved location.")
                } else {
                    prefsRepo.removeLocation(active.id)
                    showMessage("Removed ${active.name}")
                }
            } else {
                prefsRepo.addOrUpdateLocation(active)
                showMessage("Added ${active.name}")
                refreshMonitoredLocationsBatch()
            }
        }
    }

    fun removeMonitoredLocation(locationId: String) {
        viewModelScope.launch {
            if (_uiState.value.monitoredLocations.size <= 1) {
                showMessage("Keep at least one saved location.")
            } else {
                prefsRepo.removeLocation(locationId)
                showMessage("Location removed.")
            }
        }
    }

    fun setSensitivityProfile(profile: SensitivityProfile) {
        viewModelScope.launch {
            prefsRepo.updateSensitivityProfile(profile)
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.updateAlertsEnabled(enabled)
            AlertScheduler.syncPeriodicMonitoring(
                context = appContext,
                enabled = enabled,
                intervalMinutes = _uiState.value.alertSettings.intervalMinutes
            )
        }
    }

    fun setAlertThreshold(aqi: Int) {
        viewModelScope.launch {
            prefsRepo.updateThresholdAqi(aqi)
        }
    }

    fun checkMonitoredCitiesForAlertsNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAlertsNow = true) }
            val settings = _uiState.value.alertSettings
            val locations = _uiState.value.monitoredLocations
            val result = apiClient.fetchBatchAirQuality(locations)

            result.onSuccess { batch ->
                _uiState.update { state ->
                    val merged = state.monitoredSnapshots.toMutableMap()
                    merged.putAll(batch)
                    state.copy(monitoredSnapshots = merged, isCheckingAlertsNow = false)
                }

                val exceeding = batch.values
                    .filter { it.usAqi >= settings.thresholdAqi }
                    .sortedByDescending { it.usAqi }

                if (exceeding.isEmpty()) {
                    showMessage("All saved locations are below ${settings.thresholdAqi} AQI.")
                } else {
                    var sentCount = 0
                    exceeding.take(3).forEachIndexed { idx, snap ->
                        val summary = HealthGuidanceEngine.quickVerdictSummary(snap, settings.sensitivityProfile)
                        val sent = PollutionNotificationHelper.sendPollutionAlert(
                            context = appContext,
                            locationName = snap.location.name,
                            usAqi = snap.usAqi,
                            dominantPollutant = snap.dominantPollutant,
                            precautionSummary = summary,
                            notificationId = 5100 + idx
                        )
                        if (sent) sentCount++
                        prefsRepo.recordAlertEvent(
                            AlertEvent(
                                id = UUID.randomUUID().toString(),
                                locationName = snap.location.name,
                                usAqi = snap.usAqi,
                                dominantPollutant = snap.dominantPollutant,
                                message = summary,
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                    }
                    showMessage(
                        if (sentCount > 0) "Alert sent for ${exceeding.first().location.name} (AQI ${exceeding.first().usAqi})."
                        else "${exceeding.first().location.name} is above threshold — allow notifications to get alerts."
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isCheckingAlertsNow = false) }
                showMessage("Could not check locations right now.")
            }
        }
    }

    fun sendLiveTestAlert() {
        viewModelScope.launch {
            refreshPermissionStates()
            val state = _uiState.value
            val snap = state.activeSnapshot
            val city = snap?.location?.name ?: state.activeLocation.name
            val aqi = snap?.usAqi ?: state.alertSettings.thresholdAqi
            val dominant = snap?.dominantPollutant ?: "PM2.5"
            val summary = snap?.let {
                HealthGuidanceEngine.quickVerdictSummary(it, state.alertSettings.sensitivityProfile)
            } ?: "Check AirPulse for live air quality precautions."

            val delivered = PollutionNotificationHelper.sendPollutionAlert(
                context = appContext,
                locationName = city,
                usAqi = aqi,
                dominantPollutant = dominant,
                precautionSummary = summary,
                notificationId = 5999
            )
            if (delivered) {
                prefsRepo.recordAlertEvent(
                    AlertEvent(
                        id = UUID.randomUUID().toString(),
                        locationName = city,
                        usAqi = aqi,
                        dominantPollutant = dominant,
                        message = summary,
                        timestampMs = System.currentTimeMillis()
                    )
                )
                showMessage("Test alert sent for $city.")
            } else {
                showMessage("Allow notifications to receive alerts.")
            }
        }
    }

    fun clearAlertHistory() {
        viewModelScope.launch {
            prefsRepo.clearAlertHistory()
        }
    }

    private fun spanForZoom(zoom: Float): Double {
        return (360.0 / 2.0.pow(zoom.toDouble())) * 1.35
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )
}
