package com.khmarigou.weekdish.feature.shopping

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.EmptyTabContent

@Composable
fun ShoppingScreen(modifier: Modifier = Modifier) {
    ShoppingScreenContent(modifier = modifier)
}

@Composable
fun ShoppingScreenContent(modifier: Modifier = Modifier) {
    EmptyTabContent(
        icon = Icons.Outlined.ShoppingCart,
        title = stringResource(R.string.shopping_empty_title),
        subtitle = stringResource(R.string.shopping_empty_subtitle),
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun ShoppingScreenPreview() {
    WeekDishTheme {
        ShoppingScreenContent()
    }
}
