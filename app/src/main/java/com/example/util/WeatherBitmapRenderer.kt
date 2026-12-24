package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.WeatherConditionKind
import com.example.data.WeatherForecast
import com.example.data.WmoWeatherHelper
import com.example.ui.theme.GradientWeatherPalettes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object WeatherBitmapRenderer {

    /**
     * Renders a full-screen Gradient Weather view matching the phone app directly onto
     * the Android Auto MapWithContentTemplate Surface. Respects the safe visible area
     * so nothing important is obscured by the host template overlay.
     */
    fun renderCarFullSurface(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        visibleArea: Rect?,
        forecast: WeatherForecast?,
        amoledMode: Boolean = false
    ) {
        val w = widthPx.toFloat().coerceAtLeast(1f)
        val h = heightPx.toFloat().coerceAtLeast(1f)
        val palette = GradientWeatherPalettes.paletteFor(
            weatherCode = forecast?.weatherCode ?: 0,
            isDay = forecast?.isDay ?: true,
            amoledMode = amoledMode
        )

        // 1. Full-bleed sky-reactive dynamic gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w * 0.45f, h,
                intArrayOf(palette.topArgb, palette.midArgb, palette.bottomArgb),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.80f, h * 0.16f, maxOf(w, h) * 0.55f,
                intArrayOf(applyAlpha(palette.glowArgb, 0.36f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, glowPaint)

        // Starfield on clear/partly cloudy nights
        if (palette.showStars) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(Color.WHITE, 0.65f)
            }
            val stars = listOf(
                Triple(0.12f, 0.14f, 2.2f), Triple(0.27f, 0.09f, 1.5f),
                Triple(0.42f, 0.19f, 1.8f), Triple(0.58f, 0.10f, 2.4f),
                Triple(0.73f, 0.16f, 1.6f), Triple(0.86f, 0.28f, 2.0f),
                Triple(0.93f, 0.13f, 1.4f), Triple(0.65f, 0.34f, 1.3f)
            )
            stars.forEach { (xf, yf, r) ->
                canvas.drawCircle(w * xf, h * yf, r * (w / 720f).coerceAtLeast(1f), starPaint)
            }
        }

        if (forecast == null) return

        // Safe drawable box respecting Android Auto host overlay rect
        val pad = minOf(w, h) * 0.045f
        val safeLeft = (visibleArea?.left?.toFloat() ?: 0f) + pad
        val safeTop = (visibleArea?.top?.toFloat() ?: 0f) + pad
        val safeRight = (visibleArea?.right?.toFloat() ?: w) - pad
        val safeBottom = (visibleArea?.bottom?.toFloat() ?: h) - pad
        val boxW = (safeRight - safeLeft).coerceAtLeast(180f)
        val boxH = (safeBottom - safeTop).coerceAtLeast(140f)
        val scale = (minOf(boxW, boxH) / 420f).coerceIn(0.62f, 1.8f)

        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = applyAlpha(Color.WHITE, 0.14f) }
        val glassBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (1.5f * scale).coerceAtLeast(1f)
            color = applyAlpha(Color.WHITE, 0.24f)
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 20f * scale
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(Color.WHITE, 0.88f)
            textSize = 14f * scale
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(Color.WHITE, 0.68f)
            textSize = 12f * scale
        }

        val gap = 14f * scale
        val isLandscapeBox = boxW >= boxH * 1.15f
        val heroRect: RectF
        val detailsRect: RectF

        if (isLandscapeBox) {
            val leftW = boxW * 0.44f
            heroRect = RectF(safeLeft, safeTop, safeLeft + leftW, safeBottom)
            detailsRect = RectF(safeLeft + leftW + gap, safeTop, safeRight, safeBottom)
        } else {
            val topH = boxH * 0.44f
            heroRect = RectF(safeLeft, safeTop, safeRight, safeTop + topH)
            detailsRect = RectF(safeLeft, safeTop + topH + gap, safeRight, safeBottom)
        }

        val cardRadius = 26f * scale
        canvas.drawRoundRect(heroRect, cardRadius, cardRadius, glassFill)
        canvas.drawRoundRect(heroRect, cardRadius, cardRadius, glassBorder)

        // Hero card contents (city, temp, condition, icon, min/max, solar arc)
        val hp = 20f * scale
        val cityText = forecast.city.name
        titlePaint.textSize = 22f * scale
        canvas.drawText(cityText, heroRect.left + hp, heroRect.top + hp + 20f * scale, titlePaint)

        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 72f * scale
        }
        val tempY = heroRect.centerY() + 10f * scale
        canvas.drawText("${forecast.currentTemp.roundToInt()}°", heroRect.left + hp, tempY, tempPaint)

        val desc = WmoWeatherHelper.descriptionFr(forecast.weatherCode, forecast.isDay)
        bodyPaint.textSize = 16f * scale
        canvas.drawText(desc, heroRect.left + hp, tempY + 26f * scale, bodyPaint)

        val today = forecast.daily.firstOrNull()
        if (today != null) {
            mutedPaint.textSize = 13f * scale
            canvas.drawText(
                "Min ${today.minTemp.roundToInt()}°  ·  Max ${today.maxTemp.roundToInt()}°",
                heroRect.left + hp,
                tempY + 46f * scale,
                mutedPaint
            )
        }

        val iconSize = (minOf(heroRect.width(), heroRect.height()) * 0.36f).toInt().coerceIn(56, 220)
        val iconBmp = renderWeatherIcon(iconSize, forecast.weatherCode, forecast.isDay)
        canvas.drawBitmap(
            iconBmp,
            heroRect.right - hp - iconBmp.width,
            heroRect.centerY() - iconBmp.height * 0.58f,
            null
        )

        // Mini sun cycle arc along bottom of hero card
        val riseStr = forecast.sunriseIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }
        val setStr = forecast.sunsetIso.substringAfter('T', "").take(5).ifEmpty { "--:--" }
        val arcBottom = heroRect.bottom - 28f * scale
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * scale
            color = applyAlpha(Color.WHITE, 0.30f)
            pathEffect = DashPathEffect(floatArrayOf(6f * scale, 6f * scale), 0f)
        }
        val arcPath = Path().apply {
            val ax1 = heroRect.left + hp
            val ax2 = heroRect.right - hp
            val acx = (ax1 + ax2) / 2f
            val arx = (ax2 - ax1) / 2f
            val ary = 24f * scale
            for (i in 0..24) {
                val t = i / 24f
                val a = PI * (1.0 - t)
                val px = acx + arx * cos(a).toFloat()
                val py = arcBottom - ary * sin(a).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
        }
        canvas.drawPath(arcPath, arcPaint)
        mutedPaint.textSize = 11f * scale
        canvas.drawText("Lever $riseStr", heroRect.left + hp, heroRect.bottom - 10f * scale, mutedPaint)
        val setWidth = mutedPaint.measureText("Coucher $setStr")
        canvas.drawText("Coucher $setStr", heroRect.right - hp - setWidth, heroRect.bottom - 10f * scale, mutedPaint)

        // Right/Bottom stack: Metrics row + 24h mini strip + 5-day gradient bars
        val availH = detailsRect.height()
        val metricH = availH * 0.25f
        val hourlyH = availH * 0.32f
        val dailyTop = detailsRect.top + metricH + hourlyH + gap * 1.3f

        // Metric tiles
        val mW = (detailsRect.width() - gap * 2) / 3f
        val metrics = listOf(
            "RESSENTI" to "${forecast.apparentTemp.roundToInt()}°",
            "HUMIDITÉ" to "${forecast.humidity}%",
            "VENT" to "${forecast.windSpeedKmh.roundToInt()} km/h"
        )
        metrics.forEachIndexed { idx, (label, value) ->
            val left = detailsRect.left + idx * (mW + gap)
            val rect = RectF(left, detailsRect.top, left + mW, detailsRect.top + metricH)
            canvas.drawRoundRect(rect, 18f * scale, 18f * scale, glassFill)
            canvas.drawRoundRect(rect, 18f * scale, 18f * scale, glassBorder)
            mutedPaint.textSize = 10.5f * scale
            canvas.drawText(label, rect.left + 12f * scale, rect.top + 22f * scale, mutedPaint)
            titlePaint.textSize = 20f * scale
            canvas.drawText(value, rect.left + 12f * scale, rect.bottom - 16f * scale, titlePaint)
        }

        // Hourly strip card (6 key hours)
        val hourlyRect = RectF(
            detailsRect.left,
            detailsRect.top + metricH + gap * 0.65f,
            detailsRect.right,
            detailsRect.top + metricH + gap * 0.65f + hourlyH
        )
        canvas.drawRoundRect(hourlyRect, 18f * scale, 18f * scale, glassFill)
        canvas.drawRoundRect(hourlyRect, 18f * scale, 18f * scale, glassBorder)

        val sampled = forecast.hourly.filterIndexed { i, _ -> i % 4 == 0 }.take(6)
        if (sampled.isNotEmpty()) {
            val colW = hourlyRect.width() / sampled.size
            sampled.forEachIndexed { i, item ->
                val cx = hourlyRect.left + colW * i + colW / 2f
                val hLabel = if (item.isNow) "Maint." else item.hourLabel
                mutedPaint.textSize = 11f * scale
                val lw = mutedPaint.measureText(hLabel)
                canvas.drawText(hLabel, cx - lw / 2f, hourlyRect.top + 20f * scale, mutedPaint)

                val hIconSize = (minOf(colW * 0.55f, hourlyRect.height() * 0.36f)).toInt().coerceIn(22, 72)
                val hIcon = renderWeatherIcon(hIconSize, item.weatherCode, item.isDay)
                canvas.drawBitmap(hIcon, cx - hIcon.width / 2f, hourlyRect.centerY() - hIcon.height / 2f, null)

                bodyPaint.textSize = 13f * scale
                val tStr = "${item.temperature.roundToInt()}°"
                val tw = bodyPaint.measureText(tStr)
                canvas.drawText(tStr, cx - tw / 2f, hourlyRect.bottom - 12f * scale, bodyPaint)
            }
        }

        // 5-day card with proportional thermal gradient bars
        val dailyRect = RectF(detailsRect.left, dailyTop, detailsRect.right, detailsRect.bottom)
        if (dailyRect.height() > 60f) {
            canvas.drawRoundRect(dailyRect, 18f * scale, 18f * scale, glassFill)
            canvas.drawRoundRect(dailyRect, 18f * scale, 18f * scale, glassBorder)

            val days = forecast.daily.take(5)
            val globalMin = days.minOfOrNull { it.minTemp } ?: 0.0
            val globalMax = days.maxOfOrNull { it.maxTemp } ?: 1.0
            val span = (globalMax - globalMin).coerceAtLeast(1.0)
            val rowH = (dailyRect.height() - 18f * scale) / days.size.coerceAtLeast(1)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = applyAlpha(Color.WHITE, 0.22f) }
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    dailyRect.left + dailyRect.width() * 0.45f, 0f,
                    dailyRect.right - 52f * scale, 0f,
                    intArrayOf(
                        Color.parseColor("#3898B8"),
                        Color.parseColor("#7AC098"),
                        Color.parseColor("#F2A538"),
                        Color.parseColor("#D96126")
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }

            days.forEachIndexed { idx, day ->
                val cy = dailyRect.top + 9f * scale + rowH * idx + rowH / 2f
                bodyPaint.textSize = 12f * scale
                canvas.drawText(day.dayLabel.take(10), dailyRect.left + 14f * scale, cy + 4f * scale, bodyPaint)

                val minStr = "${day.minTemp.roundToInt()}°"
                val maxStr = "${day.maxTemp.roundToInt()}°"
                val barLeft = dailyRect.left + dailyRect.width() * 0.42f
                val barRight = dailyRect.right - 48f * scale
                val barW = (barRight - barLeft).coerceAtLeast(24f)
                val barH = (7f * scale).coerceAtLeast(4f)

                mutedPaint.textSize = 11f * scale
                val minW = mutedPaint.measureText(minStr)
                canvas.drawText(minStr, barLeft - minW - 8f * scale, cy + 4f * scale, mutedPaint)

                canvas.drawRoundRect(RectF(barLeft, cy - barH / 2f, barRight, cy + barH / 2f), barH / 2f, barH / 2f, trackPaint)
                val startF = ((day.minTemp - globalMin) / span).toFloat().coerceIn(0f, 1f)
                val endF = ((day.maxTemp - globalMin) / span).toFloat().coerceIn(startF, 1f)
                val segL = barLeft + barW * startF
                val segR = (barLeft + barW * endF).coerceAtLeast(segL + barH)
                canvas.drawRoundRect(RectF(segL, cy - barH / 2f, segR, cy + barH / 2f), barH / 2f, barH / 2f, barPaint)

                bodyPaint.textSize = 11.5f * scale
                canvas.drawText(maxStr, barRight + 8f * scale, cy + 4f * scale, bodyPaint)
            }
        }

        // Subtle footer timestamp
        val updated = SimpleDateFormat("HH:mm", Locale.FRENCH).format(Date(forecast.fetchedAtMillis))
        mutedPaint.textSize = 10f * scale
        val stamp = "Mis à jour $updated · Open-Meteo"
        val sw = mutedPaint.measureText(stamp)
        canvas.drawText(stamp, safeRight - sw, safeBottom + pad * 0.62f, mutedPaint)
    }

    /**
     * Renders a rounded dynamic sky-reactive gradient card background bitmap
     * for the Android Auto-ready home-screen widget.
     */
    fun renderWidgetBackground(
        widthPx: Int,
        heightPx: Int,
        weatherCode: Int,
        isDay: Boolean,
        cornerRadiusPx: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(100)
        val h = heightPx.coerceAtLeast(80)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = GradientWeatherPalettes.paletteFor(weatherCode, isDay, amoledMode = false)

        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        val clipPath = Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(palette.topArgb, palette.midArgb, palette.bottomArgb),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.80f, h * 0.25f, w * 0.62f,
                intArrayOf(applyAlpha(palette.glowArgb, 0.42f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)

        if (palette.showStars) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(Color.WHITE, 0.65f)
            }
            val stars = listOf(
                Triple(0.14f, 0.22f, 2.2f), Triple(0.28f, 0.14f, 1.5f),
                Triple(0.46f, 0.28f, 1.8f), Triple(0.62f, 0.12f, 2.4f),
                Triple(0.76f, 0.19f, 1.6f), Triple(0.88f, 0.34f, 1.9f),
                Triple(0.35f, 0.52f, 1.4f), Triple(0.58f, 0.46f, 1.6f)
            )
            stars.forEach { (xf, yf, r) ->
                canvas.drawCircle(w * xf, h * yf, r * (w / 420f).coerceAtLeast(1f), starPaint)
            }
        }

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = applyAlpha(Color.WHITE, 0.22f)
        }
        canvas.drawRoundRect(
            RectF(1f, 1f, w - 1f, h - 1f),
            cornerRadiusPx,
            cornerRadiusPx,
            strokePaint
        )
        canvas.restore()
        return bitmap
    }

    /**
     * Renders a crisp Gradient Weather badge bitmap for Android Auto Car App templates.
     */
    fun renderCarBadgeIcon(
        sizePx: Int,
        weatherCode: Int,
        isDay: Boolean
    ): Bitmap {
        val s = sizePx.coerceAtLeast(96)
        val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = GradientWeatherPalettes.paletteFor(weatherCode, isDay)
        val r = s * 0.26f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s.toFloat(), s.toFloat(),
                intArrayOf(palette.topArgb, palette.midArgb, palette.bottomArgb),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, s.toFloat(), s.toFloat()), r, r, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (s * 0.025f).coerceAtLeast(2f)
            color = applyAlpha(Color.WHITE, 0.25f)
        }
        canvas.drawRoundRect(RectF(2f, 2f, s - 2f, s - 2f), r, r, borderPaint)

        val iconBmp = renderWeatherIcon(
            sizePx = (s * 0.72f).toInt(),
            weatherCode = weatherCode,
            isDay = isDay
        )
        val offset = (s - iconBmp.width) / 2f
        canvas.drawBitmap(iconBmp, offset, offset, null)
        return bitmap
    }

    /**
     * Renders a crisp standalone weather condition icon bitmap (used in widgets & Car App).
     */
    fun renderWeatherIcon(
        sizePx: Int,
        weatherCode: Int,
        isDay: Boolean
    ): Bitmap {
        val s = sizePx.coerceAtLeast(24).toFloat()
        val bitmap = Bitmap.createBitmap(s.toInt(), s.toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val kind = WmoWeatherHelper.kindFor(weatherCode)

        when (kind) {
            WeatherConditionKind.CLEAR -> {
                if (isDay) drawSun(canvas, s * 0.5f, s * 0.5f, s * 0.23f)
                else drawMoon(canvas, s * 0.48f, s * 0.52f, s * 0.26f)
            }
            WeatherConditionKind.PARTLY_CLOUDY -> {
                if (isDay) drawSun(canvas, s * 0.62f, s * 0.36f, s * 0.18f)
                else drawMoon(canvas, s * 0.64f, s * 0.34f, s * 0.18f)
                drawCloud(canvas, s * 0.46f, s * 0.62f, s * 0.78f, Color.WHITE)
            }
            WeatherConditionKind.CLOUDY -> {
                drawCloud(canvas, s * 0.58f, s * 0.42f, s * 0.64f, applyAlpha(Color.WHITE, 0.6f))
                drawCloud(canvas, s * 0.46f, s * 0.58f, s * 0.80f, Color.WHITE)
            }
            WeatherConditionKind.FOG -> {
                drawCloud(canvas, s * 0.5f, s * 0.42f, s * 0.76f, Color.WHITE)
                drawFog(canvas, s)
            }
            WeatherConditionKind.DRIZZLE -> {
                drawCloud(canvas, s * 0.5f, s * 0.40f, s * 0.78f, Color.WHITE)
                drawDrops(canvas, s, 2)
            }
            WeatherConditionKind.RAIN -> {
                drawCloud(canvas, s * 0.5f, s * 0.38f, s * 0.80f, Color.parseColor("#E6F0FA"))
                drawDrops(canvas, s, 3)
            }
            WeatherConditionKind.HEAVY_RAIN -> {
                drawCloud(canvas, s * 0.5f, s * 0.36f, s * 0.82f, Color.parseColor("#CBD5E1"))
                drawDrops(canvas, s, 4)
            }
            WeatherConditionKind.SNOW -> {
                drawCloud(canvas, s * 0.5f, s * 0.38f, s * 0.78f, Color.WHITE)
                drawSnow(canvas, s)
            }
            WeatherConditionKind.STORM -> {
                drawCloud(canvas, s * 0.5f, s * 0.36f, s * 0.82f, Color.parseColor("#CBD5E1"))
                drawLightning(canvas, s)
            }
        }
        return bitmap
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 2.1f,
                intArrayOf(applyAlpha(Color.parseColor("#FFD166"), 0.55f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 2.1f, glow)

        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFE08A")
            strokeWidth = (r * 0.22f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 8) {
            val a = i * (PI / 4.0)
            canvas.drawLine(
                cx + (cos(a) * r * 1.32f).toFloat(),
                cy + (sin(a) * r * 1.32f).toFloat(),
                cx + (cos(a) * r * 1.72f).toFloat(),
                cy + (sin(a) * r * 1.72f).toFloat(),
                rayPaint
            )
        }

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#FFF0A6"),
                Color.parseColor("#F59E0B"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, sunPaint)
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val path = Path().apply {
            moveTo(cx + r * 0.15f, cy - r)
            cubicTo(cx - r * 1.05f, cy - r * 0.85f, cx - r * 1.05f, cy + r * 0.9f, cx + r * 0.22f, cy + r * 0.98f)
            cubicTo(cx + r * 0.72f, cy + r * 0.95f, cx + r * 1.02f, cy + r * 0.56f, cx + r * 0.98f, cy + r * 0.30f)
            cubicTo(cx + r * 0.25f, cy + r * 0.45f, cx - r * 0.26f, cy - r * 0.12f, cx + r * 0.15f, cy - r)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#F8FAFC"),
                Color.parseColor("#CBD5E1"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, paint)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FDE68A") }
        canvas.drawCircle(cx + r * 0.92f, cy - r * 0.56f, r * 0.16f, starPaint)
        canvas.drawCircle(cx + r * 0.56f, cy - r * 0.92f, r * 0.11f, starPaint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float, fill: Int) {
        val w = scale * 0.88f
        val h = scale * 0.46f
        val left = cx - w / 2f
        val bottom = cy + h * 0.42f
        val path = Path().apply {
            moveTo(left + w * 0.22f, bottom)
            lineTo(left + w * 0.80f, bottom)
            cubicTo(left + w * 1.02f, bottom, left + w * 1.04f, bottom - h * 0.62f, left + w * 0.78f, bottom - h * 0.65f)
            cubicTo(left + w * 0.76f, bottom - h * 1.15f, left + w * 0.34f, bottom - h * 1.18f, left + w * 0.27f, bottom - h * 0.72f)
            cubicTo(left - w * 0.04f, bottom - h * 0.72f, left - w * 0.04f, bottom, left + w * 0.22f, bottom)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
    }

    private fun drawFog(canvas: Canvas, s: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(Color.WHITE, 0.78f)
            strokeWidth = (s * 0.055f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(s * 0.20f, s * 0.68f, s * 0.80f, s * 0.68f, paint)
        canvas.drawLine(s * 0.28f, s * 0.80f, s * 0.72f, s * 0.80f, paint)
    }

    private fun drawDrops(canvas: Canvas, s: Float, count: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CE0F9")
            strokeWidth = (s * 0.055f).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
        }
        val xs = when (count) {
            2 -> listOf(0.41f, 0.60f)
            3 -> listOf(0.32f, 0.50f, 0.68f)
            else -> listOf(0.26f, 0.42f, 0.58f, 0.74f)
        }
        xs.forEachIndexed { idx, xf ->
            val yOff = if (idx % 2 == 1) s * 0.05f else 0f
            val sx = s * xf
            val sy = s * 0.66f + yOff
            canvas.drawLine(sx, sy, sx - s * 0.05f, sy + s * 0.14f, paint)
        }
    }

    private fun drawSnow(canvas: Canvas, s: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E0F2FE") }
        val r = (s * 0.048f).coerceAtLeast(2f)
        listOf(
            0.32f to 0.71f, 0.50f to 0.79f, 0.68f to 0.70f,
            0.41f to 0.88f, 0.60f to 0.88f
        ).forEach { (xf, yf) ->
            canvas.drawCircle(s * xf, s * yf, r, paint)
        }
    }

    private fun drawLightning(canvas: Canvas, s: Float) {
        val path = Path().apply {
            moveTo(s * 0.54f, s * 0.54f)
            lineTo(s * 0.40f, s * 0.74f)
            lineTo(s * 0.50f, s * 0.74f)
            lineTo(s * 0.43f, s * 0.92f)
            lineTo(s * 0.62f, s * 0.69f)
            lineTo(s * 0.51f, s * 0.69f)
            close()
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FACC15") })
    }

    private fun applyAlpha(color: Int, alpha: Float): Int =
        Color.argb(
            (alpha.coerceIn(0f, 1f) * 255).toInt(),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
}
