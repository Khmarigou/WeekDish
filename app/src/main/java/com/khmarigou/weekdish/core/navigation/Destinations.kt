package com.khmarigou.weekdish.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.khmarigou.weekdish.R
import kotlinx.serialization.Serializable
import kotlin.reflect.KClass

@Serializable
data object RecipesRoute

@Serializable
data class RecipeDetailRoute(
    val recipeId: Long,
    /** Servings to display initially, e.g. those of a planned meal; 0 uses the recipe's base servings. */
    val servings: Int = 0
)

@Serializable
data class RecipeEditRoute(
    val recipeId: Long = 0L,
    val fromImport: Boolean = false
)

@Serializable
data object PlannerRoute

@Serializable
data object ShoppingRoute

@Serializable
data object PantryRoute

@Serializable
data object SettingsRoute

@Serializable
data object AboutRoute

@Serializable
data object WhatsNewRoute

@Serializable
data class RecipeWebSearchRoute(val query: String)

enum class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    RECIPES(
        route = RecipesRoute,
        routeClass = RecipesRoute::class,
        labelRes = R.string.nav_recipes,
        selectedIcon = Icons.Rounded.RestaurantMenu,
        unselectedIcon = Icons.Outlined.RestaurantMenu
    ),
    PLANNER(
        route = PlannerRoute,
        routeClass = PlannerRoute::class,
        labelRes = R.string.nav_planner,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth
    ),
    SHOPPING(
        route = ShoppingRoute,
        routeClass = ShoppingRoute::class,
        labelRes = R.string.nav_shopping,
        selectedIcon = Icons.Rounded.ShoppingCart,
        unselectedIcon = Icons.Outlined.ShoppingCart
    ),
    PANTRY(
        route = PantryRoute,
        routeClass = PantryRoute::class,
        labelRes = R.string.nav_pantry,
        selectedIcon = Icons.Rounded.Kitchen,
        unselectedIcon = Icons.Outlined.Kitchen
    )
}
