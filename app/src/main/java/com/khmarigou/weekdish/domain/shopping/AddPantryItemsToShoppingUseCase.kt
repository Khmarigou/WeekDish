package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.ingredientMatchKey
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** How many products were put on the list, and how many were already there. */
data class AddedToShoppingResult(val added: Int, val alreadyListed: Int)

/**
 * Puts products back on a week's shopping list, without quantity. A product still to buy among the manual
 * items is not added twice; a line computed from the planned meals does not count, since it only covers
 * what the recipes need beyond the stock.
 */
class AddPantryItemsToShoppingUseCase(private val shoppingRepository: ShoppingRepository) {

    suspend operator fun invoke(weekStart: LocalDate, items: List<PantryItem>): AddedToShoppingResult {
        val listed = shoppingRepository.observeManualItems(weekStart).first()
            .filterNot { it.checked }
            .mapTo(HashSet()) { ingredientMatchKey(it.name) }
        // The same product can be stored twice, with different expiry dates.
        val products = items.distinctBy { ingredientMatchKey(it.ingredient.name) }
        val missing = products.filterNot { ingredientMatchKey(it.ingredient.name) in listed }
        for (item in missing) {
            shoppingRepository.addManualItem(
                weekStart = weekStart,
                name = item.ingredient.name,
                quantity = null,
                unit = MeasurementUnit.NONE
            )
        }
        return AddedToShoppingResult(added = missing.size, alreadyListed = products.size - missing.size)
    }
}
