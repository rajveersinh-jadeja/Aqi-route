package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.AqiCategory
import com.example.domain.HourlyForecastPoint
import com.example.domain.PollutantReading
import com.example.ui.theme.AqiGoodColor
import com.example.ui.theme.AqiHazardousColor
import com.example.ui.theme.AqiModerateColor
import com.example.ui.theme.AqiSensitiveColor
import com.example.ui.theme.AqiUnhealthyColor
import com.example.ui.theme.AqiVeryUnhealthyColor
import java.util.Locale

@Composable
fun AqiStatusPill(
    category: AqiCategory,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(category.accentColor.copy(alpha = 0.12f))
            .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = if (compact) 4.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(category.accentColor)
        )
        Text(
            text = if (compact) category.shortLabel else category.title,
            style = MaterialTheme.typography.labelLarge,
            color = category.accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun AqiArcGauge(
    usAqi: Int,
    category: AqiCategory,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 176.dp
) {
    val targetFraction = (usAqi.coerceIn(0, 350) / 350f).coerceIn(0.05f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "aqi_arc_progress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(gaugeSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(gaugeSize)) {
            val strokePx = 13.dp.toPx()
            val inset = strokePx / 2f + 4.dp.toPx()
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Clean neutral light track
            drawArc(
                color = trackColor,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Crisp solid category arc (no neon glow)
            drawArc(
                color = category.accentColor,
                startAngle = 150f,
                sweepAngle = 240f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "US AQI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = usAqi.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            AqiStatusPill(category = category, compact = true)
        }
    }
}

@Composable
fun AqiSpectrumLegendBar(modifier: Modifier = Modifier) {
    val stops = listOf(
        "0" to AqiGoodColor,
        "51" to AqiModerateColor,
        "101" to AqiSensitiveColor,
        "151" to AqiUnhealthyColor,
        "201" to AqiVeryUnhealthyColor,
        "301+" to AqiHazardousColor
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(50)),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            stops.forEach { (_, color) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .background(color)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            stops.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PollutantMetricCard(
    reading: PollutantReading,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = when {
        reading.ratioToLimit <= 0.7f -> AqiGoodColor
        reading.ratioToLimit <= 1.0f -> AqiModerateColor
        reading.ratioToLimit <= 1.45f -> AqiSensitiveColor
        else -> AqiUnhealthyColor
    }
    val fillFraction = (reading.ratioToLimit / 1.6f).coerceIn(0.06f, 1f)

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("pollutant_card_${reading.code.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                    shape = MaterialTheme.shapes.medium
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reading.code,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Inspect ${reading.name}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (reading.value >= 100.0) {
                        String.format(Locale.US, "%.0f", reading.value)
                    } else {
                        String.format(Locale.US, "%.1f", reading.value)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = reading.unit,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            Text(
                text = reading.name,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fillFraction)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
fun HourlyForecastChart(
    points: List<HourlyForecastPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIndex by remember(points) { mutableIntStateOf(0) }
    val safeIndex = selectedIndex.coerceIn(0, points.lastIndex)
    val selected = points[safeIndex]
    val selectedCategory = AqiCategory.fromUsAqi(selected.usAqi)
    val maxAqi = (points.maxOfOrNull { it.usAqi } ?: 100).coerceAtLeast(80)
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val selectedDotColor = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = selected.hourLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "PM2.5 ${String.format(Locale.US, "%.1f", selected.pm25)} µg/m³ • O₃ ${String.format(Locale.US, "%.0f", selected.ozone)} µg/m³",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "AQI ${selected.usAqi}",
                    style = MaterialTheme.typography.titleMedium,
                    color = selectedCategory.accentColor
                )
                AqiStatusPill(category = selectedCategory, compact = true)
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((offset.x / size.width) * points.size)
                                .toInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
                }
        ) {
            val count = points.size
            val gap = 4.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val topPad = 14.dp.toPx()
            val bottomPad = 4.dp.toPx()
            val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)

            listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
                val y = topPad + usableHeight * fraction
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            points.forEachIndexed { index, pt ->
                val ratio = (pt.usAqi.toFloat() / maxAqi.toFloat()).coerceIn(0.08f, 1f)
                val barHeight = usableHeight * ratio
                val left = index * (barWidth + gap)
                val top = topPad + (usableHeight - barHeight)
                val barColor = AqiCategory.fromUsAqi(pt.usAqi).accentColor
                val isSelected = index == safeIndex

                drawRoundRect(
                    color = if (isSelected) barColor else barColor.copy(alpha = 0.45f),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )

                if (isSelected) {
                    drawCircle(
                        color = selectedDotColor,
                        radius = 3.dp.toPx(),
                        center = Offset(left + barWidth / 2f, (top - 7.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val labelIndices = listOf(0, points.size / 3, (points.size * 2) / 3, points.lastIndex).distinct()
            labelIndices.forEach { idx ->
                Text(
                    text = points[idx].hourLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
