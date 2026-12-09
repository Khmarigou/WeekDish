package com.khmarigou.weekdish.feature.recipes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.khmarigou.weekdish.R

/** How recipes leave the app from the share menu, in the order the menu lists them. */
enum class ShareFormat {
    /** A `.weekdish` file per recipe, another WeekDish can import. */
    WEEKDISH_FILE,

    /** A printable PDF, readable by anyone. */
    PDF,

    /** The PDF's text without the photo, sent as plain text rather than a file. */
    TEXT,

    /** The same PDF, written where the user picked on the device. */
    SAVE_PDF,

    /** The same PDF, handed to the system print screen instead of another app. */
    PRINT
}

/**
 * Share opens a choice: a file for another WeekDish, a PDF to send or save, plain text, or printing.
 * Used for one recipe on its page and for the recipes selected in the list.
 */
@Composable
fun RecipeShareMenuButton(
    enabled: Boolean,
    contentDescription: String,
    onShareClick: (ShareFormat) -> Unit,
    isPreparing: Boolean = false
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled && !isPreparing) {
            if (isPreparing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(imageVector = Icons.Outlined.Share, contentDescription = contentDescription)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(22.dp)
        ) {
            ShareFormat.entries.forEach { format ->
                DropdownMenuItem(
                    text = { Text(stringResource(format.labelRes)) },
                    leadingIcon = { Icon(imageVector = format.icon, contentDescription = null) },
                    onClick = {
                        expanded = false
                        onShareClick(format)
                    }
                )
            }
        }
    }
}

private val ShareFormat.labelRes: Int
    get() = when (this) {
        ShareFormat.WEEKDISH_FILE -> R.string.recipe_share_menu_weekdish_file
        ShareFormat.PDF -> R.string.recipe_share_menu_pdf
        ShareFormat.TEXT -> R.string.recipe_share_menu_text
        ShareFormat.SAVE_PDF -> R.string.recipe_share_menu_save_pdf
        ShareFormat.PRINT -> R.string.recipe_share_menu_print
    }

private val ShareFormat.icon: ImageVector
    get() = when (this) {
        ShareFormat.WEEKDISH_FILE -> Icons.Outlined.RestaurantMenu
        ShareFormat.PDF -> Icons.Outlined.PictureAsPdf
        ShareFormat.TEXT -> Icons.AutoMirrored.Outlined.Notes
        ShareFormat.SAVE_PDF -> Icons.Outlined.FileDownload
        ShareFormat.PRINT -> Icons.Outlined.Print
    }
