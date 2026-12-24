package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.WeatherConditionKind
import com.example.data.WmoWeatherHelper
import com.example.ui.theme.IconCloudDark
import com.example.ui.theme.IconCloudHeavy
import com.example.ui.theme.IconCloudLight
import com.example.ui.theme.IconCloudLightEdge
import com.example.ui.theme.IconLightning
import com.example.ui.theme.IconMoonBody
import com.example.ui.theme.IconMoonShade
import com.example.ui.theme.IconRain
import com.example.ui.theme.IconSnow
import com.example.ui.theme.IconStar
import com.example.ui.theme.IconSunCore
import com.example.ui.theme.IconSunGlow
import com.example.ui.theme.ZenithTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherSvgIcon(
    weatherCode: Int,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    decorative: Boolean = false
) {
    val isDark = ZenithTheme.extendedColors.isDark
    val desc = WmoWeatherHelper.descriptionFr(weatherCode, isDay)
    val kind = WmoWeatherHelper.kindFor(weatherCode)

    val semanticModifier = if (decorative) {
        modifier
    } else {
        modifier.semantics { contentDescription = "Icône météo : $desc" }
    }

    Canvas(modifier = semanticModifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h)

        val cloudFill = if (isDark) IconCloudDark else IconCloudLight
        val cloudStroke = if (isDark) Color(0xFF94A3B8) else IconCloudLightEdge
        val darkCloudFill = if (isDark) Color(0xFF7C8EA3) else IconCloudHeavy

        when (kind) {
            WeatherConditionKind.CLEAR -> {
                if (isDay) {
                    drawSun(Offset(w * 0.5f, h * 0.5f), s * 0.24f, withRays = true)
                } else {
                    drawMoon(Offset(w * 0.48f, h * 0.52f), s * 0.27f, withStars = true)
                }
            }

            WeatherConditionKind.PARTLY_CLOUDY -> {
                if (isDay) {
                    drawSun(Offset(w * 0.62f, h * 0.36f), s * 0.19f, withRays = true)
                } else {
                    drawMoon(Offset(w * 0.64f, h * 0.34f), s * 0.19f, withStars = true)
                }
                drawSculptedCloud(
                    center = Offset(w * 0.45f, h * 0.62f),
                    scale = s * 0.80f,
                    fill = cloudFill,
                    stroke = cloudStroke
                )
            }

            WeatherConditionKind.CLOUDY -> {
                drawSculptedCloud(
                    center = Offset(w * 0.58f, h * 0.42f),
                    scale = s * 0.66f,
                    fill = darkCloudFill.copy(alpha = 0.55f),
                    stroke = Color.Transparent
                )
                drawSculptedCloud(
                    center = Offset(w * 0.46f, h * 0.58f),
                    scale = s * 0.84f,
                    fill = cloudFill,
                    stroke = cloudStroke
                )
            }

            WeatherConditionKind.FOG -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.42f),
                    scale = s * 0.78f,
                    fill = cloudFill,
                    stroke = cloudStroke
                )
                drawFogBars(s, darkCloudFill.copy(alpha = 0.7f))
            }

            WeatherConditionKind.DRIZZLE -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.42f),
                    scale = s * 0.80f,
                    fill = cloudFill,
                    stroke = cloudStroke
                )
                drawRainDrops(s, count = 2, heavy = false)
            }

            WeatherConditionKind.RAIN -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.40f),
                    scale = s * 0.82f,
                    fill = if (isDark) Color(0xFF9FB0C4) else Color(0xFFE6EDF3),
                    stroke = cloudStroke
                )
                drawRainDrops(s, count = 3, heavy = false)
            }

            WeatherConditionKind.HEAVY_RAIN -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.38f),
                    scale = s * 0.84f,
                    fill = darkCloudFill,
                    stroke = Color.Transparent
                )
                drawRainDrops(s, count = 4, heavy = true)
            }

            WeatherConditionKind.SNOW -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.40f),
                    scale = s * 0.82f,
                    fill = cloudFill,
                    stroke = cloudStroke
                )
                drawSnowFlakes(s)
            }

            WeatherConditionKind.STORM -> {
                drawSculptedCloud(
                    center = Offset(w * 0.5f, h * 0.37f),
                    scale = s * 0.84f,
                    fill = darkCloudFill,
                    stroke = Color.Transparent
                )
                drawLightningBolt(w, h, s)
            }
        }
    }
}

private fun DrawScope.drawSun(center: Offset, radius: Float, withRays: Boolean) {
    // Soft ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(IconSunGlow.copy(alpha = 0.42f), Color.Transparent),
            center = center,
            radius = radius * 2.1f
        ),
        radius = radius * 2.1f,
        center = center
    )

    if (withRays) {
        val rayInner = radius * 1.32f
        val rayOuter = radius * 1.72f
        val strokeW = (radius * 0.22f).coerceAtLeast(1.8f)
        for (i in 0 until 8) {
            val angle = i * (PI / 4.0)
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            drawLine(
                color = IconSunCore,
                start = Offset(center.x + cosA * rayInner, center.y + sinA * rayInner),
                end = Offset(center.x + cosA * rayOuter, center.y + sinA * rayOuter),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }

    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(IconSunGlow, IconSunCore),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        ),
        radius = radius,
        center = center
    )
}

