package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ZenithExtendedColors(
    val hairline: Color,
    val inkMuted: Color,
    val sunAccent: Color,
    val sunSoftContainer: Color,
    val rainAccent: Color,
    val rainSoftContainer: Color,
    val tempCool: Color,
    val tempMild: Color,
    val tempWarm: Color,
    val tempHot: Color,
    val isDark: Boolean
)

private val LightExtendedColors = ZenithExtendedColors(
    hairline = HairlineLight,
    inkMuted = InkMutedLight,
    sunAccent = TerracottaAmberLight,
    sunSoftContainer = SoftAmberContainerLight,
    rainAccent = OceanTealLight,
    rainSoftContainer = SoftTealContainerLight,
    tempCool = TempCool,
    tempMild = TempMild,
    tempWarm = TempWarm,
    tempHot = TempHot,
    isDark = false
)

private val DarkExtendedColors = ZenithExtendedColors(
    hairline = HairlineDark,
    inkMuted = InkMutedDark,
    sunAccent = SaffronAmberDark,
    sunSoftContainer = SoftAmberContainerDark,
    rainAccent = SeafoamTealDark,
    rainSoftContainer = SoftTealContainerDark,
    tempCool = SeafoamTealDark,
    tempMild = TempMild,
    tempWarm = SunGoldDark,
    tempHot = TerracottaAmberLight,
    isDark = true
)

val LocalZenithColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = OceanTealLight,
    onPrimary = IvorySurface,
    primaryContainer = SoftTealContainerLight,
    onPrimaryContainer = InkPrimaryLight,
    secondary = TerracottaAmberLight,
    onSecondary = IvorySurface,
    secondaryContainer = SoftAmberContainerLight,
    onSecondaryContainer = InkPrimaryLight,
    background = ParchmentBg,
    onBackground = InkPrimaryLight,
    surface = IvorySurface,
    onSurface = InkPrimaryLight,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = InkSecondaryLight,
    outline = HairlineLight,
    error = ErrorRedLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorRedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = SeafoamTealDark,
    onPrimary = ObservatoryBg,
    primaryContainer = SoftTealContainerDark,
    onPrimaryContainer = InkPrimaryDark,
    secondary = SaffronAmberDark,
    onSecondary = ObservatoryBg,
    secondaryContainer = SoftAmberContainerDark,
    onSecondaryContainer = InkPrimaryDark,
    background = ObservatoryBg,
    onBackground = InkPrimaryDark,
    surface = SlateSurface,
    onSurface = InkPrimaryDark,
    surfaceVariant = DeepSlateVariant,
    onSurfaceVariant = InkSecondaryDark,
    outline = HairlineDark,
    error = ErrorRedDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorRedDark
)

val ZenithShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun ZenithMeteoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalZenithColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ZenithShapes,
            content = content
        )
    }
}

object ZenithTheme {
    val extendedColors: ZenithExtendedColors
        @Composable get() = LocalZenithColors.current
}
