package com.example.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.data.WeatherConditionKind
import com.example.data.WmoWeatherHelper
import com.example.ui.theme.GradientWeatherPalettes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object WeatherBitmapRenderer {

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

        // Multi-stop diagonal atmospheric gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(palette.topArgb, palette.midArgb, palette.bottomArgb),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bgPaint)

        // Ambient radial glow in top-right corner
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.80f, h * 0.25f, w * 0.62f,
                intArrayOf(applyAlpha(palette.glowArgb, 0.42f), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, glowPaint)

        // Subtle starfield on clear/partly cloudy nights
        if (palette.showStars) {
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = applyAlpha(Color.WHITE, 0.65f)
            }
            val stars = listOf(
                Triple(0.14f, 0.22f, 2.2f),
                Triple(0.28f, 0.14f, 1.5f),
                Triple(0.46f, 0.28f, 1.8f),
                Triple(0.62f, 0.12f, 2.4f),
                Triple(0.76f, 0.19f, 1.6f),
                Triple(0.88f, 0.34f, 1.9f),
                Triple(0.35f, 0.52f, 1.4f),
                Triple(0.58f, 0.46f, 1.6f)
            )
            stars.forEach { (xf, yf, r) ->
                canvas.drawCircle(w * xf, h * yf, r * (w / 420f).coerceAtLeast(1f), starPaint)
            }
        }

        // Subtle hairline inner rim for crisp separation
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
        canvas.drawRoundRect(
            RectF(2f, 2f, s - 2f, s - 2f),
            r,
            r,
            borderPaint
        )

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
        val s = sizePx.coerceAtLeast(64).toFloat()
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
            strokeWidth = (r * 0.22f).coerceAtLeast(3f)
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

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
        }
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
            strokeWidth = (s * 0.055f).coerceAtLeast(3f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(s * 0.20f, s * 0.68f, s * 0.80f, s * 0.68f, paint)
        canvas.drawLine(s * 0.28f, s * 0.80f, s * 0.72f, s * 0.80f, paint)
    }

    private fun drawDrops(canvas: Canvas, s: Float, count: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7CE0F9")
            strokeWidth = (s * 0.055f).coerceAtLeast(3f)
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
        val r = (s * 0.048f).coerceAtLeast(2.5f)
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
