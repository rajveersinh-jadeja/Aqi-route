package com.example.domain

import kotlin.math.roundToInt

/**
 * Deterministic EPA / WHO pollutant-aware guidance engine that calculates tailored
 * outdoor activity recommendations, health precautions, and the optimal outdoor time window.
 */
object HealthGuidanceEngine {

    fun quickVerdictSummary(snapshot: AirQualitySnapshot, profile: SensitivityProfile): String {
        val effective = effectiveAqi(snapshot, profile)
        return when {
            effective <= 50 -> "Ideal conditions for outdoor workouts and open windows."
            effective <= 95 -> "Generally safe outdoors; pace prolonged intense cardio."
            effective <= 140 -> "Reduce vigorous outdoor duration; take frequent breaks."
            effective <= 190 -> "Move high-intensity workouts indoors and close windows."
            else -> "Avoid outdoor exposure; use HEPA filtration and N95 if going out."
        }
    }

    fun buildActivityRecommendations(
        snapshot: AirQualitySnapshot,
        profile: SensitivityProfile
    ): List<OutdoorActivityAdvice> {
        val effective = effectiveAqi(snapshot, profile)
        val highOzone = snapshot.ozone >= 115.0
        val highPm25 = snapshot.pm25 >= 35.5
        val highUv = snapshot.uvIndex >= 7.0

        val runningVerdict = verdictFor(effective, idealMax = 55, cautionMax = 100, limitMax = 140)
        val cyclingVerdict = verdictFor(effective + 5, idealMax = 55, cautionMax = 100, limitMax = 135)
        val walkingVerdict = verdictFor(effective - 20, idealMax = 75, cautionMax = 125, limitMax = 175)
        val sportsVerdict = verdictFor(effective + 10, idealMax = 50, cautionMax = 95, limitMax = 135)
        val kidsVerdict = verdictFor(effective + 15, idealMax = 55, cautionMax = 100, limitMax = 140)
        val ventilationVerdict = verdictFor(snapshot.usAqi, idealMax = 55, cautionMax = 100, limitMax = 145)

        val uvSuffix = if (highUv) " Apply SPF 30+ sun protection (UV ${snapshot.uvIndex.roundToInt()})." else ""
        val ozoneHint = if (highOzone) " Elevated ozone peaks in mid-afternoon—prefer early morning." else ""
        val pmHint = if (highPm25) " High PM2.5 (${snapshot.pm25.roundToInt()} µg/m³): stay away from busy roadways." else ""

        return listOf(
            OutdoorActivityAdvice(
                type = ActivityType.RUNNING,
                title = "Running & Jogging",
                verdict = runningVerdict,
                durationGuidance = when (runningVerdict) {
                    ActivityVerdict.IDEAL -> "Unlimited duration"
                    ActivityVerdict.CAUTION -> "30–45 min moderate pace"
                    ActivityVerdict.LIMIT -> "Under 20 min light jog"
                    ActivityVerdict.AVOID -> "Switch to indoor treadmill"
                },
                recommendation = when (runningVerdict) {
                    ActivityVerdict.IDEAL -> "Crisp breathing conditions for tempo runs or intervals.$uvSuffix"
                    ActivityVerdict.CAUTION -> "Choose park trails over main roads and keep heart rate steady.$ozoneHint$pmHint"
                    ActivityVerdict.LIMIT -> "Deep breathing draws pollutants deeper into lungs. Shorten route or drop pace.$pmHint"
                    ActivityVerdict.AVOID -> "High particulate or gas load makes running unsafe. Train indoors today."
                }
            ),
            OutdoorActivityAdvice(
                type = ActivityType.CYCLING,
                title = "Cycling & Commuting",
                verdict = cyclingVerdict,
                durationGuidance = when (cyclingVerdict) {
                    ActivityVerdict.IDEAL -> "Great for long rides"
                    ActivityVerdict.CAUTION -> "Up to 45 min off-arterial"
                    ActivityVerdict.LIMIT -> "Essential short trips only"
                    ActivityVerdict.AVOID -> "Avoid road cycling"
                },
                recommendation = when (cyclingVerdict) {
                    ActivityVerdict.IDEAL -> "Low traffic exhaust accumulation along bike corridors.$uvSuffix"
                    ActivityVerdict.CAUTION -> "Stick to greenways or waterfront paths to avoid tailpipe NO₂ spikes.$ozoneHint"
                    ActivityVerdict.LIMIT -> "Wear a breathable N95/FFP2 respirator if bike commuting is unavoidable.$pmHint"
                    ActivityVerdict.AVOID -> "Heavy pollution exposure along roads; opt for indoor cycling or transit."
                }
            ),
            OutdoorActivityAdvice(
                type = ActivityType.WALKING,
                title = "Walking & Strolling",
                verdict = walkingVerdict,
                durationGuidance = when (walkingVerdict) {
                    ActivityVerdict.IDEAL -> "All day friendly"
                    ActivityVerdict.CAUTION -> "30–60 min relaxed walk"
                    ActivityVerdict.LIMIT -> "15–20 min brief errands"
                    ActivityVerdict.AVOID -> "Minimize outdoor time"
                },
                recommendation = when (walkingVerdict) {
                    ActivityVerdict.IDEAL -> "Perfect air for neighborhood walks, dog walks, or lunch outside.$uvSuffix"
                    ActivityVerdict.CAUTION -> "Comfortable for relaxed pacing; rest if you notice throat dryness.$ozoneHint"
                    ActivityVerdict.LIMIT -> "Keep walks brief and consider a well-fitted mask if sensitive.$pmHint"
                    ActivityVerdict.AVOID -> "Remain indoors unless necessary and wear a certified N95/KN95 mask."
                }
            ),
            OutdoorActivityAdvice(
                type = ActivityType.OUTDOOR_SPORTS,
                title = "Outdoor Sports & HIIT",
                verdict = sportsVerdict,
                durationGuidance = when (sportsVerdict) {
                    ActivityVerdict.IDEAL -> "Full practice & matches"
                    ActivityVerdict.CAUTION -> "Add extra hydration breaks"
                    ActivityVerdict.LIMIT -> "Low-intensity drills only"
                    ActivityVerdict.AVOID -> "Reschedule or move inside"
                },
                recommendation = when (sportsVerdict) {
                    ActivityVerdict.IDEAL -> "Great visibility and clean air for soccer, tennis, or bootcamps.$uvSuffix"
                    ActivityVerdict.CAUTION -> "Rotate players frequently and watch for coughing or chest tightness.$ozoneHint"
                    ActivityVerdict.LIMIT -> "Avoid sustained sprinting; shift conditioning to a filtered gym.$pmHint"
                    ActivityVerdict.AVOID -> "Cancel strenuous outdoor practices to protect respiratory health."
                }
            ),
            OutdoorActivityAdvice(
                type = ActivityType.KIDS_PLAY,
                title = "Kids & Park Play",
                verdict = kidsVerdict,
                durationGuidance = when (kidsVerdict) {
                    ActivityVerdict.IDEAL -> "Open playground time"
                    ActivityVerdict.CAUTION -> "30–45 min supervised"
                    ActivityVerdict.LIMIT -> "15 min calm play"
                    ActivityVerdict.AVOID -> "Indoor play recommended"
                },
                recommendation = when (kidsVerdict) {
                    ActivityVerdict.IDEAL -> "Safe air for active outdoor play, swings, and picnics.$uvSuffix"
                    ActivityVerdict.CAUTION -> "Encourage shade breaks and water; monitor children with asthma.$ozoneHint"
                    ActivityVerdict.LIMIT -> "Children breathe faster per body weight—shift active play indoors.$pmHint"
                    ActivityVerdict.AVOID -> "Keep kids inside with windows shut and air recirculation running."
                }
            ),
            OutdoorActivityAdvice(
                type = ActivityType.VENTILATION,
                title = "Open Windows & Home Air",
                verdict = ventilationVerdict,
                durationGuidance = when (ventilationVerdict) {
                    ActivityVerdict.IDEAL -> "Air out home freely"
                    ActivityVerdict.CAUTION -> "Ventilate in early morning"
                    ActivityVerdict.LIMIT -> "Keep windows closed"
                    ActivityVerdict.AVOID -> "Seal windows + run HEPA"
                },
                recommendation = when (ventilationVerdict) {
                    ActivityVerdict.IDEAL -> "Cross-ventilate rooms to flush indoor CO₂ and stale air."
                    ActivityVerdict.CAUTION -> "Open windows briefly during the cleanest forecast window only."
                    ActivityVerdict.LIMIT -> "Keep windows and doors closed; run HVAC on recirculate mode."
                    ActivityVerdict.AVOID -> "Seal drafts, run a True HEPA air purifier on medium-high, and avoid burning candles or frying."
                }
            )
        )
    }

