package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Bold
import com.adamglin.phosphoricons.bold.ArrowElbowUpLeft
import com.adamglin.phosphoricons.bold.ArrowElbowUpRight
import com.adamglin.phosphoricons.bold.ArrowUp

enum class RouteTurnDirection {
    STRAIGHT,
    LEFT,
    RIGHT
}

@Composable
fun AqiRouteNavWidget(
    caption: String,
    title: String,
    distanceLabel: String,
    progress: Float,
    accentColor: Color,
    direction: RouteTurnDirection = RouteTurnDirection.STRAIGHT,
    aqiValue: Int? = null,
    modifier: Modifier = Modifier
) {
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navWidgetAccent"
    )
    val clampedProgress = progress.coerceIn(0f, 1f)
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.86f)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1F1F22),
                        Color(0xFF111113),
                        Color(0xFF0A0A0C)
                    )
                )
            )
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.04f)
                    )
                ),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedAccent.copy(alpha = 0.52f),
                        animatedAccent.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.98f),
                    radius = w * 0.85f
                ),
                size = size
            )

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedAccent.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, h * 0.56f),
                    radius = w * 0.48f
                ),
                size = size
            )

            val routePath = buildRoutePath(w, h, direction)
            val leftLanePath = buildLanePath(w, h, direction, -w * 0.17f)
            val rightLanePath = buildLanePath(w, h, direction, w * 0.17f)

            drawPath(
                path = leftLanePath,
                color = Color.White.copy(alpha = 0.14f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = rightLanePath,
                color = Color.White.copy(alpha = 0.14f),
                style = Stroke(width = 2.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            drawPath(
                path = routePath,
                color = animatedAccent.copy(alpha = 0.26f),
                style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = routePath,
                color = animatedAccent.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = routePath,
                color = animatedAccent,
                style = Stroke(width = w * 0.028f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val puckY = h * 0.58f
            val puckW = w * 0.15f
            val puckH = w * 0.16f
            val puckPath = Path().apply {
                moveTo(cx, puckY - puckH * 0.58f)
                lineTo(cx + puckW * 0.58f, puckY + puckH * 0.44f)
                lineTo(cx, puckY + puckH * 0.18f)
                lineTo(cx - puckW * 0.58f, puckY + puckH * 0.44f)
                close()
            }

            drawPath(
                path = puckPath,
                color = animatedAccent.copy(alpha = 0.45f),
                style = Stroke(width = w * 0.06f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                path = puckPath,
                color = Color.White.copy(alpha = 0.96f),
                style = Stroke(width = w * 0.026f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                path = puckPath,
                color = animatedAccent.copy(alpha = 0.85f)
            )

            val trackLeft = w * 0.085f
            val trackRight = w * 0.58f
            val trackTop = h * 0.215f
            val trackHeight = 4.dp.toPx()
            val trackWidth = (trackRight - trackLeft).coerceAtLeast(1f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.16f),
                topLeft = Offset(trackLeft, trackTop),
                size = Size(trackWidth, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            )
            if (clampedProgress > 0f) {
                drawRoundRect(
                    color = animatedAccent,
                    topLeft = Offset(trackLeft, trackTop),
                    size = Size(trackWidth * clampedProgress, trackHeight),
                    cornerRadius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = caption.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.8.sp,
                        fontSize = 10.sp
                    ),
                    color = Color.White.copy(alpha = 0.52f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = distanceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val icon = when (direction) {
                        RouteTurnDirection.STRAIGHT -> PhosphorIcons.Bold.ArrowUp
                        RouteTurnDirection.LEFT -> PhosphorIcons.Bold.ArrowElbowUpLeft
                        RouteTurnDirection.RIGHT -> PhosphorIcons.Bold.ArrowElbowUpRight
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = direction.name,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (aqiValue != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.42f))
                            .border(0.5.dp, animatedAccent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AQI",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = aqiValue.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = animatedAccent
                        )
                    }
                }
            }
        }
    }
}

private fun buildRoutePath(w: Float, h: Float, direction: RouteTurnDirection): Path {
    val cx = w * 0.5f
    return Path().apply {
        when (direction) {
            RouteTurnDirection.STRAIGHT -> {
                moveTo(cx, h * 0.98f)
                lineTo(cx, h * 0.28f)
            }
            RouteTurnDirection.LEFT -> {
                moveTo(cx, h * 0.98f)
                lineTo(cx, h * 0.62f)
                quadraticTo(cx, h * 0.48f, cx - w * 0.14f, h * 0.40f)
                lineTo(-w * 0.02f, h * 0.28f)
            }
            RouteTurnDirection.RIGHT -> {
                moveTo(cx, h * 0.98f)
                lineTo(cx, h * 0.62f)
                quadraticTo(cx, h * 0.48f, cx + w * 0.14f, h * 0.40f)
                lineTo(w * 1.02f, h * 0.28f)
            }
        }
    }
}

private fun buildLanePath(w: Float, h: Float, direction: RouteTurnDirection, xOffset: Float): Path {
    val x = w * 0.5f + xOffset
    return Path().apply {
        when (direction) {
            RouteTurnDirection.STRAIGHT -> {
                moveTo(x, h * 0.98f)
                lineTo(x, h * 0.28f)
            }
            RouteTurnDirection.LEFT -> {
                moveTo(x, h * 0.98f)
                lineTo(x, h * 0.62f)
                quadraticTo(x, h * 0.48f, x - w * 0.14f, h * 0.40f)
                lineTo(x - w * 0.52f, h * 0.22f)
            }
            RouteTurnDirection.RIGHT -> {
                moveTo(x, h * 0.98f)
                lineTo(x, h * 0.62f)
                quadraticTo(x, h * 0.48f, x + w * 0.14f, h * 0.40f)
                lineTo(x + w * 0.52f, h * 0.22f)
            }
        }
    }
}
