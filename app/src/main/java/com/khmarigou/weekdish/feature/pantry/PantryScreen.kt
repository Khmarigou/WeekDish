package com.khmarigou.weekdish.feature.pantry

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent

@Composable
fun PantryScreen(modifier: Modifier = Modifier) {
    PantryScreenContent(modifier = modifier)
}

@Composable
fun PantryScreenContent(modifier: Modifier = Modifier) {
    EmptyTabContent(
        icon = Icons.Outlined.Kitchen,
        title = stringResource(R.string.pantry_empty_title),
        subtitle = stringResource(R.string.pantry_empty_subtitle),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun PantryScreenPreview() {
    WeekDishTheme {
        PantryScreenContent()
    }
}
