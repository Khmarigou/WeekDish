package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass

/**
 * Maximum content widths on large screens (Material 3 adaptive guidance): text and forms stay
 * readable instead of stretching across a tablet.
 */
object ContentWidth {
    /** Forms and reading screens: recipe form and detail, settings, about. */
    val Form: Dp = 640.dp

    /** Lists: planner, shopping list, pantry. */
    val List: Dp = 840.dp
}

/** Centres the content and caps its width; no effect when the screen is narrower than [max]. */
fun Modifier.centeredMaxWidth(max: Dp): Modifier =
    this
        .wrapContentWidth(Alignment.CenterHorizontally)
        .widthIn(max = max)

/** From the "medium" width class (600 dp: tablets, unfolded foldables, wide split screens). */
@Composable
fun isWideWindow(): Boolean =
    currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/** From the "expanded" width class (840 dp: tablets in landscape), where two panes fit side by side. */
@Composable
fun isExpandedWindow(): Boolean =
    currentWindowAdaptiveInfoV2().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND)
