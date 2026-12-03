package com.khmarigou.weekdish.core.units

import java.text.Normalizer
import java.util.Locale

/** An amount expressed in a unit products are sold in. [quantity] is null when no amount is worth buying. */
data class CommercialQuantity(val quantity: Double?, val unit: MeasurementUnit)

/**
 * Turns kitchen measures (spoons, cups, pinches) into the units products are sold in, for the shopping
 * list and the pantry: grams for products sold by weight, using an approximate density, milliliters
 * otherwise. A pinch is not something to buy, so it loses its amount. Every other unit, metric or US
 * (oz, lb), is left as written.
 */
object CommercialUnitConverter {

    private val KITCHEN_VOLUMES = setOf(MeasurementUnit.TEASPOON, MeasurementUnit.TABLESPOON, MeasurementUnit.CUP)

    fun isKitchenMeasure(unit: MeasurementUnit): Boolean = unit in KITCHEN_VOLUMES || unit == MeasurementUnit.PINCH

    /** Exact conversion, left unrounded so amounts can be summed. */
    fun toCommercial(name: String, quantity: Double?, unit: MeasurementUnit): CommercialQuantity {
        if (unit == MeasurementUnit.PINCH) return CommercialQuantity(null, MeasurementUnit.NONE)
        if (unit !in KITCHEN_VOLUMES) return CommercialQuantity(quantity, unit)
        val milliliters = quantity?.let { UnitConverter.convert(it, unit, MeasurementUnit.MILLILITER) }
        val density = densityOf(name)
        return if (density != null) {
            CommercialQuantity(milliliters?.let { it * density }, MeasurementUnit.GRAM)
        } else {
            CommercialQuantity(milliliters, MeasurementUnit.MILLILITER)
        }
    }

    /** Like [toCommercial], rounded and simplified for storage ("1,2 kg" rather than "1200 g"). */
    fun toCommercialRounded(name: String, quantity: Double?, unit: MeasurementUnit): CommercialQuantity {
        val converted = toCommercial(name, quantity, unit)
        if (!isKitchenMeasure(unit) || converted.quantity == null) return converted
        val scaled = UnitConverter.scale(converted.quantity, converted.unit, baseServings = 1, targetServings = 1)
        return CommercialQuantity(scaled.quantity, scaled.unit)
    }

    /** Grams per milliliter, or null for liquids and unknown ingredients, which are bought by volume. */
    fun densityOf(name: String): Double? {
        val normalized = normalize(name)
        return DENSITIES.firstOrNull { it.pattern.containsMatchIn(normalized) }?.gramsPerMilliliter
    }

    private fun normalize(raw: String): String =
        Normalizer.normalize(raw.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('’', '\'')
            .replace(Regex("\\s+"), " ")

    private class Density(val gramsPerMilliliter: Double?, vararg words: String) {
        // Whole words or phrases, singular or plural ("lentille" / "lentilles", "oat" / "oats").
        val pattern = Regex("(?<![a-z])(?:${words.joinToString("|") { Regex.escape(it) }})[sx]?(?![a-z])")
    }

    // Order matters: the first match wins, so specific phrases come before the words they contain
    // ("almond flour" before "flour", "coconut milk" before "coconut", "salted butter" before "salt").
    // Values are approximate averages; a null density keeps the ingredient in milliliters.
    private val DENSITIES = listOf(
        Density(1.0, "cream cheese", "fromage blanc", "fromage frais", "ricotta", "mascarpone"),
        Density(1.0, "beurre de cacahuete", "peanut butter"),
        Density(
            null,
            "lait de coco", "coconut milk", "creme de coco", "coconut cream",
            "huile", "oil", "vinaigre", "vinegar", "sirop", "syrup", "jus", "juice", "sauce",
            "lait", "milk", "creme", "cream", "eau", "water", "bouillon", "broth", "stock", "vin", "wine"
        ),
        Density(0.4, "poudre d'amande", "amande en poudre", "almond flour", "almond meal", "ground almond"),
        Density(0.5, "sucre glace", "icing sugar", "powdered sugar", "confectioners sugar", "confectioners' sugar"),
        Density(0.83, "cassonade", "vergeoise", "sucre", "sugar"),
        Density(0.53, "farine", "flour", "maizena", "fecule", "cornstarch", "corn starch", "cornflour"),
        Density(0.95, "beurre", "butter"),
        Density(1.2, "sel", "salt"),
        Density(0.8, "riz", "rice", "lentille", "lentil", "quinoa"),
        Density(0.7, "semoule", "couscous", "polenta"),
        Density(0.4, "cacao", "cocoa"),
        Density(1.1, "bicarbonate", "baking soda"),
        Density(0.9, "levure", "baking powder", "yeast"),
        Density(0.4, "avoine", "oat"),
        Density(0.4, "parmesan", "gruyere", "emmental", "comte", "fromage", "cheese"),
        Density(0.45, "chapelure", "breadcrumb", "panko"),
        Density(0.35, "noix de coco", "coconut"),
        Density(1.4, "miel", "honey"),
        Density(1.0, "moutarde", "mustard"),
        Density(1.3, "confiture", "jam"),
        Density(1.1, "concentre de tomate", "tomato paste"),
        Density(1.03, "yaourt", "yogourt", "yogurt", "yoghurt")
    )
}
