package com.app.roam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.app.roam.ui.theme.LocalRoamPalette

/**
 * Full-bleed darkroom obsidian OR warm archival paper canvas with whisper-subtle
 * ambient radial accents. Adapts cleanly to Light/Dark/System theme mode.
 */
@Composable
fun AmbientCanvas(
    modifier: Modifier = Modifier,
    warmAccent: Color? = null,
    coolAccent: Color? = null,
    secondaryAccent: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalRoamPalette.current
    val resolvedWarm = warmAccent ?: palette.ambientWarm
    val resolvedCool = coolAccent ?: palette.ambientCool
    val resolvedSecondary = secondaryAccent ?: palette.ambientSecondary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(resolvedCool.copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = w * 0.92f
                ),
                center = Offset(w * 0.12f, h * 0.10f),
                radius = w * 0.92f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(resolvedSecondary.copy(alpha = 0.58f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.40f),
                    radius = w * 0.88f
                ),
                center = Offset(w * 0.92f, h * 0.40f),
                radius = w * 0.88f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(resolvedWarm.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(w * 0.20f, h * 0.84f),
                    radius = w * 0.86f
                ),
                center = Offset(w * 0.20f, h * 0.84f),
                radius = w * 0.86f
            )

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        palette.canvas.copy(alpha = 0.12f),
                        Color.Transparent,
                        palette.canvas.copy(alpha = 0.48f)
                    )
                )
            )
        }
        content()
    }
}
