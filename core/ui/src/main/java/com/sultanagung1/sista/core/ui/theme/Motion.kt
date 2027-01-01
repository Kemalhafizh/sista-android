package com.sultanagung1.sista.core.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Apple HIG / iOS 27 fluid motion primitives for :core:ui components.
 * Uses critically damped spring physics and UIKit's signature deceleration curve
 * so pills, segments, and press states glide smoothly without rubbery overshoot.
 */
object SistaMotion {
    val CupertinoEase = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun <T> fluidSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.90f,
        stiffness = 420f,
    )

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = 650f,
    )

    fun <T> colorTween(durationMillis: Int = 200) = tween<T>(
        durationMillis = durationMillis,
        easing = CupertinoEase,
    )
}
