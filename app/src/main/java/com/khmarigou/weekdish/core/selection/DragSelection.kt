package com.khmarigou.weekdish.core.selection

import kotlin.math.max
import kotlin.math.min

/** An item on screen and its bounds, in the coordinates of the list. */
data class SelectableBounds(
    val id: Long,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun contains(x: Float, y: Float): Boolean = x in left..right && y in top..bottom

    fun squaredDistanceTo(x: Float, y: Float): Float {
        val dx = max(0f, max(left - x, x - right))
        val dy = max(0f, max(top - y, y - bottom))
        return dx * dx + dy * dy
    }
}

/** Rules of the "long press then drag" selection of a photo gallery. */
object DragSelection {

    /**
     * What was selected before the gesture, plus every item from [anchorId] to [currentId] in the order
     * shown. Computed from [initial] each time, so dragging back unselects what the drag had added.
     */
    fun select(orderedIds: List<Long>, anchorId: Long, currentId: Long, initial: Set<Long>): Set<Long> {
        val anchor = orderedIds.indexOf(anchorId)
        val current = orderedIds.indexOf(currentId)
        if (anchor < 0 || current < 0) return initial
        return initial + orderedIds.subList(min(anchor, current), max(anchor, current) + 1)
    }

    /**
     * Scroll speed while the finger is near an edge of the list, from -1 (up) to 1 (down): the closer to
     * the edge, the faster. 0 away from the edges.
     */
    fun autoScrollFraction(y: Float, height: Float, edge: Float): Float = when {
        edge <= 0f -> 0f
        y < edge -> -((edge - y) / edge).coerceAtMost(1f)
        y > height - edge -> ((y - (height - edge)) / edge).coerceAtMost(1f)
        else -> 0f
    }
}
