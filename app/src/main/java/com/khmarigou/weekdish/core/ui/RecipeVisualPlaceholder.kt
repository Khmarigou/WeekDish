package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.math.absoluteValue

/**
 * Displays a themed visual placeholder and overlays the recipe's remote image when available.
 */
@Composable
fun RecipeVisualBackground(
    seed: Long,
    modifier: Modifier = Modifier,
    imageUri: String? = null,
    contentDescription: String? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val palettes = listOf(
        colorScheme.primaryContainer to colorScheme.tertiaryContainer,
        colorScheme.secondaryContainer to colorScheme.primaryContainer,
        colorScheme.tertiaryContainer to colorScheme.secondaryContainer
    )
    val (startColor, endColor) = palettes[(seed.absoluteValue % palettes.size).toInt()]

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(startColor, endColor)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.RestaurantMenu,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
        )
        if (!imageUri.isNullOrBlank()) {
            AsyncImage(
                model = imageUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

fun recipeTitleScrimBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.28f),
        Color.Black.copy(alpha = 0.78f)
    )
)
