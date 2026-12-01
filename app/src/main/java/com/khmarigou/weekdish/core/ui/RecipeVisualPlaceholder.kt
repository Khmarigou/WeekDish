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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlin.math.absoluteValue

/**
 * Recipe visual: the remote image when there is one, faded in once loaded. A pulsing skeleton holds its
 * place while it loads, and the themed placeholder (gradient and icon) covers recipes without an image
 * or whose image fails to load.
 */
@Composable
fun RecipeVisualBackground(
    seed: Long,
    modifier: Modifier = Modifier,
    imageUri: String? = null,
    contentDescription: String? = null
) {
    val hasImage = !imageUri.isNullOrBlank()
    var imageState by remember(imageUri) {
        mutableStateOf(if (hasImage) ImageLoadState.LOADING else ImageLoadState.FAILED)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (imageState) {
            ImageLoadState.LOADING -> SkeletonBlock(modifier = Modifier.fillMaxSize(), shape = RectangleShape)
            ImageLoadState.FAILED -> ThemedPlaceholder(seed)
            ImageLoadState.LOADED -> Unit
        }
        if (hasImage) {
            AsyncImage(
                model = ImageRequest.Builder(LocalPlatformContext.current)
                    .data(imageUri)
                    .crossfade(IMAGE_CROSSFADE_MILLIS)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = { imageState = ImageLoadState.LOADED },
                onError = { imageState = ImageLoadState.FAILED },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private enum class ImageLoadState { LOADING, LOADED, FAILED }

private const val IMAGE_CROSSFADE_MILLIS = 220

@Composable
private fun ThemedPlaceholder(seed: Long) {
    val colorScheme = MaterialTheme.colorScheme
    val palettes = listOf(
        colorScheme.primaryContainer to colorScheme.tertiaryContainer,
        colorScheme.secondaryContainer to colorScheme.primaryContainer,
        colorScheme.tertiaryContainer to colorScheme.secondaryContainer
    )
    val (startColor, endColor) = palettes[(seed.absoluteValue % palettes.size).toInt()]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(colors = listOf(startColor, endColor))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.RestaurantMenu,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
        )
    }
}

fun recipeTitleScrimBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color.Transparent,
        Color.Black.copy(alpha = 0.28f),
        Color.Black.copy(alpha = 0.78f)
    )
)
