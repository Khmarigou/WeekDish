package com.khmarigou.weekdish.domain.shopping

import com.khmarigou.weekdish.core.units.CommercialUnitConverter
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.core.units.UnitConverter
import com.khmarigou.weekdish.core.units.UnitFamily
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.ShoppingNeed
import com.khmarigou.weekdish.domain.model.ingredientMatchKey
import kotlin.math.ceil

/** A recipe to cook for [servings] people. */
data class MealRequirement(val recipe: Recipe, val servings: Int)

/**
 * Turns planned meals into a shopping list:
 * scales each recipe, turns kitchen measures into the units products are sold in (spoons of flour into grams,
 * a pinch into no amount), merges the same ingredient within a unit group (mass, volume, or one countable unit),
 * subtracts the pantry when units are convertible, and rounds for purchase. Never returns a negative amount.
 */
object ShoppingListCalculator {

    private const val EPSILON = 1e-6

    private class Accumulator(
        val key: String,
        val name: String,
        val normalizedName: String,
        val unit: MeasurementUnit
    ) {
        var total: Double? = null
        val recipeTitles = linkedSetOf<String>()
        val sourceUnits = mutableSetOf<MeasurementUnit>()

        fun add(quantity: Double?, sourceUnit: MeasurementUnit, recipeTitle: String) {
            if (quantity != null) {
                total = (total ?: 0.0) + quantity
                sourceUnits += sourceUnit
            }
            if (recipeTitle.isNotBlank()) recipeTitles += recipeTitle
        }
    }

    fun compute(meals: List<MealRequirement>, pantry: List<PantryItem>): List<ShoppingNeed> {
        val accumulators = linkedMapOf<String, Accumulator>()
        for (meal in meals) {
            val recipe = meal.recipe
            val ratio = if (recipe.baseServings > 0 && meal.servings > 0) {
                meal.servings.toDouble() / recipe.baseServings
            } else {
                1.0
            }
            for (item in recipe.ingredients) {
                val name = item.ingredient.name.trim()
                if (name.isEmpty()) continue
                val normalized = ingredientMatchKey(name)
                val bought = CommercialUnitConverter.toCommercial(name, item.quantity?.let { it * ratio }, item.unit)
                val unit = aggregationUnit(bought.unit)
                val key = "$normalized|${groupOf(bought.unit)}"
                val accumulator = accumulators.getOrPut(key) { Accumulator(key, name, normalized, unit) }
                accumulator.add(bought.quantity?.let { UnitConverter.convert(it, bought.unit, unit) }, bought.unit, recipe.title.trim())
            }
        }

        val stockByName = pantry.groupBy { ingredientMatchKey(it.ingredient.name) }
        val quantifiedNames = accumulators.values.filter { it.total != null }.map { it.normalizedName }.toSet()
        return accumulators.values
            // "A pinch of salt" next to "5 g of salt" adds nothing to buy.
            .filter { it.total != null || it.normalizedName !in quantifiedNames }
            .mapNotNull { accumulator -> toNeed(accumulator, stockByName[accumulator.normalizedName].orEmpty()) }
            .sortedBy { it.name.lowercase() }
    }

    private fun toNeed(accumulator: Accumulator, stock: List<PantryItem>): ShoppingNeed? {
        val total = accumulator.total
        if (total == null) {
            // Quantity-less ingredients (salt, pepper...) only need buying when absent from the pantry.
            return if (stock.isEmpty()) {
                ShoppingNeed(accumulator.key, accumulator.name, null, accumulator.unit, accumulator.recipeTitles.toList())
            } else {
                null
            }
        }

        val available = stock.sumOf { item ->
            val inStock = CommercialUnitConverter.toCommercial(item.ingredient.name, item.quantity, item.unit)
            inStock.quantity?.let { UnitConverter.convert(it, inStock.unit, accumulator.unit) } ?: 0.0
        }
        val remaining = total - available
        if (remaining <= EPSILON) return null

        val displayUnit = displayUnit(accumulator.sourceUnits)
        val (quantity, unit) = if (displayUnit != null) {
            val converted = UnitConverter.convert(remaining, accumulator.unit, displayUnit) ?: remaining
            roundForPurchase(converted, displayUnit)
        } else {
            roundForPurchase(remaining, accumulator.unit)
        }
        return ShoppingNeed(accumulator.key, accumulator.name, quantity, unit, accumulator.recipeTitles.toList())
    }

    /** An ingredient only ever written in oz or lb stays in that unit; otherwise the metric base unit is used. */
    private fun displayUnit(sourceUnits: Set<MeasurementUnit>): MeasurementUnit? =
        sourceUnits.singleOrNull()?.takeIf { it.isImperial }

    private fun roundForPurchase(quantity: Double, unit: MeasurementUnit): Pair<Double, MeasurementUnit> =
        if (unit.family == UnitFamily.COUNTABLE) {
            ceil(quantity - EPSILON) to unit
        } else {
            val scaled = UnitConverter.scale(quantity, unit, baseServings = 1, targetServings = 1)
            (scaled.quantity ?: quantity) to scaled.unit
        }

    /** Convertible units are summed in their family base unit; other units stay as they are. */
    internal fun aggregationUnit(unit: MeasurementUnit): MeasurementUnit = when (unit.family) {
        UnitFamily.MASS -> MeasurementUnit.GRAM
        UnitFamily.VOLUME -> MeasurementUnit.MILLILITER
        else -> unit
    }

    private fun groupOf(unit: MeasurementUnit): String = when (unit.family) {
        UnitFamily.MASS, UnitFamily.VOLUME -> unit.family.name
        else -> unit.name
    }
}
