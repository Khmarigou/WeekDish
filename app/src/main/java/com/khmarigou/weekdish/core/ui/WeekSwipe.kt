package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

/** How far the content travels when a week leaves or arrives, as a fraction of its width. */
private const val TRAVEL_FRACTION = 0.25f

/** The content follows the finger at half its speed, to feel attached but resistant. */
private const val DRAG_RESISTANCE = 0.5f

/** Leaving and arriving follow each other after a swipe: both are short so that the change feels immediate. */
private const val SLIDE_OUT_MILLIS = 80
private const val SLIDE_IN_MILLIS = 120

/**
 * Swipe right for the previous week, left for the next one. The content follows the finger, then
 * slides out and the new week slides in from the opposite side. A week changed by other means (the
 * toolbar arrows) slides in the same way, so the direction always matches the calendar.
 */
@Composable
fun Modifier.weekSwipe(
    weekStart: LocalDate,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit
): Modifier {
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(0) }
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val currentOnPrevious by rememberUpdatedState(onPreviousWeek)
    val currentOnNext by rememberUpdatedState(onNextWeek)
    val previousWeek = remember { WeekHolder(weekStart) }

    LaunchedEffect(weekStart) {
        val old = previousWeek.value
        previousWeek.value = weekStart
        if (old == weekStart) return@LaunchedEffect
        val travel = width * TRAVEL_FRACTION
        // The next week arrives from the right, the previous one from the left.
        offset.snapTo(if (weekStart.isAfter(old)) travel else -travel)
        offset.animateTo(0f, tween(SLIDE_IN_MILLIS, easing = LinearOutSlowInEasing))
    }

    var dragged by remember { mutableFloatStateOf(0f) }
    val flingVelocity = with(LocalDensity.current) { 600.dp.toPx() }
    val dragState = rememberDraggableState { delta -> dragged += delta }
    return this
        .onSizeChanged { width = it.width }
        .draggable(
            state = dragState,
            orientation = Orientation.Horizontal,
            onDragStopped = { velocity ->
                val distance = dragged
                // Hand the finger position over to the animation without a jump.
                offset.snapTo(offset.value + distance * DRAG_RESISTANCE)
                dragged = 0f
                val travel = width * TRAVEL_FRACTION
                when {
                    distance > threshold || (distance > 0f && velocity > flingVelocity) -> {
                        offset.slideOut(travel)
                        currentOnPrevious()
                    }
                    distance < -threshold || (distance < 0f && velocity < -flingVelocity) -> {
                        offset.slideOut(-travel)
                        currentOnNext()
                    }
                    else -> offset.animateTo(0f)
                }
            }
        )
        .graphicsLayer {
            val position = offset.value + dragged * DRAG_RESISTANCE
            translationX = position
            val travel = width * TRAVEL_FRACTION
            alpha = if (travel > 0f) (1f - abs(position) / travel).coerceIn(0f, 1f) else 1f
        }
}

/** Finishes the exit started by the finger, without waiting when the content is already out of sight. */
private suspend fun Animatable<Float, AnimationVector1D>.slideOut(target: Float) {
    val remaining = if (target == 0f) 0f else 1f - value / target
    if (remaining <= 0f) return
    val millis = (SLIDE_OUT_MILLIS * remaining).roundToInt().coerceAtMost(SLIDE_OUT_MILLIS)
    animateTo(target, tween(millis, easing = FastOutLinearInEasing))
}

private class WeekHolder(var value: LocalDate)
