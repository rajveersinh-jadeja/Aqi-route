package com.example.domain

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AqiGoodColor
import com.example.ui.theme.AqiHazardousColor
import com.example.ui.theme.AqiModerateColor
import com.example.ui.theme.AqiSensitiveColor
import com.example.ui.theme.AqiUnhealthyColor
import com.example.ui.theme.AqiVeryUnhealthyColor

enum class AqiCategory(
    val title: String,
    val shortLabel: String,
    val rangeText: String,
    val summary: String,
    val accentColor: Color
) {
    GOOD(
        title = "Good",
        shortLabel = "Good",
        rangeText = "0–50",
        summary = "Clean, fresh air with minimal pollution risk.",
        accentColor = AqiGoodColor
    ),
    MODERATE(
        title = "Moderate",
        shortLabel = "Moderate",
        rangeText = "51–100",
        summary = "Acceptable air quality; unusually sensitive people should stay alert.",
        accentColor = AqiModerateColor
    ),
    SENSITIVE(
        title = "Unhealthy for Sensitive Groups",
        shortLabel = "Sensitive",
        rangeText = "101–150",
        summary = "Sensitive groups may experience breathing discomfort outdoors.",
        accentColor = AqiSensitiveColor
    ),
    UNHEALTHY(
        title = "Unhealthy",
        shortLabel = "Unhealthy",
        rangeText = "151–200",
        summary = "Everyone may begin to feel health effects; limit outdoor exertion.",
        accentColor = AqiUnhealthyColor
    ),
    VERY_UNHEALTHY(
        title = "Very Unhealthy",
        shortLabel = "Very Unhealthy",
        rangeText = "201–300",
        summary = "Health alert: significant respiratory risk for everyone.",
        accentColor = AqiVeryUnhealthyColor
    ),
    HAZARDOUS(
        title = "Hazardous",
        shortLabel = "Hazardous",
        rangeText = "301+",
        summary = "Emergency conditions: avoid all outdoor exposure.",
        accentColor = AqiHazardousColor
    );

    companion object {
        fun fromUsAqi(aqi: Int): AqiCategory = when {
            aqi <= 50 -> GOOD
            aqi <= 100 -> MODERATE
            aqi <= 150 -> SENSITIVE
            aqi <= 200 -> UNHEALTHY
            aqi <= 300 -> VERY_UNHEALTHY
            else -> HAZARDOUS
        }
    }
}

enum class SensitivityProfile(
    val displayName: String,
    val shortLabel: String,
    val description: String,
    val effectiveAqiBoost: Int
) {
    GENERAL(
        displayName = "General Adult",
        shortLabel = "General",
        description = "Standard EPA outdoor activity guidelines.",
        effectiveAqiBoost = 0
    ),
    ASTHMA_RESPIRATORY(
        displayName = "Asthma & Respiratory",
        shortLabel = "Asthma",
        description = "Heightened sensitivity to PM2.5, Ozone, and NO₂ triggers.",
        effectiveAqiBoost = 35
    ),
    HEART_CONDITION(
        displayName = "Heart & Vascular",
        shortLabel = "Heart",
        description = "Extra caution against fine particulates during exertion.",
        effectiveAqiBoost = 30
    ),
    CHILDREN_ELDERLY(
        displayName = "Kids & Seniors",
        shortLabel = "Kids / Seniors",
        description = "Protective limits for developing lungs and older adults.",
        effectiveAqiBoost = 25
    ),
    ATHLETE(
        displayName = "Endurance Athlete",
        shortLabel = "Athlete",
        description = "Accounts for higher minute-ventilation during intense training.",
        effectiveAqiBoost = 20
    );

    companion object {
        fun fromNameOrDefault(name: String?): SensitivityProfile =
            entries.firstOrNull { it.name == name } ?: GENERAL
    }
}

