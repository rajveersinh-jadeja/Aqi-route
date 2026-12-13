package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.ActivityType
import com.example.domain.ActivityVerdict
import com.example.domain.AirQualitySnapshot
import com.example.domain.AqiCategory
import com.example.domain.HealthGuidanceEngine
import com.example.domain.HourlyForecastPoint
import com.example.domain.MonitoredLocation
import com.example.domain.SensitivityProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AirPulse", appName)
    }

    @Test
    fun `aqi category maps EPA tiers accurately`() {
        assertEquals(AqiCategory.GOOD, AqiCategory.fromUsAqi(32))
        assertEquals(AqiCategory.MODERATE, AqiCategory.fromUsAqi(78))
        assertEquals(AqiCategory.SENSITIVE, AqiCategory.fromUsAqi(125))
        assertEquals(AqiCategory.UNHEALTHY, AqiCategory.fromUsAqi(175))
        assertEquals(AqiCategory.VERY_UNHEALTHY, AqiCategory.fromUsAqi(240))
        assertEquals(AqiCategory.HAZARDOUS, AqiCategory.fromUsAqi(325))
    }

    @Test
    fun `guidance engine recommends indoor shift and N95 during severe PM25`() {
        val snapshot = AirQualitySnapshot(
            location = MonitoredLocation("test", "Test City", "", "", 28.6, 77.2),
            usAqi = 178,
            europeanAqi = 95,
            pm25 = 98.0,
            pm10 = 140.0,
            ozone = 62.0,
            nitrogenDioxide = 45.0,
            sulphurDioxide = 18.0,
            carbonMonoxide = 900.0,
            dust = 110.0,
            uvIndex = 5.0,
            dominantPollutant = "PM2.5",
            updatedEpochMs = 0L
        )

        val advice = HealthGuidanceEngine.buildActivityRecommendations(
            snapshot,
            SensitivityProfile.ASTHMA_RESPIRATORY
        )
        val running = advice.first { it.type == ActivityType.RUNNING }
        assertEquals(ActivityVerdict.AVOID, running.verdict)

        val precautions = HealthGuidanceEngine.buildHealthPrecautions(
            snapshot,
            SensitivityProfile.ASTHMA_RESPIRATORY
        )
        assertTrue(precautions.any { it.id == "mask_n95" })
        assertTrue(precautions.any { it.id == "asthma_plan" })
    }

    @Test
    fun `best outdoor window picks cleanest consecutive hours`() {
        val forecast = listOf(
            HourlyForecastPoint("2026-12-13T10:00", "Now", 92, 31.0, 70.0, 4.0),
            HourlyForecastPoint("2026-12-13T11:00", "11 AM", 85, 28.0, 80.0, 5.0),
            HourlyForecastPoint("2026-12-13T12:00", "12 PM", 42, 11.0, 50.0, 6.0),
            HourlyForecastPoint("2026-12-13T13:00", "1 PM", 38, 10.0, 48.0, 6.0),
            HourlyForecastPoint("2026-12-13T14:00", "2 PM", 110, 38.0, 120.0, 5.0)
        )
        val window = HealthGuidanceEngine.findBestOutdoorWindow(forecast)
        assertEquals("12 PM – 1 PM", window?.first)
        assertEquals(40, window?.second)
    }
}
