package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset

/**
 * Animation specs for list items appearing, disappearing or moving (filters, searches, check marks),
 * taken from the theme's expressive motion scheme so every list moves the same way.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ListMotion {
    /** Fade of items entering or leaving the list. */
    @Composable
    fun fade(): FiniteAnimationSpec<Float> = MaterialTheme.motionScheme.defaultEffectsSpec()

    /** Movement of items that change position. */
    @Composable
    fun placement(): FiniteAnimationSpec<IntOffset> = MaterialTheme.motionScheme.defaultSpatialSpec()

    /**
     * Swap of a whole content block (list / empty state, filled / free slot): the old content fades
     * out quickly before the new one fades in, avoiding cross-faded frames (M3 "clean fades").
     */
    val sequencedFade: ContentTransform
        get() = fadeIn(tween(durationMillis = 210, delayMillis = 90)) togetherWith fadeOut(tween(durationMillis = 90))
}
