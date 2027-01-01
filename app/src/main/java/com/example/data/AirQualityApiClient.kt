package com.example.data

import com.example.domain.AirQualitySnapshot
import com.example.domain.HealthGuidanceEngine
import com.example.domain.HourlyForecastPoint
import com.example.domain.MapStationPin
import com.example.domain.MonitoredLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Real-time Air Quality & Geocoding client powered by Open-Meteo (free, global, no API key required).
 */
class AirQualityApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun fetchAirQuality(location: MonitoredLocation): Result<AirQualitySnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://air-quality-api.open-meteo.com/v1/air-quality".toHttpUrl().newBuilder()
                    .addQueryParameter("latitude", formatCoord(location.latitude))
                    .addQueryParameter("longitude", formatCoord(location.longitude))
                    .addQueryParameter(
                        "current",
                        "us_aqi,european_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,dust,uv_index"
                    )
                    .addQueryParameter("hourly", "us_aqi,pm2_5,ozone,uv_index")
                    .addQueryParameter("forecast_days", "2")
                    .addQueryParameter("timezone", "auto")
                    .build()

                val body = executeGet(url.toString())
                val root = JSONObject(body)
                parseSnapshot(root, location)
            }
        }

    suspend fun fetchBatchAirQuality(
        locations: List<MonitoredLocation>
    ): Result<Map<String, AirQualitySnapshot>> = withContext(Dispatchers.IO) {
        if (locations.isEmpty()) return@withContext Result.success(emptyMap())
        if (locations.size == 1) {
            return@withContext fetchAirQuality(locations.first()).map { mapOf(locations.first().id to it) }
        }
        runCatching {
            val lats = locations.joinToString(",") { formatCoord(it.latitude) }
            val lons = locations.joinToString(",") { formatCoord(it.longitude) }
            val url = "https://air-quality-api.open-meteo.com/v1/air-quality".toHttpUrl().newBuilder()
                .addQueryParameter("latitude", lats)
                .addQueryParameter("longitude", lons)
                .addQueryParameter(
                    "current",
                    "us_aqi,european_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone,dust,uv_index"
                )
                .addQueryParameter("timezone", "auto")
                .build()

            val body = executeGet(url.toString())
            val results = mutableMapOf<String, AirQualitySnapshot>()
            if (body.trimStart().startsWith("[")) {
                val array = JSONArray(body)
                for (i in 0 until minOf(array.length(), locations.size)) {
                    val obj = array.getJSONObject(i)
                    val loc = locations[i]
                    results[loc.id] = parseSnapshot(obj, loc)
                }
            } else {
                val obj = JSONObject(body)
                val loc = locations.first()
                results[loc.id] = parseSnapshot(obj, loc)
            }
            results
        }
    }

    suspend fun searchCities(query: String): Result<List<MonitoredLocation>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            val photonResult = runCatching { searchPhotonPlaces(trimmed) }
            if (photonResult.isSuccess && photonResult.getOrNull()?.isNotEmpty() == true) {
                return@withContext photonResult
            }
            val nominatimResult = runCatching { searchNominatimPlaces(trimmed) }
            if (nominatimResult.isSuccess && nominatimResult.getOrNull()?.isNotEmpty() == true) {
                return@withContext nominatimResult
            }
            searchOpenMeteoCities(trimmed)
        }

    private fun searchPhotonPlaces(query: String): List<MonitoredLocation> {
        val url = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("limit", "10")
            .addQueryParameter("lang", "en")
            .build()

        val body = executeGet(url.toString())
        val root = JSONObject(body)
        val features = root.optJSONArray("features") ?: return emptyList()
        val locations = mutableListOf<MonitoredLocation>()
        for (i in 0 until features.length()) {
            val feature = features.optJSONObject(i) ?: continue
            val geometry = feature.optJSONObject("geometry") ?: continue
            val coords = geometry.optJSONArray("coordinates") ?: continue
            if (coords.length() < 2) continue
            val lon = coords.optDouble(0)
            val lat = coords.optDouble(1)
            val props = feature.optJSONObject("properties") ?: continue
            val name = props.optString("name", "").ifBlank {
                props.optString("street", "").ifBlank {
                    props.optString("city", "Unknown")
                }
            }
            val region = listOfNotNull(
                props.optString("street").takeIf { it.isNotBlank() && it != name },
                props.optString("district").takeIf { it.isNotBlank() && it != name },
                props.optString("locality").takeIf { it.isNotBlank() && it != name },
                props.optString("city").takeIf { it.isNotBlank() && it != name },
                props.optString("state").takeIf { it.isNotBlank() && it != name }
            ).distinct().joinToString(", ")
            val country = props.optString("country", "")
            val osmId = props.optLong("osm_id", i.toLong())
            locations.add(
                MonitoredLocation(
                    id = "photon_${osmId}_$i",
                    name = name,
                    region = region,
                    country = country,
                    latitude = lat,
                    longitude = lon
                )
            )
        }
        return locations
    }

    private fun searchNominatimPlaces(query: String): List<MonitoredLocation> {
        val url = "https://nominatim.openstreetmap.org/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query)
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("addressdetails", "1")
            .addQueryParameter("limit", "8")
            .addQueryParameter("accept-language", "en")
            .build()

        val body = executeGet(url.toString())
        val resultsArr = JSONArray(body)
        val locations = mutableListOf<MonitoredLocation>()
        for (i in 0 until resultsArr.length()) {
            val item = resultsArr.getJSONObject(i)
            val lat = item.optString("lat").toDoubleOrNull() ?: continue
            val lon = item.optString("lon").toDoubleOrNull() ?: continue
            val address = item.optJSONObject("address")
            val displayName = item.optString("display_name", "")
            val primaryName = item.optString("name", "").ifBlank {
                displayName.substringBefore(",").trim().ifBlank { "Unknown" }
            }
            val cityOrDistrict = listOfNotNull(
                address?.optString("suburb")?.takeIf { it.isNotBlank() && it != primaryName },
                address?.optString("city")?.takeIf { it.isNotBlank() && it != primaryName }
                    ?: address?.optString("town")?.takeIf { it.isNotBlank() && it != primaryName }
                    ?: address?.optString("village")?.takeIf { it.isNotBlank() && it != primaryName },
                address?.optString("state")?.takeIf { it.isNotBlank() && it != primaryName }
            ).distinct().joinToString(", ")
            val country = address?.optString("country", "") ?: ""
            val id = "place_${item.optLong("place_id", i.toLong())}"
            locations.add(
                MonitoredLocation(
                    id = id,
                    name = primaryName,
                    region = cityOrDistrict,
                    country = country,
                    latitude = lat,
                    longitude = lon
                )
            )
        }
        return locations
    }

    private fun searchOpenMeteoCities(query: String): Result<List<MonitoredLocation>> =
        runCatching {
            val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
                .addQueryParameter("name", query)
                .addQueryParameter("count", "8")
                .addQueryParameter("language", "en")
                .addQueryParameter("format", "json")
                .build()

            val body = executeGet(url.toString())
            val root = JSONObject(body)
            val resultsArr = root.optJSONArray("results") ?: return@runCatching emptyList()
            val locations = mutableListOf<MonitoredLocation>()
            for (i in 0 until resultsArr.length()) {
                val item = resultsArr.getJSONObject(i)
                val lat = item.optDouble("latitude", Double.NaN)
                val lon = item.optDouble("longitude", Double.NaN)
                if (lat.isNaN() || lon.isNaN()) continue
                val name = item.optString("name", "Unknown")
                val region = item.optString("admin1", "")
                val country = item.optString("country", "")
                val id = "city_${item.optLong("id", i.toLong())}"
                locations.add(
                    MonitoredLocation(
                        id = id,
                        name = name,
                        region = region,
                        country = country,
                        latitude = lat,
                        longitude = lon
                    )
                )
            }
            locations
        }

    private fun parseSnapshot(root: JSONObject, location: MonitoredLocation): AirQualitySnapshot {
        val current = root.optJSONObject("current")
            ?: throw IOException("Missing current air quality block")

        val usAqi = current.optDouble("us_aqi", 0.0).roundToInt().coerceAtLeast(0)
        val europeanAqi = current.optDouble("european_aqi", 0.0).roundToInt().coerceAtLeast(0)
        val pm25 = current.optDouble("pm2_5", 0.0).coerceAtLeast(0.0)
        val pm10 = current.optDouble("pm10", 0.0).coerceAtLeast(0.0)
        val ozone = current.optDouble("ozone", 0.0).coerceAtLeast(0.0)
        val no2 = current.optDouble("nitrogen_dioxide", 0.0).coerceAtLeast(0.0)
        val so2 = current.optDouble("sulphur_dioxide", 0.0).coerceAtLeast(0.0)
        val co = current.optDouble("carbon_monoxide", 0.0).coerceAtLeast(0.0)
        val dust = current.optDouble("dust", 0.0).coerceAtLeast(0.0)
        val uvIndex = current.optDouble("uv_index", 0.0).coerceAtLeast(0.0)

        val dominant = determineDominantPollutant(pm25, pm10, ozone, no2, so2, co)
        val currentIso = current.optString("time", "")
        val hourlyPoints = parseHourlyForecast(root.optJSONObject("hourly"), currentIso)
        val bestWindow = HealthGuidanceEngine.findBestOutdoorWindow(hourlyPoints)

        return AirQualitySnapshot(
            location = location,
            usAqi = usAqi,
            europeanAqi = europeanAqi,
            pm25 = pm25,
            pm10 = pm10,
            ozone = ozone,
            nitrogenDioxide = no2,
            sulphurDioxide = so2,
            carbonMonoxide = co,
            dust = dust,
            uvIndex = uvIndex,
            dominantPollutant = dominant,
            updatedEpochMs = System.currentTimeMillis(),
            hourlyForecast = hourlyPoints,
            bestOutdoorWindow = bestWindow?.first,
            bestWindowAqi = bestWindow?.second
        )
    }

    private fun parseHourlyForecast(
        hourlyObj: JSONObject?,
        currentIso: String
    ): List<HourlyForecastPoint> {
        if (hourlyObj == null) return emptyList()
        val times = hourlyObj.optJSONArray("time") ?: return emptyList()
        val aqiArr = hourlyObj.optJSONArray("us_aqi") ?: return emptyList()
        val pm25Arr = hourlyObj.optJSONArray("pm2_5")
        val ozoneArr = hourlyObj.optJSONArray("ozone")
        val uvArr = hourlyObj.optJSONArray("uv_index")

        val startPrefix = if (currentIso.length >= 13) currentIso.substring(0, 13) else ""
        var startIndex = 0
        if (startPrefix.isNotEmpty()) {
            for (i in 0 until times.length()) {
                if (times.optString(i).startsWith(startPrefix)) {
                    startIndex = i
                    break
                }
            }
        }

        val points = mutableListOf<HourlyForecastPoint>()
        val endIndex = minOf(times.length(), startIndex + 24)
        for (i in startIndex until endIndex) {
            val iso = times.optString(i)
            val aqi = aqiArr.optDouble(i, Double.NaN)
            if (aqi.isNaN()) continue
            points.add(
                HourlyForecastPoint(
                    isoTime = iso,
                    hourLabel = formatHourLabel(iso, isNow = i == startIndex),
                    usAqi = aqi.roundToInt().coerceAtLeast(0),
                    pm25 = pm25Arr?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0,
                    ozone = ozoneArr?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0,
                    uvIndex = uvArr?.optDouble(i, 0.0)?.takeIf { !it.isNaN() } ?: 0.0
                )
            )
        }
        return points
    }

    private fun formatHourLabel(iso: String, isNow: Boolean): String {
        if (isNow) return "Now"
        val hourPart = iso.substringAfter("T", "").substringBefore(":").toIntOrNull() ?: return iso
        return when {
            hourPart == 0 -> "12 AM"
            hourPart < 12 -> "$hourPart AM"
            hourPart == 12 -> "12 PM"
            else -> "${hourPart - 12} PM"
        }
    }

    private fun determineDominantPollutant(
        pm25: Double,
        pm10: Double,
        ozone: Double,
        no2: Double,
        so2: Double,
        co: Double
    ): String {
        val ratios = listOf(
            "PM2.5" to (pm25 / 15.0),
            "PM10" to (pm10 / 45.0),
            "Ozone (O₃)" to (ozone / 100.0),
            "NO₂" to (no2 / 25.0),
            "SO₂" to (so2 / 40.0),
            "CO" to (co / 4000.0)
        )
        return ratios.maxByOrNull { it.second }?.first ?: "PM2.5"
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AirPulseAndroid/1.0")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} fetching air quality data")
            }
            return response.body?.string() ?: throw IOException("Empty response body")
        }
    }

    private fun formatCoord(value: Double): String =
        String.format(Locale.US, "%.4f", value)

    private fun normalizeLon(lon: Double): Double {
        var result = lon
        while (result > 180.0) result -= 360.0
        while (result < -180.0) result += 360.0
        return result
    }

    companion object {
        fun formatUpdatedTime(epochMs: Long): String {
            val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
            return sdf.format(Date(epochMs))
        }
    }
}