    fun buildHealthPrecautions(
        snapshot: AirQualitySnapshot,
        profile: SensitivityProfile
    ): List<HealthPrecaution> {
        val effective = effectiveAqi(snapshot, profile)
        val precautions = mutableListOf<HealthPrecaution>()

        // 1. Respirator / Mask Guidance
        when {
            effective >= 151 || snapshot.pm25 >= 55.0 -> precautions.add(
                HealthPrecaution(
                    id = "mask_n95",
                    title = "Wear a Certified N95 / KN95 Respirator",
                    detail = "Cloth and surgical masks do not filter fine PM2.5 particles (${snapshot.pm25.roundToInt()} µg/m³). Use a snug-fitting N95/KN95 outdoors.",
                    tag = "Respiratory Shield",
                    urgency = PrecautionUrgency.ESSENTIAL
                )
            )
            effective >= 101 || snapshot.pm25 >= 35.0 -> precautions.add(
                HealthPrecaution(
                    id = "mask_sensitive",
                    title = "Carry a Well-Fitted Mask Outdoors",
                    detail = "For ${profile.displayName.lowercase()} profiles, wearing a KN95 during commutes or longer outdoor stays reduces inhaled particulates by over 90%.",
                    tag = "Mask Advice",
                    urgency = PrecautionUrgency.RECOMMENDED
                )
            )
            else -> precautions.add(
                HealthPrecaution(
                    id = "mask_none",
                    title = "No Air Mask Required Today",
                    detail = "Current ambient levels (${snapshot.usAqi} US AQI) are safe for normal breathing without filtration.",
                    tag = "Clear Air",
                    urgency = PrecautionUrgency.ROUTINE
                )
            )
        }

        // 2. Indoor Air Filtration
        if (snapshot.usAqi >= 101) {
            precautions.add(
                HealthPrecaution(
                    id = "indoor_hepa",
                    title = "Run HEPA Purifier & Recirculate Car Air",
                    detail = "Keep home windows latched, use MERV-13/HEPA filtration, and switch vehicle climate control to Recirculate to block outside haze.",
                    tag = "Indoor Air",
                    urgency = if (snapshot.usAqi >= 151) PrecautionUrgency.ESSENTIAL else PrecautionUrgency.RECOMMENDED
                )
            )
        }

        // 3. Profile-Specific Clinical Precaution
        when (profile) {
            SensitivityProfile.ASTHMA_RESPIRATORY -> precautions.add(
                HealthPrecaution(
                    id = "asthma_plan",
                    title = "Keep Quick-Relief Inhaler Accessible",
                    detail = "Follow your asthma action plan closely. Watch for early signs like subtle wheezing, coughing, or chest tightness.",
                    tag = "Asthma Care",
                    urgency = if (effective >= 100) PrecautionUrgency.ESSENTIAL else PrecautionUrgency.RECOMMENDED
                )
            )
            SensitivityProfile.HEART_CONDITION -> precautions.add(
                HealthPrecaution(
                    id = "heart_guard",
                    title = "Monitor Cardiovascular Symptoms",
                    detail = "Fine particles can elevate blood pressure and heart strain. Pause activity immediately if you feel palpitations, dizziness, or unusual fatigue.",
                    tag = "Heart Safety",
                    urgency = if (effective >= 100) PrecautionUrgency.ESSENTIAL else PrecautionUrgency.RECOMMENDED
                )
            )
            SensitivityProfile.CHILDREN_ELDERLY -> precautions.add(
                HealthPrecaution(
                    id = "kids_seniors",
                    title = "Prioritize Morning & Shaded Breaks",
                    detail = "Young lungs and older adults absorb higher doses of pollution. Schedule outdoor errands during the cleanest forecast window.",
                    tag = "Family Care",
                    urgency = if (effective >= 100) PrecautionUrgency.RECOMMENDED else PrecautionUrgency.ROUTINE
                )
            )
            SensitivityProfile.ATHLETE -> precautions.add(
                HealthPrecaution(
                    id = "athlete_ventilation",
                    title = "Adjust Training Intensity & Route",
                    detail = "High-output training increases airflow up to 10x. Shift intervals indoors when AQI rises above 100 and avoid rush-hour corridors.",
                    tag = "Performance",
                    urgency = if (effective >= 100) PrecautionUrgency.RECOMMENDED else PrecautionUrgency.ROUTINE
                )
            )
            SensitivityProfile.GENERAL -> {
                if (snapshot.bestOutdoorWindow != null && snapshot.usAqi > 50) {
                    precautions.add(
                        HealthPrecaution(
                            id = "best_window",
                            title = "Target the Cleanest Window (${snapshot.bestOutdoorWindow})",
                            detail = "Forecast air quality dips to ~${snapshot.bestWindowAqi ?: snapshot.usAqi} US AQI during this window—ideal for outdoor errands.",
                            tag = "Smart Timing",
                            urgency = PrecautionUrgency.RECOMMENDED
                        )
                    )
                }
            }
        }

        // 4. Pollutant-specific targeted precautions
        if (snapshot.ozone >= 105.0) {
            precautions.add(
                HealthPrecaution(
                    id = "ozone_peak",
                    title = "Avoid Mid-Afternoon Ground Ozone",
                    detail = "Ozone is elevated (${snapshot.ozone.roundToInt()} µg/m³). Because sunlight drives ozone formation, air is noticeably cleaner before 10 AM and after sunset.",
                    tag = "Ozone Alert",
                    urgency = PrecautionUrgency.RECOMMENDED
                )
            )
        }

        if (snapshot.dust >= 80.0 || snapshot.pm10 >= 60.0) {
            precautions.add(
                HealthPrecaution(
                    id = "dust_care",
                    title = "Rinse Eyes & Nasal Passages After Going Out",
                    detail = "Elevated coarse dust (PM10 ${snapshot.pm10.roundToInt()} µg/m³). Wraparound sunglasses and saline nasal spray help prevent irritation.",
                    tag = "Dust Relief",
                    urgency = PrecautionUrgency.RECOMMENDED
                )
            )
        }

        if (snapshot.uvIndex >= 6.0) {
            precautions.add(
                HealthPrecaution(
                    id = "uv_shield",
                    title = "High UV Index (${String.format("%.1f", snapshot.uvIndex)})",
                    detail = "Pair clean-air outings with broad-spectrum SPF 30+, sunglasses, and light breathable layers between 11 AM and 4 PM.",
                    tag = "UV Protection",
                    urgency = PrecautionUrgency.RECOMMENDED
                )
            )
        }

        // 5. Always include hydration & post-exposure habit when AQI > 75
        if (snapshot.usAqi >= 75) {
            precautions.add(
                HealthPrecaution(
                    id = "hydrate_wash",
                    title = "Stay Hydrated & Wash Face After Exposure",
                    detail = "Drinking water keeps respiratory mucosa moist to trap particulates; showering after smoky or hazy commutes removes settled dust.",
                    tag = "Daily Habit",
                    urgency = PrecautionUrgency.ROUTINE
                )
            )
        }

        return precautions
    }