private fun DrawScope.drawMoon(center: Offset, radius: Float, withStars: Boolean) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(IconMoonBody.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = radius * 1.9f
        ),
        radius = radius * 1.9f,
        center = center
    )

    // Crescent via path difference or layered arc
    val path = Path().apply {
        val r = radius
        moveTo(center.x + r * 0.15f, center.y - r)
        cubicTo(
            center.x - r * 1.05f, center.y - r * 0.85f,
            center.x - r * 1.05f, center.y + r * 0.9f,
            center.x + r * 0.22f, center.y + r * 0.98f
        )
        cubicTo(
            center.x + r * 0.72f, center.y + r * 0.95f,
            center.x + r * 1.02f, center.y + r * 0.56f,
            center.x + r * 0.98f, center.y + r * 0.30f
        )
        cubicTo(
            center.x + r * 0.25f, center.y + r * 0.45f,
            center.x - r * 0.26f, center.y - r * 0.12f,
            center.x + r * 0.15f, center.y - r
        )
        close()
    }

    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(IconMoonBody, IconMoonShade),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius)
        )
    )

    if (withStars) {
        drawStarDot(Offset(center.x + radius * 1.05f, center.y - radius * 0.58f), radius * 0.19f)
        drawStarDot(Offset(center.x + radius * 0.62f, center.y - radius * 1.02f), radius * 0.12f)
    }
}

private fun DrawScope.drawStarDot(center: Offset, r: Float) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x, center.y, center.x + r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r)
        quadraticTo(center.x, center.y, center.x - r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(path, color = IconStar)
}

private fun DrawScope.drawSculptedCloud(
    center: Offset,
    scale: Float,
    fill: Color,
    stroke: Color
) {
    val w = scale * 0.88f
    val h = scale * 0.46f
    val left = center.x - w / 2f
    val bottom = center.y + h * 0.42f

    val path = Path().apply {
        moveTo(left + w * 0.22f, bottom)
        lineTo(left + w * 0.80f, bottom)
        cubicTo(
            left + w * 1.02f, bottom,
            left + w * 1.04f, bottom - h * 0.62f,
            left + w * 0.78f, bottom - h * 0.65f
        )
        cubicTo(
            left + w * 0.76f, bottom - h * 1.15f,
            left + w * 0.34f, bottom - h * 1.18f,
            left + w * 0.27f, bottom - h * 0.72f
        )
        cubicTo(
            left - w * 0.04f, bottom - h * 0.72f,
            left - w * 0.04f, bottom,
            left + w * 0.22f, bottom
        )
        close()
    }

    drawPath(path = path, color = fill)
    if (stroke != Color.Transparent) {
        drawPath(
            path = path,
            color = stroke.copy(alpha = 0.65f),
            style = Stroke(width = (scale * 0.032f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawFogBars(s: Float, color: Color) {
    val strokeH = (s * 0.055f).coerceAtLeast(2.2f)
    val rows = listOf(
        Triple(0.18f, 0.82f, 0.68f),
        Triple(0.26f, 0.74f, 0.80f)
    )
    rows.forEach { (x1, x2, y) ->
        drawRoundRect(
            color = color,
            topLeft = Offset(s * x1, s * y),
            size = Size(s * (x2 - x1), strokeH),
            cornerRadius = CornerRadius(strokeH / 2f, strokeH / 2f)
        )
    }
}

private fun DrawScope.drawRainDrops(s: Float, count: Int, heavy: Boolean) {
    val strokeW = (s * if (heavy) 0.058f else 0.050f).coerceAtLeast(2.0f)
    val startY = s * 0.67f
    val dropLen = s * if (heavy) 0.19f else 0.13f
    val slant = -s * 0.055f

    val xs = when (count) {
        2 -> listOf(0.42f, 0.60f)
        3 -> listOf(0.32f, 0.50f, 0.68f)
        else -> listOf(0.26f, 0.42f, 0.58f, 0.74f)
    }
    xs.forEachIndexed { i, xFrac ->
        val yOffset = if (i % 2 == 1) s * 0.055f else 0f
        val start = Offset(s * xFrac, startY + yOffset)
        val end = Offset(start.x + slant, start.y + dropLen)
        drawLine(
            color = IconRain,
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSnowFlakes(s: Float) {
    val r = (s * 0.044f).coerceAtLeast(2.0f)
    val positions = listOf(
        Offset(s * 0.32f, s * 0.71f),
        Offset(s * 0.50f, s * 0.78f),
        Offset(s * 0.68f, s * 0.70f),
        Offset(s * 0.41f, s * 0.88f),
        Offset(s * 0.60f, s * 0.88f)
    )
    positions.forEach { pos ->
        drawCircle(color = IconSnow, radius = r, center = pos)
    }
}

private fun DrawScope.drawLightningBolt(w: Float, h: Float, s: Float) {
    val bolt = Path().apply {
        moveTo(w * 0.54f, h * 0.56f)
        lineTo(w * 0.41f, h * 0.74f)
        lineTo(w * 0.51f, h * 0.74f)
        lineTo(w * 0.44f, h * 0.91f)
        lineTo(w * 0.61f, h * 0.69f)
        lineTo(w * 0.51f, h * 0.69f)
        close()
    }
    drawPath(bolt, color = IconLightning)
    drawLine(
        color = IconRain.copy(alpha = 0.85f),
        start = Offset(w * 0.28f, h * 0.68f),
        end = Offset(w * 0.23f, h * 0.81f),
        strokeWidth = (s * 0.046f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = IconRain.copy(alpha = 0.85f),
        start = Offset(w * 0.72f, h * 0.68f),
        end = Offset(w * 0.67f, h * 0.81f),
        strokeWidth = (s * 0.046f).coerceAtLeast(1.8f),
        cap = StrokeCap.Round
    )
}
