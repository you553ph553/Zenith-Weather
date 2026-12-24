package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.IconSunCore
import com.example.ui.theme.IconSunGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SunCycleCard(
    sunriseIso: String,
    sunsetIso: String,
    currentTimeIso: String,
    isDay: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val sunriseTime = formatIsoTime(sunriseIso)
    val sunsetTime = formatIsoTime(sunsetIso)
    val progressTarget = computeDayProgress(sunriseIso, sunsetIso, currentTimeIso)
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "sun_progress"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.WbTwilight,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.sun_cycle_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = stringResource(
                            if (isDay) R.string.day_night_day else R.string.day_night_night
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val trackColor = Color.White.copy(alpha = 0.26f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
            ) {
                val horizonY = size.height * 0.80f
                val startX = size.width * 0.08f
                val endX = size.width * 0.92f
                val arcWidth = endX - startX
                val centerX = (startX + endX) / 2f
                val arcHeight = size.height * 0.66f

                drawLine(
                    color = trackColor,
                    start = Offset(0f, horizonY),
                    end = Offset(size.width, horizonY),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )

                val fullPath = Path().apply {
                    val steps = 48
                    for (i in 0..steps) {
                        val t = i / steps.toFloat()
                        val angle = PI * (1.0 - t)
                        val x = centerX + (arcWidth / 2f) * cos(angle).toFloat()
                        val y = horizonY - arcHeight * sin(angle).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                }
                drawPath(
                    path = fullPath,
                    color = trackColor,
                    style = Stroke(
                        width = 3.5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 9f), 0f)
                    )
                )

                if (progress > 0f) {
                    val clamped = progress.coerceIn(0f, 1f)
                    val elapsedPath = Path().apply {
                        val steps = 40
                        val maxStep = (steps * clamped).toInt().coerceAtLeast(1)
                        for (i in 0..maxStep) {
                            val t = (i / steps.toFloat()).coerceAtMost(clamped)
                            val angle = PI * (1.0 - t)
                            val x = centerX + (arcWidth / 2f) * cos(angle).toFloat()
                            val y = horizonY - arcHeight * sin(angle).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = elapsedPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(IconSunCore, IconSunGlow, accentColor)
                        ),
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )

                    val sunAngle = PI * (1.0 - clamped)
                    val markerX = centerX + (arcWidth / 2f) * cos(sunAngle).toFloat()
                    val markerY = horizonY - arcHeight * sin(sunAngle).toFloat()

                    if (isDay && clamped in 0.01f..0.99f) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(IconSunGlow.copy(alpha = 0.6f), Color.Transparent),
                                center = Offset(markerX, markerY),
                                radius = 26f
                            ),
                            radius = 26f,
                            center = Offset(markerX, markerY)
                        )
                        drawCircle(color = Color.White, radius = 8f, center = Offset(markerX, markerY))
                    } else if (!isDay) {
                        drawCircle(color = accentColor, radius = 6f, center = Offset(markerX, horizonY))
                    }
                }

                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 5f, center = Offset(startX, horizonY))
                drawCircle(color = Color.White.copy(alpha = 0.6f), radius = 5f, center = Offset(endX, horizonY))
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = stringResource(R.string.sunrise_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Text(
                        text = sunriseTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.sunset_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Text(
                        text = sunsetTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun formatIsoTime(iso: String): String {
    val timePart = iso.substringAfter('T', "")
    return if (timePart.length >= 5) timePart.take(5) else "--:--"
}

private fun isoMinutesOfDay(iso: String): Int? {
    val timePart = iso.substringAfter('T', "")
    if (timePart.length < 5) return null
    val h = timePart.substring(0, 2).toIntOrNull() ?: return null
    val m = timePart.substring(3, 5).toIntOrNull() ?: return null
    return h * 60 + m
}

private fun computeDayProgress(sunriseIso: String, sunsetIso: String, currentIso: String): Float {
    val rise = isoMinutesOfDay(sunriseIso) ?: return 0.5f
    val set = isoMinutesOfDay(sunsetIso) ?: return 0.5f
    val now = isoMinutesOfDay(currentIso) ?: return 0.5f
    if (set <= rise) return 0.5f
    return ((now - rise).toFloat() / (set - rise).toFloat()).coerceIn(0f, 1f)
}
