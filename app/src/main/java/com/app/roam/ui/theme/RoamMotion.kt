package com.app.roam.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Shared iOS-inspired spring & deceleration motion tokens for consistent,
 * interruptible, buttery-smooth 120Hz choreography across Roam.
 */
object RoamMotion {
    // Authentic UINavigationController / SwiftUI sheet deceleration curve
    val IosDeceleration = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    // Silky critically-damped glide for screens, cards, and sheet settles
    fun <T> smoothSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = 0.88f,
            stiffness = 360f,
            visibilityThreshold = visibilityThreshold
        )

    // Crisp liquid snap for sliding pills, underlines, and toggles
    fun <T> snappySpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = 0.82f,
            stiffness = 520f,
            visibilityThreshold = visibilityThreshold
        )

    // Tactile slight overshoot on press release & primary FAB pops
    fun <T> bouncySpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = 0.68f,
            stiffness = 460f,
            visibilityThreshold = visibilityThreshold
        )

    // Specialized common specs to avoid repetitive allocations
    val OffsetSmooth: FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.90f,
        stiffness = 380f
    )
    val FloatSmooth: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.88f,
        stiffness = 360f
    )
    val FloatSnappy: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.82f,
        stiffness = 520f
    )
    val FloatBouncy: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.68f,
        stiffness = 460f
    )
    val DpSnappy: FiniteAnimationSpec<Dp> = spring(
        dampingRatio = 0.82f,
        stiffness = 520f
    )
    val DpSmooth: FiniteAnimationSpec<Dp> = spring(
        dampingRatio = 0.88f,
        stiffness = 360f
    )

    // Duration constants for iOS-style tween transitions
    const val NavPushDurationMs = 380
    const val NavPopDurationMs = 340
    const val TabFadeDurationMs = 240
}
