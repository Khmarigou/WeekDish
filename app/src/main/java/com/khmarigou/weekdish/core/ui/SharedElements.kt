package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/** Set by the app root; null in previews and isolated UI tests, where shared transitions are skipped. */
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

/** The navigation destination's animation scope, provided around screens that share elements. */
val LocalNavAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Container transform between a recipe thumbnail and the detail header image (M3 "hero" moment).
 * Both sides use the same key, so the image grows from the card into the detail screen and back.
 * Must come before size modifiers in the chain: it drives the size during the transition, and a
 * size fixed upstream would make the image jump instead of growing.
 */
@Composable
fun Modifier.recipeImageSharedBounds(recipeId: Long, shape: Shape): Modifier {
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalNavAnimatedVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@recipeImageSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "recipe-image-$recipeId"),
            animatedVisibilityScope = visibilityScope,
            clipInOverlayDuringTransition = OverlayClip(shape)
        )
    }
}
