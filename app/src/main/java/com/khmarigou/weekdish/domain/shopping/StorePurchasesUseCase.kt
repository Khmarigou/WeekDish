package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.repository.PantryRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import java.time.LocalDate

/** A checked shopping line to move into the pantry. Exactly one of [checkKey] / [manualItemId] is set. */
data class PurchasedItem(
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val checkKey: String? = null,
    val manualItemId: Long? = null
)

/**
 * Adds bought items to the pantry (merging with existing stock), then clears them from the list:
 * computed lines lose their check mark — they disappear on their own since the stock now covers them —
 * and manual items are deleted.
 */
class StorePurchasesUseCase(
    private val pantryRepository: PantryRepository,
    private val shoppingRepository: ShoppingRepository
) {
    suspend operator fun invoke(weekStart: LocalDate, items: List<PurchasedItem>) {
        for (item in items) {
            pantryRepository.addItem(
                PantryItem(
                    ingredient = Ingredient(name = item.name, defaultUnit = item.unit),
                    quantity = item.quantity,
                    unit = item.unit
                )
            )
            item.checkKey?.let { shoppingRepository.setChecked(weekStart, it, checked = false) }
            item.manualItemId?.let { shoppingRepository.deleteManualItem(it) }
        }
    }
}
