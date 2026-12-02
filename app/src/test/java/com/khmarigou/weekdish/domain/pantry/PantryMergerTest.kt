package com.khmarigou.weekdish.domain.pantry

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PantryMergerTest {

    private fun item(
        name: String,
        quantity: Double?,
        unit: MeasurementUnit,
        expiry: LocalDate? = null,
        id: Long = 0L
    ) = PantryItem(
        id = id,
        ingredient = Ingredient(name = name),
        quantity = quantity,
        unit = unit,
        expiryDate = expiry
    )

    @Test
    fun `singular and plural names are the same product`() {
        val lemons = item("citrons", 2.0, MeasurementUnit.PIECE, id = 3L)

        assertEquals(lemons, PantryMerger.findMergeTarget(listOf(lemons), item("Citron", 1.0, MeasurementUnit.PIECE)))
    }

    @Test
    fun `merges convertible mass into existing unit`() {
        val flour = item("Farine", 1.0, MeasurementUnit.KILOGRAM, id = 7L)
        val addition = item("farine", 200.0, MeasurementUnit.GRAM)

        val target = PantryMerger.findMergeTarget(listOf(flour), addition)
        assertEquals(flour, target)

        val merged = PantryMerger.merge(flour, addition)
        assertEquals(7L, merged.id)
        assertEquals(MeasurementUnit.KILOGRAM, merged.unit)
        assertEquals(1.2, merged.quantity)
    }

    @Test
    fun `matches names ignoring accents and case`() {
        val existing = item("Crème fraîche", 20.0, MeasurementUnit.CENTILITER)
        val addition = item("creme FRAICHE", 100.0, MeasurementUnit.MILLILITER)

        val merged = PantryMerger.merge(requireNotNull(PantryMerger.findMergeTarget(listOf(existing), addition)), addition)
        assertEquals(30.0, merged.quantity)
    }

    @Test
    fun `does not merge across unit families or countable units`() {
        val eggsByPiece = item("Oeufs", 6.0, MeasurementUnit.PIECE)
        assertNull(PantryMerger.findMergeTarget(listOf(eggsByPiece), item("Oeufs", 200.0, MeasurementUnit.GRAM)))

        val garlic = item("Ail", 2.0, MeasurementUnit.CLOVE)
        assertNull(PantryMerger.findMergeTarget(listOf(garlic), item("Ail", 1.0, MeasurementUnit.PIECE)))
    }

    @Test
    fun `same countable unit merges`() {
        val eggs = item("Oeufs", 6.0, MeasurementUnit.PIECE)
        val addition = item("oeufs", 4.0, MeasurementUnit.PIECE)
        val merged = PantryMerger.merge(requireNotNull(PantryMerger.findMergeTarget(listOf(eggs), addition)), addition)
        assertEquals(10.0, merged.quantity)
    }

    @Test
    fun `different expiry dates stay on separate lines`() {
        val milk = item("Lait", 1.0, MeasurementUnit.LITER, expiry = LocalDate.of(2026, 12, 5))
        assertNull(PantryMerger.findMergeTarget(listOf(milk), item("Lait", 1.0, MeasurementUnit.LITER)))
        assertNull(
            PantryMerger.findMergeTarget(
                listOf(milk),
                item("Lait", 1.0, MeasurementUnit.LITER, expiry = LocalDate.of(2026, 12, 9))
            )
        )
        assertEquals(
            milk,
            PantryMerger.findMergeTarget(
                listOf(milk),
                item("Lait", 50.0, MeasurementUnit.CENTILITER, expiry = LocalDate.of(2026, 12, 5))
            )
        )
    }

    @Test
    fun `missing quantities are treated as unknown rather than zero when both absent`() {
        val salt = item("Sel", null, MeasurementUnit.NONE)
        val merged = PantryMerger.merge(salt, item("Sel", null, MeasurementUnit.NONE))
        assertNull(merged.quantity)

        val rice = item("Riz", null, MeasurementUnit.GRAM)
        assertEquals(500.0, PantryMerger.merge(rice, item("Riz", 500.0, MeasurementUnit.GRAM)).quantity)
    }

    @Test
    fun `different ingredients never merge`() {
        val flour = item("Farine", 1.0, MeasurementUnit.KILOGRAM)
        assertNull(PantryMerger.findMergeTarget(listOf(flour), item("Sucre", 500.0, MeasurementUnit.GRAM)))
    }
}
