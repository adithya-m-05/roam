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
import com.app.roam.ui.theme.AmbientAmber
import com.app.roam.ui.theme.AmbientSlateBlue
import com.app.roam.ui.theme.AmbientTeal
import com.app.roam.ui.theme.ObsidianBase

/**
 * Full-bleed deep obsidian canvas with soft ambient radial mesh accents
 * so translucent frosted glass surfaces subtly refract teal, slate blue, and warm amber light.
 * Uses pure multi-stop radial gradients (no full-screen blur pass) to keep 120Hz frame times minimal.
 */
@Composable
fun AmbientCanvas(
    modifier: Modifier = Modifier,
    warmAccent: Color = AmbientAmber,
    coolAccent: Color = AmbientTeal,
    secondaryAccent: Color = AmbientSlateBlue,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left muted teal ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coolAccent.copy(alpha = 0.58f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = w * 0.92f
                ),
                center = Offset(w * 0.12f, h * 0.10f),
                radius = w * 0.92f
            )

            // Mid-right deep slate blue ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(secondaryAccent.copy(alpha = 0.62f), Color.Transparent),
                    center = Offset(w * 0.92f, h * 0.40f),
                    radius = w * 0.88f
                ),
                center = Offset(w * 0.92f, h * 0.40f),
                radius = w * 0.88f
            )

            // Lower-left warm amber ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(warmAccent.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(w * 0.20f, h * 0.84f),
                    radius = w * 0.86f
                ),
                center = Offset(w * 0.20f, h * 0.84f),
                radius = w * 0.86f
            )

            // Soft vignette keeping obsidian depth around outer edges
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianBase.copy(alpha = 0.15f),
                        Color.Transparent,
                        ObsidianBase.copy(alpha = 0.55f)
                    )
                )
            )
        }
        content()
    }
}
