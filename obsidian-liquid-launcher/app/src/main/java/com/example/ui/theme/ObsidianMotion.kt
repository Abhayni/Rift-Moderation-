package com.example.ui.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.example.core.model.AnimationStudioConfig
import com.example.core.model.AnimationStyle
import com.example.core.model.EasingOption
import com.example.core.model.PerformanceProfile
import com.example.core.model.RefreshRateConfig
import kotlin.math.roundToInt

/**
 * Unified reusable animation engine driving transitions, panels, sheets, folders,
 * Dynamic Island capsule morphing, and icon/widget spring physics.
 */
object ObsidianMotion {

    enum class PanelDirection {
        FORWARD,
        BACK
    }

    fun withSpeedMultiplier(
        anim: AnimationStudioConfig,
        speedMultiplier: Float
    ): AnimationStudioConfig = anim.copy(
        speedMultiplier = anim.speedMultiplier * speedMultiplier.coerceIn(0.4f, 2.0f)
    )

    fun effectiveDurationMs(
        anim: AnimationStudioConfig,
        refresh: RefreshRateConfig = RefreshRateConfig()
    ): Int {
        if (!anim.globalAnimationsEnabled) return 1
        val profileFactor = when (refresh.performanceProfile) {
            PerformanceProfile.PERFORMANCE -> 0.85f
            PerformanceProfile.SMOOTH -> 1.0f
            PerformanceProfile.BATTERY_FRIENDLY -> 0.92f
            PerformanceProfile.LOW_POWER -> 0.72f
        }
        val base = (anim.durationMs / anim.speedMultiplier.coerceIn(0.4f, 2.0f)) * profileFactor
        return base.roundToInt().coerceIn(75, 850)
    }

    fun easing(anim: AnimationStudioConfig): Easing = when (anim.style) {
        AnimationStyle.NATURAL -> FastOutSlowInEasing
        AnimationStyle.MINIMAL -> LinearEasing
        else -> when (anim.easing) {
            EasingOption.LINEAR -> LinearEasing
            EasingOption.FAST_OUT_SLOW_IN, EasingOption.EMPHASIZED, EasingOption.SPRING_BOUNCE -> FastOutSlowInEasing
        }
    }

    fun floatSpec(
        anim: AnimationStudioConfig,
        refresh: RefreshRateConfig = RefreshRateConfig()
    ): FiniteAnimationSpec<Float> {
        if (!anim.globalAnimationsEnabled) return tween(1)
        return when (anim.style) {
            AnimationStyle.SPRING, AnimationStyle.LIQUID -> spring(
                dampingRatio = anim.springDamping.coerceIn(0.42f, 1.0f),
                stiffness = anim.springStiffness.coerceIn(180f, 950f)
            )
            AnimationStyle.NATURAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            else -> {
                if (anim.easing == EasingOption.SPRING_BOUNCE) {
                    spring(
                        dampingRatio = anim.springDamping.coerceIn(0.42f, 1.0f),
                        stiffness = anim.springStiffness.coerceIn(180f, 950f)
                    )
                } else {
                    tween(effectiveDurationMs(anim, refresh), easing = easing(anim))
                }
            }
        }
    }

    fun dpSpec(
        anim: AnimationStudioConfig,
        refresh: RefreshRateConfig = RefreshRateConfig()
    ): FiniteAnimationSpec<androidx.compose.ui.unit.Dp> {
        if (!anim.globalAnimationsEnabled) return tween(1)
        return when (anim.style) {
            AnimationStyle.SPRING, AnimationStyle.LIQUID -> spring(
                dampingRatio = anim.springDamping.coerceIn(0.42f, 1.0f),
                stiffness = anim.springStiffness.coerceIn(180f, 950f)
            )
            AnimationStyle.NATURAL -> spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
            else -> {
                if (anim.easing == EasingOption.SPRING_BOUNCE) {
                    spring(
                        dampingRatio = anim.springDamping.coerceIn(0.42f, 1.0f),
                        stiffness = anim.springStiffness.coerceIn(180f, 950f)
                    )
                } else {
                    tween(effectiveDurationMs(anim, refresh), easing = easing(anim))
                }
            }
        }
    }

    fun panelEnter(
        anim: AnimationStudioConfig,
        refresh: RefreshRateConfig,
        enabled: Boolean = anim.panelOpenEnabled,
        direction: PanelDirection = PanelDirection.FORWARD
    ): EnterTransition {
        if (!enabled) return EnterTransition.None
        val dur = effectiveDurationMs(anim, refresh)
        val ease = easing(anim)
        val fade = if (anim.fadeEnabled) fadeIn(tween(dur, easing = ease)) else fadeIn(tween(1))
        val scale = scaleIn(
            initialScale = if (anim.globalAnimationsEnabled) anim.scaleAmount.coerceIn(0.84f, 1.0f) else 1f,
            animationSpec = tween(dur, easing = ease)
        )
        return if (anim.slideEnabled && anim.globalAnimationsEnabled) {
            val directionSign = if (direction == PanelDirection.FORWARD) 1 else -1
            fade + scale + slideInVertically(tween(dur, easing = ease)) { directionSign * it / 10 }
        } else {
            fade + scale
        }
    }

    fun panelExit(
        anim: AnimationStudioConfig,
        refresh: RefreshRateConfig,
        enabled: Boolean = anim.panelCloseEnabled,
        direction: PanelDirection = PanelDirection.FORWARD
    ): ExitTransition {
        if (!enabled) return ExitTransition.None
        val dur = effectiveDurationMs(anim, refresh)
        val ease = easing(anim)
        val fade = if (anim.fadeEnabled) fadeOut(tween(dur, easing = ease)) else fadeOut(tween(1))
        val scale = scaleOut(
            targetScale = if (anim.globalAnimationsEnabled) anim.scaleAmount.coerceIn(0.88f, 1.0f) else 1f,
            animationSpec = tween(dur, easing = ease)
        )
        return if (anim.slideEnabled && anim.globalAnimationsEnabled) {
            val directionSign = if (direction == PanelDirection.FORWARD) -1 else 1
            fade + scale + slideOutVertically(tween(dur, easing = ease)) { directionSign * it / 10 }
        } else {
            fade + scale
        }
    }
}
