package com.khmarigou.weekdish.core.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute

/**
 * Material 3 screen transitions (m3.material.io/styles/motion/transitions):
 * - top level (navigation bar): fade through, no spatial link between unrelated tabs;
 * - recipe card to detail: the shared image does a container transform, the screens only fade;
 * - every other navigation: forward and backward along the X axis.
 * The back gesture (predictive back) plays the same pop transitions, driven by the swipe.
 * Fades are sequenced (out, then in) to avoid messy cross-faded frames.
 * Compose follows the system "remove animations" setting, which turns these into instant cuts.
 */
internal object NavTransitions {
    private const val DURATION = 300
    private const val FADE_OUT = 90
    private const val FADE_IN = DURATION - FADE_OUT
    private const val SLIDE_FRACTION = 0.08f
    private const val FADE_THROUGH_SCALE = 0.92f

    private val emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    private val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
    private val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    private val fadeOutQuick = fadeOut(tween(FADE_OUT, easing = emphasizedAccelerate))
    private val fadeInDelayed = fadeIn(tween(FADE_IN, delayMillis = FADE_OUT, easing = emphasizedDecelerate))

    private fun NavDestination.isTopLevel(): Boolean =
        TopLevelDestination.entries.any { hasRoute(it.routeClass) }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.kind(): Kind {
        val from = initialState.destination
        val to = targetState.destination
        return when {
            from.isTopLevel() && to.isTopLevel() -> Kind.TOP_LEVEL
            (from.hasRoute(RecipesRoute::class) && to.hasRoute(RecipeDetailRoute::class)) ||
                (from.hasRoute(RecipeDetailRoute::class) && to.hasRoute(RecipesRoute::class)) -> Kind.CONTAINER
            else -> Kind.AXIS
        }
    }

    private enum class Kind { TOP_LEVEL, CONTAINER, AXIS }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition = when (kind()) {
        Kind.TOP_LEVEL -> fadeInDelayed + scaleIn(tween(FADE_IN, delayMillis = FADE_OUT, easing = emphasizedDecelerate), FADE_THROUGH_SCALE)
        Kind.CONTAINER -> fadeInDelayed
        Kind.AXIS -> fadeInDelayed + slideInHorizontally(tween(DURATION, easing = emphasized)) { (it * SLIDE_FRACTION).toInt() }
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition = when (kind()) {
        Kind.TOP_LEVEL -> fadeOutQuick
        Kind.CONTAINER -> fadeOutQuick
        Kind.AXIS -> fadeOutQuick + slideOutHorizontally(tween(DURATION, easing = emphasized)) { -(it * SLIDE_FRACTION).toInt() }
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition = when (kind()) {
        Kind.AXIS -> fadeInDelayed + slideInHorizontally(tween(DURATION, easing = emphasized)) { -(it * SLIDE_FRACTION).toInt() }
        else -> enter()
    }

    fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition = when (kind()) {
        Kind.AXIS -> fadeOutQuick + slideOutHorizontally(tween(DURATION, easing = emphasized)) { (it * SLIDE_FRACTION).toInt() }
        else -> exit()
    }
}