data class MonitoredLocation(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentGps: Boolean = false
) {
    val displaySubtitle: String
        get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class PollutantReading(
    val code: String,
    val name: String,
    val value: Double,
    val unit: String,
    val safeLimit: Double,
    val description: String,
    val healthImpact: String
) {
    val ratioToLimit: Float
        get() = if (safeLimit <= 0.0) 0f else (value / safeLimit).toFloat().coerceIn(0f, 2f)
}

data class HourlyForecastPoint(
    val isoTime: String,
    val hourLabel: String,
    val usAqi: Int,
    val pm25: Double,
    val ozone: Double,
    val uvIndex: Double
)

data class AirQualitySnapshot(
    val location: MonitoredLocation,
    val usAqi: Int,
    val europeanAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val nitrogenDioxide: Double,
    val sulphurDioxide: Double,
    val carbonMonoxide: Double,
    val dust: Double,
    val uvIndex: Double,
    val dominantPollutant: String,
    val updatedEpochMs: Long,
    val hourlyForecast: List<HourlyForecastPoint> = emptyList(),
    val bestOutdoorWindow: String? = null,
    val bestWindowAqi: Int? = null
) {
    val category: AqiCategory
        get() = AqiCategory.fromUsAqi(usAqi)

    val pollutants: List<PollutantReading>
        get() = listOf(
            PollutantReading(
                code = "PM2.5",
                name = "Fine Particles",
                value = pm25,
                unit = "µg/m³",
                safeLimit = 15.0,
                description = "Microscopic particles smaller than 2.5 µm from traffic, smoke, and industry.",
                healthImpact = "Can penetrate deep into lungs and enter the bloodstream, triggering asthma or cardiovascular strain."
            ),
            PollutantReading(
                code = "PM10",
                name = "Coarse Dust",
                value = pm10,
                unit = "µg/m³",
                safeLimit = 45.0,
                description = "Inhalable particles up to 10 µm including road dust, construction debris, and pollen.",
                healthImpact = "Irritates eyes, nose, and upper airways; worsens seasonal allergies and bronchitis."
            ),
            PollutantReading(
                code = "O₃",
                name = "Ground Ozone",
                value = ozone,
                unit = "µg/m³",
                safeLimit = 100.0,
                description = "Formed when sunlight reacts with vehicle exhaust and industrial emissions.",
                healthImpact = "Peaks on warm sunny afternoons; inflames airways and reduces lung capacity during exercise."
            ),
            PollutantReading(
                code = "NO₂",
                name = "Nitrogen Dioxide",
                value = nitrogenDioxide,
                unit = "µg/m³",
                safeLimit = 25.0,
                description = "Emitted mainly by vehicles, power generation, and urban congestion.",
                healthImpact = "Heightens bronchial reactivity and increases susceptibility to respiratory infections."
            ),
            PollutantReading(
                code = "SO₂",
                name = "Sulfur Dioxide",
                value = sulphurDioxide,
                unit = "µg/m³",
                safeLimit = 40.0,
                description = "Released from fossil fuel combustion, shipping, and industrial smelting.",
                healthImpact = "Can rapidly cause throat irritation and bronchoconstriction, especially for asthma."
            ),
            PollutantReading(
                code = "CO",
                name = "Carbon Monoxide",
                value = carbonMonoxide,
                unit = "µg/m³",
                safeLimit = 4000.0,
                description = "Colorless, odorless gas from incomplete combustion and dense urban traffic.",
                healthImpact = "Reduces oxygen delivery to tissues; particularly hazardous for people with heart disease."
            )
        )
}

data class MapStationPin(
    val id: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val usAqi: Int,
    val pm25: Double,
    val isCityHub: Boolean = false
) {
    val category: AqiCategory
        get() = AqiCategory.fromUsAqi(usAqi)
}

enum class ActivityVerdict(
    val label: String,
    val accentColor: Color
) {
    IDEAL("Ideal", AqiGoodColor),
    CAUTION("Caution", AqiModerateColor),
    LIMIT("Limit Time", AqiSensitiveColor),
    AVOID("Move Indoors", AqiUnhealthyColor)
}

enum class ActivityType {
    RUNNING,
    CYCLING,
    WALKING,
    OUTDOOR_SPORTS,
    KIDS_PLAY,
    VENTILATION
}

data class OutdoorActivityAdvice(
    val type: ActivityType,
    val title: String,
    val verdict: ActivityVerdict,
    val durationGuidance: String,
    val recommendation: String
)

enum class PrecautionUrgency {
    ROUTINE,
    RECOMMENDED,
    ESSENTIAL
}

data class HealthPrecaution(
    val id: String,
    val title: String,
    val detail: String,
    val tag: String,
    val urgency: PrecautionUrgency
)

data class AlertSettings(
    val alertsEnabled: Boolean = true,
    val thresholdAqi: Int = 101,
    val intervalMinutes: Int = 60,
    val sensitivityProfile: SensitivityProfile = SensitivityProfile.GENERAL
)

data class AlertEvent(
    val id: String,
    val locationName: String,
    val usAqi: Int,
    val dominantPollutant: String,
    val message: String,
    val timestampMs: Long
)

enum class TravelMode(val label: String, val osrmProfile: String) {
    WALK("Walk", "foot"),
    BIKE("Bike", "cycling"),
    DRIVE("Drive", "driving")
}

data class RoutePoint(
    val latitude: Double,
    val longitude: Double
)

data class AqiRouteOption(
    val id: String,
    val label: String,
    val travelMode: TravelMode,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val points: List<RoutePoint>,
    val averageAqi: Int,
    val peakAqi: Int,
    val adviceNote: String
) {
    val category: AqiCategory
        get() = AqiCategory.fromUsAqi(averageAqi)
}