    fun findBestOutdoorWindow(hourly: List<HourlyForecastPoint>): Pair<String, Int>? {
        if (hourly.size < 2) return null
        val slice = hourly.take(18)
        var bestIdx = 0
        var bestAvg = Double.MAX_VALUE
        for (i in 0 until slice.size - 1) {
            val avg = (slice[i].usAqi + slice[i + 1].usAqi) / 2.0
            if (avg < bestAvg) {
                bestAvg = avg
                bestIdx = i
            }
        }
        val start = slice[bestIdx].hourLabel
        val end = slice[bestIdx + 1].hourLabel
        return "$start – $end" to bestAvg.roundToInt()
    }

    private fun effectiveAqi(snapshot: AirQualitySnapshot, profile: SensitivityProfile): Int {
        val ozonePenalty = if (snapshot.ozone >= 130.0) 15 else 0
        val no2Penalty = if (snapshot.nitrogenDioxide >= 60.0) 10 else 0
        val scaledBoost = if (snapshot.usAqi <= 30) {
            (profile.effectiveAqiBoost * 0.35).roundToInt()
        } else {
            profile.effectiveAqiBoost
        }
        return (snapshot.usAqi + scaledBoost + ozonePenalty + no2Penalty).coerceAtLeast(0)
    }

    private fun verdictFor(
        score: Int,
        idealMax: Int,
        cautionMax: Int,
        limitMax: Int
    ): ActivityVerdict = when {
        score <= idealMax -> ActivityVerdict.IDEAL
        score <= cautionMax -> ActivityVerdict.CAUTION
        score <= limitMax -> ActivityVerdict.LIMIT
        else -> ActivityVerdict.AVOID
    }
}
