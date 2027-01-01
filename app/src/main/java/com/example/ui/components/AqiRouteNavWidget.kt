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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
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
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .aspectRatio(0.84f)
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
                    center = Offset(cx, h * 0.62f),
                    radius = w * 0.45f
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
                style = Stroke(width = w * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = routePath,
                color = animatedAccent.copy(alpha = 0.55f),
                style = Stroke(width = w * 0.056f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = routePath,
                color = animatedAccent,
                style = Stroke(width = w * 0.026f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val puckY = h * 0.64f
            val puckW = w * 0.14f
            val puckH = w * 0.15f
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
                style = Stroke(width = w * 0.058f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                path = puckPath,
                color = Color.White.copy(alpha = 0.96f),
                style = Stroke(width = w * 0.024f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(
                path = puckPath,
                color = animatedAccent.copy(alpha = 0.85f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = caption.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontSize = 9.sp,
                        lineHeight = 11.sp
                    ),
                    color = Color.White.copy(alpha = 0.55f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        lineHeight = 17.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        if (clampedProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(clampedProgress)
                                    .clip(CircleShape)
                                    .background(animatedAccent)
                            )
                        }
                    }
                    Text(
                        text = distanceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = Color.White.copy(alpha = 0.82f),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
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
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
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
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (aqiValue != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.48f))
                            .border(0.5.dp, animatedAccent.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "AQI",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = Color.White.copy(alpha = 0.68f),
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = aqiValue.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = animatedAccent,
                            maxLines = 1,
                            softWrap = false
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
                lineTo(cx, h * 0.38f)
            }
            RouteTurnDirection.LEFT -> {
                moveTo(cx, h * 0.98f)
                lineTo(cx, h * 0.68f)
                quadraticTo(cx, h * 0.56f, cx - w * 0.14f, h * 0.48f)
                lineTo(-w * 0.02f, h * 0.38f)
            }
            RouteTurnDirection.RIGHT -> {
                moveTo(cx, h * 0.98f)
                lineTo(cx, h * 0.68f)
                quadraticTo(cx, h * 0.56f, cx + w * 0.14f, h * 0.48f)
                lineTo(w * 1.02f, h * 0.38f)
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
                lineTo(x, h * 0.38f)
            }
            RouteTurnDirection.LEFT -> {
                moveTo(x, h * 0.98f)
                lineTo(x, h * 0.68f)
                quadraticTo(x, h * 0.56f, x - w * 0.14f, h * 0.48f)
                lineTo(x - w * 0.52f, h * 0.32f)
            }
            RouteTurnDirection.RIGHT -> {
                moveTo(x, h * 0.98f)
                lineTo(x, h * 0.68f)
                quadraticTo(x, h * 0.56f, x + w * 0.14f, h * 0.48f)
                lineTo(x + w * 0.52f, h * 0.32f)
            }
        }
    }
}
