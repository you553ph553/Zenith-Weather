package com.example.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import com.example.data.WeatherConditionKind
import com.example.data.WmoWeatherHelper

/**
 * Dynamic sky-reactive gradient palettes inspired by Gradient Weather:
 * "the interface shifts smoothly with the sky."
 */
data class SkyGradientPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val glow: Color,
    val accent: Color,
    val accentSecondary: Color,
    val showStars: Boolean = false
) {
    val topArgb: Int get() = top.toArgbInt()
    val midArgb: Int get() = mid.toArgbInt()
    val bottomArgb: Int get() = bottom.toArgbInt()
    val glowArgb: Int get() = glow.toArgbInt()
    val accentArgb: Int get() = accent.toArgbInt()

    private fun Color.toArgbInt(): Int = AndroidColor.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}

object GradientWeatherPalettes {

    fun paletteFor(
        weatherCode: Int,
        isDay: Boolean,
        amoledMode: Boolean = false
    ): SkyGradientPalette {
        val kind = WmoWeatherHelper.kindFor(weatherCode)

        val base = if (!isDay) {
            when (kind) {
                WeatherConditionKind.CLEAR -> SkyGradientPalette(
                    top = Color(0xFF0A1428),
                    mid = Color(0xFF152950),
                    bottom = Color(0xFF283E70),
                    glow = Color(0xFF6B8CE3),
                    accent = Color(0xFF9EC5FF),
                    accentSecondary = Color(0xFFFDE68A),
                    showStars = true
                )
                WeatherConditionKind.PARTLY_CLOUDY -> SkyGradientPalette(
                    top = Color(0xFF0E1729),
                    mid = Color(0xFF1E2D4D),
                    bottom = Color(0xFF2F3F61),
                    glow = Color(0xFF6380B8),
                    accent = Color(0xFF94B8F0),
                    accentSecondary = Color(0xFFE2E8F0),
                    showStars = true
                )
                WeatherConditionKind.STORM -> SkyGradientPalette(
                    top = Color(0xFF0C0F1C),
                    mid = Color(0xFF1D223A),
                    bottom = Color(0xFF2E2A4A),
                    glow = Color(0xFF6C5CE7),
                    accent = Color(0xFFFACC15),
                    accentSecondary = Color(0xFF818CF8)
                )
                WeatherConditionKind.RAIN,
                WeatherConditionKind.HEAVY_RAIN,
                WeatherConditionKind.DRIZZLE -> SkyGradientPalette(
                    top = Color(0xFF0B1420),
                    mid = Color(0xFF182A3E),
                    bottom = Color(0xFF223C54),
                    glow = Color(0xFF3898B8),
                    accent = Color(0xFF67D2EE),
                    accentSecondary = Color(0xFF93C5FD)
                )
                WeatherConditionKind.SNOW -> SkyGradientPalette(
                    top = Color(0xFF10192B),
                    mid = Color(0xFF243452),
                    bottom = Color(0xFF3E5275),
                    glow = Color(0xFF93C5FD),
                    accent = Color(0xFFBFDBFE),
                    accentSecondary = Color(0xFFE0E7FF),
                    showStars = true
                )
                else -> SkyGradientPalette(
                    top = Color(0xFF111824),
                    mid = Color(0xFF222E3F),
                    bottom = Color(0xFF354356),
                    glow = Color(0xFF64748B),
                    accent = Color(0xFFCBD5E1),
                    accentSecondary = Color(0xFF94A3B8)
                )
            }
        } else {
            when (kind) {
                WeatherConditionKind.CLEAR -> SkyGradientPalette(
                    top = Color(0xFFD96523),
                    mid = Color(0xFFEA932E),
                    bottom = Color(0xFF3A4C72),
                    glow = Color(0xFFFFD166),
                    accent = Color(0xFFFFE08A),
                    accentSecondary = Color(0xFFFFB24D)
                )
                WeatherConditionKind.PARTLY_CLOUDY -> SkyGradientPalette(
                    top = Color(0xFF1C6BA0),
                    mid = Color(0xFF3A8FB7),
                    bottom = Color(0xFFD99B52),
                    glow = Color(0xFFFFD685),
                    accent = Color(0xFFFFE49E),
                    accentSecondary = Color(0xFF8BE0F5)
                )
                WeatherConditionKind.CLOUDY -> SkyGradientPalette(
                    top = Color(0xFF344454),
                    mid = Color(0xFF52667A),
                    bottom = Color(0xFF7B8E9E),
                    glow = Color(0xFFB5C5D4),
                    accent = Color(0xFFE2ECF4),
                    accentSecondary = Color(0xFF93B4CC)
                )
                WeatherConditionKind.FOG -> SkyGradientPalette(
                    top = Color(0xFF3D4B56),
                    mid = Color(0xFF62727D),
                    bottom = Color(0xFF8D9AA3),
                    glow = Color(0xFFD0DAE0),
                    accent = Color(0xFFEFF4F7),
                    accentSecondary = Color(0xFFAAB8C2)
                )
                WeatherConditionKind.DRIZZLE,
                WeatherConditionKind.RAIN -> SkyGradientPalette(
                    top = Color(0xFF13334C),
                    mid = Color(0xFF1E5673),
                    bottom = Color(0xFF2D7690),
                    glow = Color(0xFF56B4D3),
                    accent = Color(0xFF7CE0F9),
                    accentSecondary = Color(0xFF93C5FD)
                )
                WeatherConditionKind.HEAVY_RAIN -> SkyGradientPalette(
                    top = Color(0xFF0E2235),
                    mid = Color(0xFF1A3A52),
                    bottom = Color(0xFF26536E),
                    glow = Color(0xFF4294B8),
                    accent = Color(0xFF6ED6F5),
                    accentSecondary = Color(0xFF60A5FA)
                )
                WeatherConditionKind.SNOW -> SkyGradientPalette(
                    top = Color(0xFF304B72),
                    mid = Color(0xFF5777A3),
                    bottom = Color(0xFF96B1D4),
                    glow = Color(0xFFDBEAFE),
                    accent = Color(0xFFFFFFFF),
                    accentSecondary = Color(0xFFBAE6FD)
                )
                WeatherConditionKind.STORM -> SkyGradientPalette(
                    top = Color(0xFF16192B),
                    mid = Color(0xFF2A2E4B),
                    bottom = Color(0xFF433C63),
                    glow = Color(0xFF818CF8),
                    accent = Color(0xFFFACC15),
                    accentSecondary = Color(0xFFA5B4FC)
                )
            }
        }

        return if (amoledMode) {
            base.copy(
                top = Color(0xFF000000),
                mid = Color(0xFF05070B),
                bottom = base.bottom.copy(alpha = 0.28f),
                glow = base.glow.copy(alpha = 0.55f)
            )
        } else {
            base
        }
    }
}
