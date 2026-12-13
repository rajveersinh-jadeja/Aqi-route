package com.example.data

import com.example.domain.AqiRouteOption
import com.example.domain.MonitoredLocation
import com.example.domain.RoutePoint
import com.example.domain.TravelMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Real OpenStreetMap routing via OSRM paired with live Open-Meteo AQI sampling
 * along each route polyline so users can choose the cleanest-air path.
 */
class RouteApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun generateCleanAirRoutes(
        origin: MonitoredLocation,
        destination: MonitoredLocation,
        mode: TravelMode
    ): Result<List<AqiRouteOption>> = withContext(Dispatchers.IO) {
        runCatching {
            val coords = String.format(
                Locale.US,
                "%.5f,%.5f;%.5f,%.5f",
                origin.longitude,
                origin.latitude,
                destination.longitude,
                destination.latitude
            )
            val url = "https://router.project-osrm.org/route/v1/${mode.osrmProfile}/$coords"
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("overview", "full")
                .addQueryParameter("geometries", "geojson")
                .addQueryParameter("alternatives", "true")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "AirPulseAndroid/1.0 (OpenStreetMap Routing)")
                .get()
                .build()

            val body = client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Routing unavailable (HTTP ${response.code})")
                }
                response.body?.string() ?: throw IOException("Empty routing response")
            }

            val root = JSONObject(body)
            val code = root.optString("code", "")
            val routesArray = root.optJSONArray("routes")
            if (code != "Ok" || routesArray == null || routesArray.length() == 0) {
                throw IOException("No ${mode.label.lowercase()} route found between these locations.")
            }

            val parsedRoutes = mutableListOf<AqiRouteOption>()
            val count = minOf(routesArray.length(), 2)

            for (i in 0 until count) {
                val routeObj = routesArray.getJSONObject(i)
                val distance = routeObj.optDouble("distance", 0.0)
                val duration = routeObj.optDouble("duration", 0.0)
                val coordsArr = routeObj
                    .optJSONObject("geometry")
                    ?.optJSONArray("coordinates")
                    ?: continue

                val points = buildList {
                    val step = maxOf(1, coordsArr.length() / 180)
                    for (idx in 0 until coordsArr.length() step step) {
                        val pt = coordsArr.getJSONArray(idx)
                        add(RoutePoint(latitude = pt.getDouble(1), longitude = pt.getDouble(0)))
                    }
                    // Ensure final destination point is included
                    if (coordsArr.length() > 1) {
                        val last = coordsArr.getJSONArray(coordsArr.length() - 1)
                        add(RoutePoint(latitude = last.getDouble(1), longitude = last.getDouble(0)))
                    }
                }
                if (points.size < 2) continue

                val (avgAqi, peakAqi) = sampleRouteAqi(points)
                val advice = routeHealthNote(avgAqi, peakAqi, mode)

                parsedRoutes.add(
                    AqiRouteOption(
                        id = "route_${mode.name.lowercase()}_$i",
                        label = if (i == 0) "Fastest Route" else "Alternative Route",
                        travelMode = mode,
                        distanceMeters = distance,
                        durationSeconds = duration,
                        points = points,
                        averageAqi = avgAqi,
                        peakAqi = peakAqi,
                        adviceNote = advice
                    )
                )
            }

            if (parsedRoutes.isEmpty()) {
                throw IOException("Could not build route path.")
            }

            // Label cleanest route clearly when multiple options exist
            val sorted = parsedRoutes.sortedBy { it.averageAqi }
            sorted.mapIndexed { idx, option ->
                val tag = when {
                    sorted.size > 1 && idx == 0 -> "Cleanest Air"
                    idx == 0 -> "${mode.label} Route"
                    else -> "Alternate"
                }
                option.copy(label = tag)
            }
        }
    }

    private fun sampleRouteAqi(points: List<RoutePoint>): Pair<Int, Int> {
        val sampleCount = minOf(5, points.size)
        val samples = (0 until sampleCount).map { i ->
            val index = ((i.toDouble() / maxOf(1, sampleCount - 1)) * (points.lastIndex)).roundToInt()
            points[index]
        }

        return runCatching {
            val lats = samples.joinToString(",") { String.format(Locale.US, "%.4f", it.latitude) }
            val lons = samples.joinToString(",") { String.format(Locale.US, "%.4f", it.longitude) }
            val url = "https://air-quality-api.open-meteo.com/v1/air-quality".toHttpUrl().newBuilder()
                .addQueryParameter("latitude", lats)
                .addQueryParameter("longitude", lons)
                .addQueryParameter("current", "us_aqi")
                .addQueryParameter("timezone", "auto")
                .build()

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "AirPulseAndroid/1.0")
                .get()
                .build()

            val body = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("AQI sample error")
                resp.body?.string() ?: throw IOException("Empty AQI body")
            }

            val values = mutableListOf<Int>()
            if (body.trimStart().startsWith("[")) {
                val arr = JSONArray(body)
                for (i in 0 until arr.length()) {
                    val cur = arr.getJSONObject(i).optJSONObject("current")
                    val aqi = cur?.optDouble("us_aqi", Double.NaN) ?: Double.NaN
                    if (!aqi.isNaN()) values.add(aqi.roundToInt().coerceAtLeast(0))
                }
            } else {
                val cur = JSONObject(body).optJSONObject("current")
                val aqi = cur?.optDouble("us_aqi", Double.NaN) ?: Double.NaN
                if (!aqi.isNaN()) values.add(aqi.roundToInt().coerceAtLeast(0))
            }

            if (values.isEmpty()) 0 to 0
            else values.average().roundToInt() to (values.maxOrNull() ?: 0)
        }.getOrElse { 0 to 0 }
    }

    private fun routeHealthNote(avgAqi: Int, peakAqi: Int, mode: TravelMode): String {
        return when {
            peakAqi <= 50 -> "Clean air along the full ${mode.label.lowercase()} route."
            avgAqi <= 100 -> "Moderate air along route (peak $peakAqi AQI). Fine for most trips."
            avgAqi <= 150 -> "Elevated pollution along route (peak $peakAqi AQI). Sensitive groups consider a mask or shorter pace."
            else -> "High pollution along route (peak $peakAqi AQI). Wear an N95/KN95 or recirculate cabin air."
        }
    }

    companion object {
        fun formatDistance(meters: Double): String {
            return if (meters >= 1000.0) {
                String.format(Locale.US, "%.1f km", meters / 1000.0)
            } else {
                "${meters.roundToInt()} m"
            }
        }

        fun formatDuration(seconds: Double): String {
            val totalMins = (seconds / 60.0).roundToInt().coerceAtLeast(1)
            val hrs = totalMins / 60
            val mins = totalMins % 60
            return when {
                hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
                hrs > 0 -> "${hrs}h"
                else -> "$mins min"
            }
        }
    }
}
