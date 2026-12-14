package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AlertEvent
import com.example.domain.AlertSettings
import com.example.domain.MonitoredLocation
import com.example.domain.SensitivityProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.airPulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "airpulse_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val THRESHOLD_AQI = intPreferencesKey("threshold_aqi")
        val INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val SENSITIVITY_PROFILE = stringPreferencesKey("sensitivity_profile")
        val MONITORED_LOCATIONS_JSON = stringPreferencesKey("monitored_locations_json")
        val ALERT_HISTORY_JSON = stringPreferencesKey("alert_history_json")
        val ACTIVE_LOCATION_ID = stringPreferencesKey("active_location_id")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    }

    val alertSettingsFlow: Flow<AlertSettings> = context.airPulseDataStore.data.map { prefs ->
        AlertSettings(
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: true,
            thresholdAqi = prefs[Keys.THRESHOLD_AQI] ?: 101,
            intervalMinutes = prefs[Keys.INTERVAL_MINUTES] ?: 60,
            sensitivityProfile = SensitivityProfile.fromNameOrDefault(prefs[Keys.SENSITIVITY_PROFILE])
        )
    }

    val monitoredLocationsFlow: Flow<List<MonitoredLocation>> = context.airPulseDataStore.data.map { prefs ->
        val json = prefs[Keys.MONITORED_LOCATIONS_JSON]
        if (json.isNullOrBlank()) {
            DEFAULT_MONITORED_LOCATIONS
        } else {
            parseLocations(json).ifEmpty { DEFAULT_MONITORED_LOCATIONS }
        }
    }

    val alertHistoryFlow: Flow<List<AlertEvent>> = context.airPulseDataStore.data.map { prefs ->
        val json = prefs[Keys.ALERT_HISTORY_JSON]
        if (json.isNullOrBlank()) emptyList() else parseAlertEvents(json)
    }

    val activeLocationIdFlow: Flow<String?> = context.airPulseDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_LOCATION_ID]
    }

    val apiKeyFlow: Flow<String> = context.airPulseDataStore.data.map { prefs ->
        prefs[Keys.GEMINI_API_KEY].orEmpty()
    }

    suspend fun getAlertSettingsSnapshot(): AlertSettings = alertSettingsFlow.first()

    suspend fun getMonitoredLocationsSnapshot(): List<MonitoredLocation> = monitoredLocationsFlow.first()

    suspend fun updateAlertsEnabled(enabled: Boolean) {
        context.airPulseDataStore.edit { it[Keys.ALERTS_ENABLED] = enabled }
    }

    suspend fun updateThresholdAqi(threshold: Int) {
        context.airPulseDataStore.edit { it[Keys.THRESHOLD_AQI] = threshold.coerceIn(50, 300) }
    }

    suspend fun updateIntervalMinutes(minutes: Int) {
        context.airPulseDataStore.edit { it[Keys.INTERVAL_MINUTES] = minutes.coerceAtLeast(15) }
    }

    suspend fun updateSensitivityProfile(profile: SensitivityProfile) {
        context.airPulseDataStore.edit { it[Keys.SENSITIVITY_PROFILE] = profile.name }
    }

    suspend fun setActiveLocationId(id: String) {
        context.airPulseDataStore.edit { it[Keys.ACTIVE_LOCATION_ID] = id }
    }

    suspend fun updateApiKey(apiKey: String) {
        context.airPulseDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun addOrUpdateLocation(location: MonitoredLocation) {
        context.airPulseDataStore.edit { prefs ->
            val current = prefs[Keys.MONITORED_LOCATIONS_JSON]
                ?.let { parseLocations(it) }
                ?.ifEmpty { DEFAULT_MONITORED_LOCATIONS }
                ?: DEFAULT_MONITORED_LOCATIONS

            val mutable = current.toMutableList()
            val existingIdx = if (location.isCurrentGps) {
                mutable.indexOfFirst { it.isCurrentGps }
            } else {
                mutable.indexOfFirst { it.id == location.id }
            }
            if (existingIdx >= 0) {
                mutable[existingIdx] = location
            } else {
                if (location.isCurrentGps) {
                    mutable.add(0, location)
                } else {
                    mutable.add(location)
                }
            }
            prefs[Keys.MONITORED_LOCATIONS_JSON] = encodeLocations(mutable)
        }
    }

    suspend fun removeLocation(locationId: String) {
        context.airPulseDataStore.edit { prefs ->
            val current = prefs[Keys.MONITORED_LOCATIONS_JSON]
                ?.let { parseLocations(it) }
                ?.ifEmpty { DEFAULT_MONITORED_LOCATIONS }
                ?: DEFAULT_MONITORED_LOCATIONS
            val filtered = current.filterNot { it.id == locationId }
            if (filtered.isNotEmpty()) {
                prefs[Keys.MONITORED_LOCATIONS_JSON] = encodeLocations(filtered)
            }
        }
    }

    suspend fun recordAlertEvent(event: AlertEvent) {
        context.airPulseDataStore.edit { prefs ->
            val current = prefs[Keys.ALERT_HISTORY_JSON]
                ?.let { parseAlertEvents(it) }
                ?: emptyList()
            val updated = (listOf(event) + current).take(20)
            prefs[Keys.ALERT_HISTORY_JSON] = encodeAlertEvents(updated)
        }
    }

    suspend fun clearAlertHistory() {
        context.airPulseDataStore.edit { prefs ->
            prefs[Keys.ALERT_HISTORY_JSON] = "[]"
        }
    }

    private fun encodeLocations(list: List<MonitoredLocation>): String {
        val arr = JSONArray()
        list.forEach { loc ->
            arr.put(
                JSONObject().apply {
                    put("id", loc.id)
                    put("name", loc.name)
                    put("region", loc.region)
                    put("country", loc.country)
                    put("latitude", loc.latitude)
                    put("longitude", loc.longitude)
                    put("isCurrentGps", loc.isCurrentGps)
                }
            )
        }
        return arr.toString()
    }

    private fun parseLocations(json: String): List<MonitoredLocation> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    MonitoredLocation(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        region = obj.optString("region", ""),
                        country = obj.optString("country", ""),
                        latitude = obj.getDouble("latitude"),
                        longitude = obj.getDouble("longitude"),
                        isCurrentGps = obj.optBoolean("isCurrentGps", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun encodeAlertEvents(list: List<AlertEvent>): String {
        val arr = JSONArray()
        list.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("locationName", ev.locationName)
                    put("usAqi", ev.usAqi)
                    put("dominantPollutant", ev.dominantPollutant)
                    put("message", ev.message)
                    put("timestampMs", ev.timestampMs)
                }
            )
        }
        return arr.toString()
    }

    private fun parseAlertEvents(json: String): List<AlertEvent> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    AlertEvent(
                        id = obj.getString("id"),
                        locationName = obj.getString("locationName"),
                        usAqi = obj.getInt("usAqi"),
                        dominantPollutant = obj.optString("dominantPollutant", "PM2.5"),
                        message = obj.getString("message"),
                        timestampMs = obj.getLong("timestampMs")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    companion object {
        // Clean single starter location until the user locates themselves or adds places
        val DEFAULT_MONITORED_LOCATIONS: List<MonitoredLocation> = listOf(
            MonitoredLocation("sf", "San Francisco", "California", "United States", 37.7749, -122.4194)
        )

        val GLOBAL_REFERENCE_HUBS: List<MonitoredLocation> = DEFAULT_MONITORED_LOCATIONS + listOf(
            MonitoredLocation("nyc", "New York", "New York", "United States", 40.7128, -74.0060),
            MonitoredLocation("delhi", "New Delhi", "Delhi", "India", 28.6139, 77.2090),
            MonitoredLocation("london", "London", "England", "United Kingdom", 51.5072, -0.1276),
            MonitoredLocation("tokyo", "Tokyo", "Tokyo", "Japan", 35.6762, 139.6503),
            MonitoredLocation("la", "Los Angeles", "California", "United States", 34.0522, -118.2437),
            MonitoredLocation("chicago", "Chicago", "Illinois", "United States", 41.8781, -87.6298),
            MonitoredLocation("seattle", "Seattle", "Washington", "United States", 47.6062, -122.3321),
            MonitoredLocation("paris", "Paris", "Île-de-France", "France", 48.8566, 2.3522),
            MonitoredLocation("berlin", "Berlin", "Berlin", "Germany", 52.5200, 13.4050),
            MonitoredLocation("mumbai", "Mumbai", "Maharashtra", "India", 19.0760, 72.8777),
            MonitoredLocation("bengaluru", "Bengaluru", "Karnataka", "India", 12.9716, 77.5946),
            MonitoredLocation("singapore", "Singapore", "", "Singapore", 1.3521, 103.8198),
            MonitoredLocation("seoul", "Seoul", "", "South Korea", 37.5665, 126.9780),
            MonitoredLocation("sydney", "Sydney", "NSW", "Australia", -33.8688, 151.2093),
            MonitoredLocation("saopaulo", "São Paulo", "SP", "Brazil", -23.5505, -46.6333),
            MonitoredLocation("cairo", "Cairo", "", "Egypt", 30.0444, 31.2357)
        )
    }
}
