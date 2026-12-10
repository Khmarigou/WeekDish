package com.khmarigou.weekdish.feature.recipes.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * Drag of a step card by its handle. The card follows the finger and the steps are reordered as soon as
 * its middle passes the middle of a neighbour; the cards pushed aside slide to their new place, and the
 * dropped card settles into its own.
 *
 * Positions are those of the cards in the steps column, as laid out: the moves happen in the ViewModel,
 * this state only draws the cards where the finger and the animations want them meanwhile.
 */
@Stable
internal class StepDragState(private val scope: CoroutineScope) {
    var placementSpec: AnimationSpec<Float> = spring()

    var draggedKey by mutableStateOf<Long?>(null)
        private set

    private var startTop = 0f
    private var distance by mutableFloatStateOf(0f)

    /** A move was asked: the next ones wait for the card to be laid out at its new place. */
    private var awaitingLayout = false
    private val tops = mutableStateMapOf<Long, Float>()
    private val heights = mutableMapOf<Long, Int>()
    private val shifts = mutableMapOf<Long, Animatable<Float, AnimationVector1D>>()

    fun onPlaced(key: Long, top: Float, height: Int) {
        heights[key] = height
        val previous = tops[key]
        if (previous == top) return
        tops[key] = top
        if (key == draggedKey) {
            awaitingLayout = false
        } else if (previous != null && draggedKey != null) {
            // Drawn where it was, then sliding to where it now is.
            val shift = shiftOf(key)
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                shift.snapTo(shift.value + previous - top)
                shift.animateTo(0f, placementSpec)
            }
        }
    }

    /** How far the card [key] is drawn from where it is laid out. */
    fun translationOf(key: Long): Float =
        if (key == draggedKey) startTop + distance - (tops[key] ?: startTop) else shiftOf(key).value

    fun start(key: Long) {
        val shift = shiftOf(key)
        startTop = (tops[key] ?: 0f) + shift.value
        distance = 0f
        awaitingLayout = false
        draggedKey = key
        scope.launch(start = CoroutineStart.UNDISPATCHED) { shift.snapTo(0f) }
    }

    /** Follows the finger; returns the index the card must move to, if it passed a neighbour. */
    fun dragBy(delta: Float, order: List<Long>): Int? {
        val key = draggedKey ?: return null
        distance += delta
        if (awaitingLayout) return null
        val index = order.indexOf(key)
        if (index < 0) return null
        val center = startTop + distance + (heights[key] ?: 0) / 2f
        val next = order.getOrNull(index + 1)?.let(::centerOf)
        val previous = order.getOrNull(index - 1)?.let(::centerOf)
        val target = when {
            next != null && center > next -> index + 1
            previous != null && center < previous -> index - 1
            else -> return null
        }
        awaitingLayout = true
        return target
    }

    fun end() {
        val key = draggedKey ?: return
        val offset = translationOf(key)
        val shift = shiftOf(key)
        draggedKey = null
        distance = 0f
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            shift.snapTo(offset)
            shift.animateTo(0f, placementSpec)
        }
    }

    private fun centerOf(key: Long): Float? = tops[key]?.let { it + (heights[key] ?: 0) / 2f }

    private fun shiftOf(key: Long) = shifts.getOrPut(key) { Animatable(0f) }
}
