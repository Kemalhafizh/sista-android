@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.sultanagung1.sista.core.motion

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.sultanagung1.sista.core.designsystem.tokens.SulaoneMotionTokens

val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Modifier helper to seamlessly apply [SharedTransitionScope.sharedElement]
 * when both [LocalSharedTransitionScope] and [LocalNavAnimatedVisibilityScope] are active.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sulaoneSharedElement(
    key: Any,
    sharedTransitionScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    animatedVisibilityScope: AnimatedVisibilityScope? = LocalNavAnimatedVisibilityScope.current,
    zIndexInOverlay: Float = 0f
): Modifier {
    return if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            this@sulaoneSharedElement.sharedElement(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = animatedVisibilityScope,
                zIndexInOverlay = zIndexInOverlay
            )
        }
    } else {
        this
    }
}

/**
 * Modifier helper to seamlessly apply [SharedTransitionScope.sharedBounds]
 * for container transforms (e.g. Cards, Panels, Bento blocks).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sulaoneSharedBounds(
    key: Any,
    sharedTransitionScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    animatedVisibilityScope: AnimatedVisibilityScope? = LocalNavAnimatedVisibilityScope.current,
    zIndexInOverlay: Float = 0f
): Modifier {
    return if (sharedTransitionScope != null && animatedVisibilityScope != null) {
        with(sharedTransitionScope) {
            this@sulaoneSharedBounds.sharedBounds(
                sharedContentState = rememberSharedContentState(key = key),
                animatedVisibilityScope = animatedVisibilityScope,
                zIndexInOverlay = zIndexInOverlay
            )
        }
    } else {
        this
    }
}

object SulaoneNavTransitions {
    /**
     * iOS 27 Cupertino fluid push: incoming screen glides smoothly from the trailing edge
     * on a critically damped spring while the underlying screen recedes with 25% parallax depth.
     */
    val enterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeIn(
            initialAlpha = 0.2f,
            animationSpec = tween(durationMillis = 180, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val exitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            targetOffset = { fullSize -> fullSize / 4 },
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeOut(
            targetAlpha = 0.86f,
            animationSpec = tween(durationMillis = 260, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val popEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            initialOffset = { fullSize -> fullSize / 4 },
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeIn(
            initialAlpha = 0.86f,
            animationSpec = tween(durationMillis = 220, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val popExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeOut(
            targetAlpha = 0.2f,
            animationSpec = tween(durationMillis = 220, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    /**
     * Fluid iOS 27 crossfade + subtle scale settle for floating capsule tab switching.
     * Responsive without jarring horizontal slides.
     */
    val tabEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        fadeIn(
            animationSpec = tween(durationMillis = 210, easing = SulaoneMotionTokens.cupertinoEase),
        ) + scaleIn(
            initialScale = 0.985f,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        )
    }

    val tabExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        fadeOut(
            animationSpec = tween(durationMillis = 160, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    /**
     * Sub-page navigation entry transition with fluid iOS 27 spring parallax.
     */
    val subPageEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeIn(
            initialAlpha = 0.2f,
            animationSpec = tween(durationMillis = 180, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val subPageExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            targetOffset = { fullSize -> fullSize / 4 },
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeOut(
            targetAlpha = 0.86f,
            animationSpec = tween(durationMillis = 240, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    /**
     * Modal and Dialog entry with restrained iOS 27 spring scale and clean fade.
     */
    val modalEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        scaleIn(
            initialScale = 0.94f,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeIn(
            animationSpec = tween(durationMillis = 190, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val modalExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        scaleOut(
            targetScale = 0.95f,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeOut(
            animationSpec = tween(durationMillis = 160, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    /**
     * Predictive back & iOS swipe-back transition: top screen glides smoothly out while
     * the underlying screen restores from 25% parallax and subtle depth scale.
     */
    val predictiveBackPopEnterTransition: AnimatedContentTransitionScope<*>.() -> EnterTransition = {
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            initialOffset = { fullSize -> fullSize / 4 },
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + scaleIn(
            initialScale = 0.97f,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeIn(
            initialAlpha = 0.86f,
            animationSpec = tween(durationMillis = 220, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }

    val predictiveBackPopExitTransition: AnimatedContentTransitionScope<*>.() -> ExitTransition = {
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = SulaoneMotionTokens.springFluidOf(),
        ) + fadeOut(
            targetAlpha = 0.25f,
            animationSpec = tween(durationMillis = 210, easing = SulaoneMotionTokens.cupertinoEase),
        )
    }
}

enum class ButtonState { Pressed, Idle }

fun Modifier.springPressable(
    scaleDown: Float = 0.95f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    var buttonState by remember { mutableStateOf(ButtonState.Idle) }
    val scale by animateFloatAsState(
        targetValue = if (buttonState == ButtonState.Pressed) scaleDown else 1f,
        // sourced from SulaoneMotionTokens.springStandard - same
        // exact values this already used inline, now centralized. This is
        // the app's highest-traffic spring (every springPressable() call
        // site), so the values are deliberately left byte-for-byte
        // unchanged rather than "improved" here.
        animationSpec = SulaoneMotionTokens.springStandard,
        label = "spring_press_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(buttonState) {
            awaitPointerEventScope {
                buttonState = if (buttonState == ButtonState.Pressed) {
                    waitForUpOrCancellation()
                    ButtonState.Idle
                } else {
                    awaitFirstDown(false)
                    ButtonState.Pressed
                }
            }
        }
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
            } else Modifier
        )
}
