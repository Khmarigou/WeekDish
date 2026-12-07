package com.khmarigou.weekdish.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp

/**
 * Chips wrapped over at most [collapsedLines] lines, unless [expanded]. The last line always ends with
 * [trailing], preceded by [toggle] when some chips do not fit. Each of [toggle] and [trailing] is a single chip.
 */
@Composable
fun CollapsibleChipRow(
    expanded: Boolean,
    toggle: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    collapsedLines: Int = 2,
    horizontalSpacing: Dp = 8.dp,
    chips: @Composable () -> Unit
) {
    Layout(contents = listOf(chips, toggle, trailing), modifier = modifier) { (chipItems, toggleItems, trailingItems), constraints ->
        val itemConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val chipPlaceables = chipItems.map { it.measure(itemConstraints) }
        val togglePlaceable = toggleItems.single().measure(itemConstraints)
        val trailingPlaceable = trailingItems.single().measure(itemConstraints)
        val spacing = horizontalSpacing.roundToPx()

        val fitting = visibleChipCount(
            chipWidths = chipPlaceables.map { it.width },
            toggleWidth = togglePlaceable.width,
            trailingWidth = trailingPlaceable.width,
            maxWidth = constraints.maxWidth,
            spacing = spacing,
            maxLines = collapsedLines
        )
        // Chips left out are never placed: neither drawn nor reachable by TalkBack.
        val placedChips = if (expanded) chipPlaceables else chipPlaceables.take(fitting)
        val actions = if (fitting < chipPlaceables.size) listOf(togglePlaceable, trailingPlaceable) else listOf(trailingPlaceable)
        // The toggle and the trailing chip wrap together, as one block.
        val blocks: List<List<Placeable>> = placedChips.map { listOf(it) } + listOf(actions)
        val blockWidths = blocks.map { block -> block.sumOf { it.width } + spacing * (block.size - 1) }
        val lines = wrapLines(blockWidths, constraints.maxWidth, spacing).map { line -> line.flatMap(blocks::get) }
        val lineHeights = lines.map { line -> line.maxOf { it.height } }
        val width = lines.maxOf { line -> line.sumOf { it.width } + spacing * (line.size - 1) }

        layout(constraints.constrainWidth(width), constraints.constrainHeight(lineHeights.sum())) {
            var y = 0
            lines.forEachIndexed { index, line ->
                var x = 0
                line.forEach { item ->
                    item.placeRelative(x, y + (lineHeights[index] - item.height) / 2)
                    x += item.width + spacing
                }
                y += lineHeights[index]
            }
        }
    }
}

/** How many chips fit in [maxLines], keeping room for the trailing chip, and for the toggle if any chip is left out. */
internal fun visibleChipCount(
    chipWidths: List<Int>,
    toggleWidth: Int,
    trailingWidth: Int,
    maxWidth: Int,
    spacing: Int,
    maxLines: Int
): Int {
    fun fits(widths: List<Int>) = wrapLines(widths, maxWidth, spacing).size <= maxLines
    if (fits(chipWidths + trailingWidth)) return chipWidths.size
    val actionsWidth = toggleWidth + spacing + trailingWidth
    return (chipWidths.size - 1 downTo 1).firstOrNull { fits(chipWidths.take(it) + actionsWidth) } ?: 0
}

/** Indices of the items on each line. */
internal fun wrapLines(widths: List<Int>, maxWidth: Int, spacing: Int): List<List<Int>> {
    val lines = mutableListOf<MutableList<Int>>()
    var lineWidth = 0
    widths.forEachIndexed { index, width ->
        val current = lines.lastOrNull()
        if (current != null && lineWidth + spacing + width <= maxWidth) {
            current += index
            lineWidth += spacing + width
        } else {
            lines += mutableListOf(index)
            lineWidth = width
        }
    }
    return lines
}
