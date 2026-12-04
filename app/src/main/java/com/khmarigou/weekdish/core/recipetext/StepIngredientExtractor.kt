package com.khmarigou.weekdish.core.recipetext

import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ingredientMatchKey

/**
 * Finds the ingredients named inside the steps of a recipe written as prose ("Faites fondre 50 g de beurre
 * puis ajoutez 3 œufs"). A mention counts with a unit ("50 g de beurre"), or without one when the name is a
 * known ingredient ("3 œufs"), so "20 minutes" or "4 morceaux" are left alone.
 */
internal object StepIngredientExtractor {

    private val numberWords = mapOf(
        "deux" to "2", "trois" to "3", "quatre" to "4", "cinq" to "5", "six" to "6", "sept" to "7",
        "huit" to "8", "neuf" to "9", "dix" to "10", "douze" to "12", "two" to "2", "three" to "3",
        "four" to "4", "five" to "5", "seven" to "7", "eight" to "8", "nine" to "9", "ten" to "10",
        "twelve" to "12"
    )
    private val articles = setOf("un", "une", "a", "an")

    private const val UNIT =
        "c\\.?\\s*[àa]\\.?\\s*(?:soupe|caf[ée]|s\\.?|c\\.?)|cuill[èe]res?\\s+[àa]\\s+(?:soupe|caf[ée])|cas|cs|cac|cc|" +
            "tablespoons?|tbsps?|tbs|teaspoons?|tsps?|cups?|tasses?|ounces?|oz|pounds?|lbs?|kilogrammes?|" +
            "kilograms?|kilos?|kg|grammes?|grams?|gr|g|millilitres?|milliliters?|ml|centilitres?|centiliters?|" +
            "cl|litres?|liters?|l|pinc[ée]es?|pinch(?:es)?|gousses?|cloves?|tranches?|slices?|bottes?|" +
            "bunch(?:es)?|bo[îi]tes?|cans?|sachets?|packets?"
    private const val BOUNDARY =
        "(?:puis|et|ou|dans|avec|sur|pour|pendant|jusqu|sans|en|au|aux|à|que|qui|par|le|la|les|un|une|" +
            "then|and|or|in|into|with|on|over|for|until|to|at|from|while|the|a|an|by)(?![\\p{L}'’])"
    private const val WORD = "[\\p{L}][\\p{L}'’\\-]*"

    private val mentionRegex = Regex(
        "(?<![\\p{L}\\p{N},.])" +
            "(\\d+(?:[.,]\\d+)?(?:\\s*/\\s*\\d+)?|[½¼¾⅓⅔]|${(numberWords.keys + articles).joinToString("|")})(?![\\p{L}])" +
            "\\s*(?:((?:$UNIT))(?![\\p{L}'’])\\.?\\s*)?" +
            "(?:de\\s+la\\s+|de\\s+l['’]|des\\s+|du\\s+|de\\s+|d['’]|of\\s+(?:the\\s+)?)?" +
            "((?!$BOUNDARY)$WORD(?:\\s+(?!$BOUNDARY)$WORD){0,3})",
        RegexOption.IGNORE_CASE
    )

    private val notIngredients = setOf(
        "min", "minute", "mn", "h", "heure", "seconde", "sec", "hour", "second", "fois", "time", "degre",
        "degree", "cm", "mm", "inch", "morceau", "piece", "part", "portion", "personne", "people", "serving",
        "couche", "layer", "jour", "day", "nuit", "night", "semaine", "week"
    )

    private data class Mention(val key: String, val quantity: Double?, val unit: MeasurementUnit, val name: String, val text: String)

    /** Ingredient lines found in [steps] whose ingredient is not already in [existingLines]. */
    fun extract(steps: List<String>, existingLines: List<String>, knownIngredients: Set<String>): List<String> {
        val existingKeys = existingLines.mapNotNull { IngredientParser.parseLine(it) }
            .map { ingredientMatchKey(it.name) }
            .toSet()
        val found = LinkedHashMap<String, Mention>()
        val summed = mutableSetOf<String>()
        steps.forEach { step ->
            mentionRegex.findAll(step).forEach { match ->
                val mention = toMention(match, knownIngredients) ?: return@forEach
                // "beurre" and "beurre doux" are the same ingredient for this purpose.
                val alreadyListed = existingKeys.any {
                    it == mention.key || it.startsWith(mention.key + " ") || mention.key.startsWith("$it ")
                }
                if (alreadyListed) return@forEach
                val previous = found[mention.key]
                when {
                    previous == null -> found[mention.key] = mention
                    previous.unit == mention.unit && previous.quantity != null && mention.quantity != null -> {
                        found[mention.key] = previous.copy(quantity = previous.quantity + mention.quantity)
                        summed += mention.key
                    }
                }
            }
        }
        return found.values.map { mention ->
            if (mention.key in summed) {
                IngredientParser.formatLine(mention.quantity, mention.unit, mention.name)
            } else {
                mention.text
            }
        }
    }

    private fun toMention(match: MatchResult, knownIngredients: Set<String>): Mention? {
        val numberToken = match.groupValues[1]
        val hasUnit = match.groupValues[2].isNotEmpty()
        val lowerNumber = numberToken.lowercase()
        if (lowerNumber in articles && !hasUnit) return null
        val text = numberWords[lowerNumber]?.let { digits -> digits + match.value.substring(numberToken.length) }
            ?: match.value
        val cleanText = text.trim().trimEnd('.', ',', ';', ':')
        val parsed = IngredientParser.parseLine(cleanText) ?: return null
        if (parsed.name.count { it.isLetter() } < 2) return null
        val firstWordKey = ingredientMatchKey(parsed.name).substringBefore(' ')
        if (firstWordKey in notIngredients) return null
        val realUnit = parsed.unit != MeasurementUnit.NONE && parsed.unit != MeasurementUnit.PIECE
        if (!realUnit && !RecipeTextLexicon.isKnownIngredient(parsed.name, knownIngredients)) return null
        return Mention(ingredientMatchKey(parsed.name), parsed.quantity, parsed.unit, parsed.name, cleanText)
    }
}
