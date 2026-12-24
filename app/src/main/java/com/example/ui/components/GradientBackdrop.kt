package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SkyGradientPalette

private val NightStarPoints = listOf(
    Triple(0.08f, 0.06f, 1.8f),
    Triple(0.19f, 0.14f, 1.2f),
    Triple(0.31f, 0.05f, 1.5f),
    Triple(0.44f, 0.12f, 1.1f),
    Triple(0.58f, 0.07f, 2.0f),
    Triple(0.71f, 0.15f, 1.3f),
    Triple(0.84f, 0.08f, 1.6f),
    Triple(0.92f, 0.21f, 1.4f),
    Triple(0.14f, 0.28f, 1.1f),
    Triple(0.66f, 0.27f, 1.2f),
    Triple(0.88f, 0.36f, 1.0f),
    Triple(0.26f, 0.38f, 1.3f)
)

/**
 * Full-bleed smooth weather-reactive atmospheric gradient backdrop inspired by Gradient Weather.
 */
@Composable
fun GradientSkyBackdrop(
    palette: SkyGradientPalette,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val top by animateColorAsState(palette.top, tween(900), label = "sky_top")
    val mid by animateColorAsState(palette.mid, tween(900), label = "sky_mid")
    val bottom by animateColorAsState(palette.bottom, tween(900), label = "sky_bottom")
    val glow by animateColorAsState(palette.glow, tween(900), label = "sky_glow")

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Vertical-diagonal shifting sky gradient
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(top, mid, bottom),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * 0.45f, size.height)
                )
            )

            // Soft upper-right luminous aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glow.copy(alpha = 0.36f), Color.Transparent),
                    center = Offset(size.width * 0.78f, size.height * 0.14f),
                    radius = size.maxDimension * 0.56f
                ),
                radius = size.maxDimension * 0.56f,
                center = Offset(size.width * 0.78f, size.height * 0.14f)
            )

            // Secondary gentle lower-left atmospheric haze
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bottom.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * 0.16f, size.height * 0.88f),
                    radius = size.maxDimension * 0.48f
                ),
                radius = size.maxDimension * 0.48f,
                center = Offset(size.width * 0.16f, size.height * 0.88f)
            )

            // Delicate static starfield on clear/partly cloudy nights (distraction-safe)
            if (palette.showStars) {
                NightStarPoints.forEach { (xf, yf, radiusDp) ->
                    val center = Offset(size.width * xf, size.height * yf)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = radiusDp * density * 0.9f,
                        center = center
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = radiusDp * density * 2.5f,
                        center = center
                    )
                }
            }
        }
        content()
    }
}
