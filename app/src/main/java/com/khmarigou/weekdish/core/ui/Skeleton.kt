package com.khmarigou.weekdish.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.core.theme.WeekDishTheme

/** Test tag of every skeleton placeholder, to check loading states in UI tests. */
const val SKELETON_TAG = "skeleton"

private const val PULSE_MILLIS = 900
private const val PULSE_MIN_ALPHA = 0.45f

/**
 * Placeholder block with the subtle pulse M3 recommends for loading states: it keeps the layout stable
 * so content fades in at its final place instead of popping in and shifting.
 */
@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp)
) {
    val pulse = rememberInfiniteTransition(label = "skeletonPulse")
    val alpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = PULSE_MIN_ALPHA,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS, easing = LinearEasing), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    Box(
        modifier = modifier
            .testTag(SKELETON_TAG)
            .graphicsLayer { this.alpha = alpha }
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    )
}

/** One line of text placeholder. */
@Composable
fun SkeletonLine(width: Dp, modifier: Modifier = Modifier, height: Dp = 14.dp) {
    SkeletonBlock(modifier = modifier.width(width).height(height), shape = RoundedCornerShape(7.dp))
}

/** Minimum width of a recipe card: two columns on any phone, more on tablets. */
val RecipeGridMinCardWidth = 136.dp
private val RecipeGridSpacing = 12.dp
private val RecipeGridSidePadding = 16.dp

/** Number of columns [GridCells.Adaptive] gives for [RecipeGridMinCardWidth] in [width]. */
fun recipeGridColumns(width: Dp): Int {
    val available = width - RecipeGridSidePadding * 2 + RecipeGridSpacing
    return (available / (RecipeGridMinCardWidth + RecipeGridSpacing)).toInt().coerceAtLeast(1)
}

/** Grid of recipe cards with as many columns as the real recipe grid. */
@Composable
fun RecipeGridSkeleton(modifier: Modifier = Modifier, rows: Int = 3) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = recipeGridColumns(maxWidth)
        Column(
            modifier = Modifier.padding(start = RecipeGridSidePadding, end = RecipeGridSidePadding, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(RecipeGridSpacing)
        ) {
            repeat(rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(RecipeGridSpacing)) {
                    repeat(columns) {
                        SkeletonBlock(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.82f),
                            shape = RoundedCornerShape(24.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Rows of a list: optional leading block (image or check box), a line of text and an optional trailing
 * value, matching the recipe list, pantry and shopping rows.
 */
@Composable
fun ListSkeleton(
    modifier: Modifier = Modifier,
    rows: Int = 8,
    leadingSize: Dp = 0.dp,
    leadingShape: Shape = CircleShape,
    showTrailing: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val lineWidths = listOf(180.dp, 140.dp, 210.dp, 120.dp, 170.dp, 150.dp)
        repeat(rows) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingSize > 0.dp) {
                    SkeletonBlock(modifier = Modifier.size(leadingSize), shape = leadingShape)
                    Spacer(modifier = Modifier.width(14.dp))
                }
                SkeletonLine(width = lineWidths[index % lineWidths.size])
                if (showTrailing) {
                    Spacer(modifier = Modifier.weight(1f))
                    SkeletonLine(width = 48.dp)
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SkeletonPreview() {
    WeekDishTheme {
        Column {
            RecipeGridSkeleton(modifier = Modifier.height(320.dp), rows = 1)
            ListSkeleton(rows = 3, leadingSize = 48.dp)
        }
    }
}
