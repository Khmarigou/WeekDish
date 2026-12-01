package com.khmarigou.weekdish.core.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.khmarigou.weekdish.R

/**
 * The app's launcher icon as the home screen shows it: background, foreground and the device's icon
 * shape. It is read from `R.mipmap.ic_launcher`, so a new logo appears here with no code change.
 * painterResource cannot draw adaptive icons, hence the conversion to a bitmap.
 */
@Composable
fun AppLauncherIcon(size: Dp, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val resources = LocalResources.current
    val theme = LocalContext.current.theme
    val sizePx = with(LocalDensity.current) { size.roundToPx() }
    val icon = remember(resources, theme, sizePx) {
        ResourcesCompat.getDrawable(resources, R.mipmap.ic_launcher, theme)
            ?.toBitmap(sizePx, sizePx)
            ?.asImageBitmap()
    }
    if (icon != null) {
        Image(bitmap = icon, contentDescription = contentDescription, modifier = modifier.size(size))
    }
}

@Preview
@Composable
private fun AppLauncherIconPreview() {
    AppLauncherIcon(size = 96.dp)
}
