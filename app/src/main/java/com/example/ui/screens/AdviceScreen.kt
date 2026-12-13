package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.ActivityType
import com.example.domain.AqiCategory
import com.example.domain.HealthPrecaution
import com.example.domain.OutdoorActivityAdvice
import com.example.domain.PrecautionUrgency
import com.example.domain.SensitivityProfile
import com.example.ui.AirPulseUiState
import com.example.ui.components.AqiStatusPill
import com.example.ui.components.HourlyForecastChart
import com.example.ui.theme.AqiGoodColor
import com.example.ui.theme.AqiModerateColor
import com.example.ui.theme.AqiUnhealthyColor
import java.util.Locale

@Composable
fun AdviceScreen(
    state: AirPulseUiState,
    onSelectProfile: (SensitivityProfile) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snapshot = state.activeSnapshot
    val category = snapshot?.category ?: AqiCategory.GOOD
    val selectedProfile = state.alertSettings.sensitivityProfile

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Concise Live Air Quality Summary Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.activeLocation.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (snapshot != null) {
                                    Text(
                                        text = "PM2.5 ${String.format(Locale.US, "%.1f", snapshot.pm25)} • PM10 ${String.format(Locale.US, "%.0f", snapshot.pm10)} • O₃ ${String.format(Locale.US, "%.0f", snapshot.ozone)} µg/m³",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (snapshot != null) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${snapshot.usAqi}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = category.accentColor
                                        )
                                        AqiStatusPill(category = category, compact = true)
                                    }
                                }
                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("advice_refresh_button")
                                ) {
                                    if (state.isLoadingActive) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Refresh air quality",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = state.quickVerdict,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (snapshot?.bestOutdoorWindow != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AqiGoodColor.copy(alpha = 0.10f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = AqiGoodColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Best outdoor window: ${snapshot.bestOutdoorWindow} (~${snapshot.bestWindowAqi} AQI)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AqiGoodColor
                                )
                            }
                        }

                        if (snapshot != null && snapshot.hourlyForecast.isNotEmpty()) {
                            HourlyForecastChart(points = snapshot.hourlyForecast)
                        }
                    }
                }
            }

            // Clean Sensitivity Profile Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SensitivityProfile.entries) { profile ->
                        val isSelected = profile == selectedProfile
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    0.75.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectProfile(profile) }
                                .testTag("profile_chip_${profile.name.lowercase()}")
                        ) {
                            Text(
                                text = profile.shortLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Outdoor Activities
            item {
                Text(
                    text = "Outdoor Activities",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(state.activityAdvice, key = { it.type.name }) { advice ->
                OutdoorActivityCard(advice = advice)
            }

            // Health Precautions
            item {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Health Precautions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(state.healthPrecautions, key = { it.id }) { precaution ->
                HealthPrecautionCard(precaution = precaution)
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}

@Composable
private fun OutdoorActivityCard(advice: OutdoorActivityAdvice) {
    val icon: ImageVector = when (advice.type) {
        ActivityType.RUNNING -> Icons.AutoMirrored.Filled.DirectionsRun
        ActivityType.CYCLING -> Icons.AutoMirrored.Filled.DirectionsBike
        ActivityType.WALKING -> Icons.AutoMirrored.Filled.DirectionsWalk
        ActivityType.OUTDOOR_SPORTS -> Icons.Default.SportsSoccer
        ActivityType.KIDS_PLAY -> Icons.Default.ChildFriendly
        ActivityType.VENTILATION -> Icons.Default.Home
    }
    val verdictColor = advice.verdict.accentColor

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("activity_card_${advice.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(verdictColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = advice.title,
                    tint = verdictColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = advice.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = verdictColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = advice.verdict.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = verdictColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "${advice.durationGuidance} • ${advice.recommendation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun HealthPrecautionCard(precaution: HealthPrecaution) {
    val urgencyColor = when (precaution.urgency) {
        PrecautionUrgency.ESSENTIAL -> AqiUnhealthyColor
        PrecautionUrgency.RECOMMENDED -> AqiModerateColor
        PrecautionUrgency.ROUTINE -> AqiGoodColor
    }
    val urgencyIcon = when (precaution.urgency) {
        PrecautionUrgency.ESSENTIAL -> Icons.Default.Warning
        PrecautionUrgency.RECOMMENDED -> Icons.Default.Shield
        PrecautionUrgency.ROUTINE -> Icons.Default.CheckCircle
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.White,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large)
            .testTag("precaution_card_${precaution.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = urgencyIcon,
                contentDescription = precaution.tag,
                tint = urgencyColor,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = precaution.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = precaution.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
