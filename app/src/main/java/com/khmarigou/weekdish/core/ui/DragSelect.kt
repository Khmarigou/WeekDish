package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.core.selection.DragSelection
import com.khmarigou.weekdish.core.selection.SelectableBounds
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged

/** Gesture in progress on a list whose items are keyed by their Long id; see [dragSelect]. */
@Stable
class DragSelectState internal constructor(
    private val scrollableState: ScrollableState,
    private val haptics: HapticFeedback,
    private val maxScrollSpeed: Float,
    private val visibleItems: () -> List<SelectableBounds>
) {
    internal var orderedIds: List<Long> = emptyList()
    internal var selectedIds: Set<Long> = emptySet()
    internal var onSelectionChange: (Set<Long>) -> Unit = {}

    private var anchorId = 0L
    private var currentId = 0L
    private var initialSelection: Set<Long> = emptySet()
    private var pointer = Offset.Zero
    private var scrollFraction by mutableFloatStateOf(0f)

    /** Selects the item under the finger; false when there is none. */
    internal fun start(position: Offset): Boolean {
        val item = visibleItems().firstOrNull { it.contains(position.x, position.y) } ?: return false
        anchorId = item.id
        currentId = item.id
        initialSelection = selectedIds
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        updateSelection()
        return true
    }

    internal fun dragTo(position: Offset, height: Float, edge: Float) {
        pointer = position
        scrollFraction = DragSelection.autoScrollFraction(position.y, height, edge)
        selectItemNearPointer()
    }

    internal fun stop() {
        scrollFraction = 0f
    }

    /** Keeps the list moving, and the selection growing, while the finger rests near an edge. */
    internal suspend fun autoScroll() {
        snapshotFlow { scrollFraction != 0f }.distinctUntilChanged().collectLatest { active ->
            if (!active) return@collectLatest
            var lastFrame = withFrameNanos { it }
            while (true) {
                val frame = withFrameNanos { it }
                val seconds = (frame - lastFrame) / 1_000_000_000f
                lastFrame = frame
                scrollableState.scrollBy(scrollFraction * maxScrollSpeed * seconds)
                selectItemNearPointer()
            }
        }
    }

    // The nearest one, so the gaps between items and the area past the last one still count.
    private fun selectItemNearPointer() {
        val item = visibleItems().minByOrNull { it.squaredDistanceTo(pointer.x, pointer.y) } ?: return
        if (item.id == currentId) return
        currentId = item.id
        updateSelection()
    }

    private fun updateSelection() {
        onSelectionChange(DragSelection.select(orderedIds, anchorId, currentId, initialSelection))
    }
}

@Composable
fun rememberDragSelectState(
    listState: LazyListState,
    orderedIds: List<Long>,
    selectedIds: Set<Long>,
    onSelectionChange: (Set<Long>) -> Unit
): DragSelectState = rememberDragSelectState(listState, orderedIds, selectedIds, onSelectionChange) {
    val info = listState.layoutInfo
    info.visibleItemsInfo.mapNotNull { item ->
        val id = item.key as? Long ?: return@mapNotNull null
        val top = (item.offset - info.viewportStartOffset).toFloat()
        SelectableBounds(id, left = 0f, top = top, right = info.viewportSize.width.toFloat(), bottom = top + item.size)
    }
}

/** @param startPadding start content padding of the grid, which its item offsets leave out. */
@Composable
fun rememberDragSelectState(
    gridState: LazyGridState,
    orderedIds: List<Long>,
    selectedIds: Set<Long>,
    onSelectionChange: (Set<Long>) -> Unit,
    startPadding: Dp
): DragSelectState {
    val startPx = with(LocalDensity.current) { startPadding.toPx() }
    return rememberDragSelectState(gridState, orderedIds, selectedIds, onSelectionChange) {
        val info = gridState.layoutInfo
        info.visibleItemsInfo.mapNotNull { item ->
            val id = item.key as? Long ?: return@mapNotNull null
            val left = item.offset.x + startPx
            val top = (item.offset.y - info.viewportStartOffset).toFloat()
            SelectableBounds(id, left = left, top = top, right = left + item.size.width, bottom = top + item.size.height)
        }
    }
}

@Composable
private fun rememberDragSelectState(
    scrollableState: ScrollableState,
    orderedIds: List<Long>,
    selectedIds: Set<Long>,
    onSelectionChange: (Set<Long>) -> Unit,
    visibleItems: () -> List<SelectableBounds>
): DragSelectState {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val state = remember(scrollableState, haptics, density) {
        DragSelectState(scrollableState, haptics, with(density) { MaxScrollSpeed.toPx() }, visibleItems)
    }
    SideEffect {
        state.orderedIds = orderedIds
        state.selectedIds = selectedIds
        state.onSelectionChange = onSelectionChange
    }
    LaunchedEffect(state) { state.autoScroll() }
    return state
}

/**
 * Long press an item to select it, then drag to select every item up to the finger, like in a photo gallery.
 * The list scrolls by itself near its edges. A drag without a long press scrolls as usual.
 *
 * Items must only handle taps: a long press handler of their own would take the gesture. Give them
 * [selectOnLongClick] instead, for accessibility services.
 */
fun Modifier.dragSelect(state: DragSelectState): Modifier = pointerInput(state) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val press = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
        if (!state.start(press.position)) return@awaitEachGesture
        try {
            var dragging = false
            while (true) {
                // Seen before the list and its items, which must neither scroll nor get a tap on release.
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) break
                dragging = dragging || (change.position - press.position).getDistance() > viewConfiguration.touchSlop
                if (dragging) state.dragTo(change.position, size.height.toFloat(), AutoScrollEdge.toPx())
            }
        } finally {
            state.stop()
        }
    }
}

/** The long press of an item in a [dragSelect] list, for TalkBack and other accessibility services. */
fun Modifier.selectOnLongClick(label: String, onSelect: () -> Unit): Modifier = semantics {
    onLongClick(label) {
        onSelect()
        true
    }
}

private val AutoScrollEdge = 72.dp

/** Per second, with the finger at the very edge. */
private val MaxScrollSpeed = 1_000.dp
