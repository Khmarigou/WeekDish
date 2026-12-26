package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.feature.shopping.FakeShoppingRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class AddPantryItemsToShoppingUseCaseTest {

    private val week = LocalDate.of(2026, 11, 30)
    private val shopping = FakeShoppingRepository()
    private val addToShopping = AddPantryItemsToShoppingUseCase(shopping)

    private fun product(id: Long, name: String, expiry: LocalDate? = null) = PantryItem(
        id = id,
        ingredient = Ingredient(name = name),
        quantity = 500.0,
        unit = MeasurementUnit.GRAM,
        expiryDate = expiry
    )

    private fun listed() = shopping.manualItems.value[week].orEmpty()

    @Test
    fun `products are added without quantity`() = runTest {
        val result = addToShopping(week, listOf(product(1L, "farine"), product(2L, "riz")))

        assertEquals(AddedToShoppingResult(added = 2, alreadyListed = 0), result)
        assertEquals(listOf("farine", "riz"), listed().map { it.name })
        listed().forEach { assertNull(it.quantity) }
    }

    @Test
    fun `a product still to buy is not added twice, singular or plural`() = runTest {
        shopping.addManualItem(week, "Tomate", 3.0, MeasurementUnit.PIECE)

        val result = addToShopping(week, listOf(product(1L, "tomates"), product(2L, "riz")))

        assertEquals(AddedToShoppingResult(added = 1, alreadyListed = 1), result)
        assertEquals(listOf("Tomate", "riz"), listed().map { it.name })
    }

    @Test
    fun `a checked item or one of another week does not prevent adding`() = runTest {
        shopping.addManualItem(week, "riz", null, MeasurementUnit.NONE)
        shopping.setManualItemChecked(listed().single().id, checked = true)
        shopping.addManualItem(week.plusWeeks(1), "farine", null, MeasurementUnit.NONE)

        val result = addToShopping(week, listOf(product(1L, "riz"), product(2L, "farine")))

        assertEquals(AddedToShoppingResult(added = 2, alreadyListed = 0), result)
    }

    @Test
    fun `a product stored with two expiry dates is added once`() = runTest {
        val result = addToShopping(
            week,
            listOf(product(1L, "lait", LocalDate.of(2026, 12, 5)), product(2L, "lait", LocalDate.of(2026, 12, 20)))
        )

        assertEquals(AddedToShoppingResult(added = 1, alreadyListed = 0), result)
        assertEquals(1, listed().size)
    }
}
