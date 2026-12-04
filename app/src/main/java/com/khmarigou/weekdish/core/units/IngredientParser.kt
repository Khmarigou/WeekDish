package com.khmarigou.weekdish.core.units

import java.util.Locale

data class ParsedIngredient(
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val note: String? = null
)

/** An amount on its own, such as "500 g"; [unit] is null when the text has no unit. */
data class ParsedAmount(val quantity: Double, val unit: MeasurementUnit?)

/**
 * Pure Kotlin parser extracting optional quantity, measurement unit, ingredient name,
 * and optional parenthetical note from free-form ingredient lines. It reads French and English whatever
 * the app language, so a recipe shared between the two still parses.
 */
object IngredientParser {

    // "1." numbers a list, but "1.5" is an English decimal.
    private val leadingBulletRegex = Regex("^\\s*(?:[-•*·]+|\\d+\\)|\\d+\\.(?!\\d))\\s*")
    private val trailingNoteRegex = Regex("^(.*?)\\s*\\(([^)]+)\\)\\s*$")
    // Mixed numbers ("1 1/2", "1½") and fractions ("3/4") come before plain numbers, which would
    // otherwise stop at their first digits.
    private const val NUMBER_PATTERN = "\\d+\\s+\\d+/\\d+|\\d+\\s*[½¼¾⅓⅔]|\\d+/\\d+|\\d+(?:[.,]\\d+)?|[½¼¾⅓⅔]"
    private val leadingNumberRegex = Regex("^\\s*($NUMBER_PATTERN)\\s*(.*)$")

    /** Upper bound of a range ("2 to 3 bananas", "2-3 œufs", "2 à 3 c. à soupe"): enough for the shopping list. */
    private val rangeEndRegex = Regex("^(?:-|–|to|à)\\s*($NUMBER_PATTERN)\\s*(.*)$", RegexOption.IGNORE_CASE)

    /** Equivalent written right after the unit, as in "6 oz. (170 g) chocolate". */
    private val leadingParentheticalRegex = Regex("^\\(([^)]*)\\)\\s*(.*)$")

    private val trailingAmountRegex = Regex(
        "^(.*\\S)(?:\\s*[:\\-–]\\s*|\\s+)((?:\\d+(?:[.,]\\d+)?|\\d+/\\d+|[½¼¾⅓⅔])\\s*\\S*(?:\\s+[àa]\\s+\\S+)?)$"
    )

    private val unitAliases: List<Pair<Regex, MeasurementUnit>> = listOf(
        Regex("^c\\.?\\s*[àa]\\.?\\s*soupe(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^cuill[èe]res?\\s+[àa]\\s+soupe(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^c\\.?\\s*[àa]\\.?\\s*s\\.?(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^(?:cas|cs)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,

        Regex("^c\\.?\\s*[àa]\\.?\\s*caf[ée](?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^cuill[èe]res?\\s+[àa]\\s+caf[ée](?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^c\\.?\\s*[àa]\\.?\\s*c\\.?(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^(?:cac|cc)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,

        Regex("^(?:tablespoons?|tbsps?|tbs|tbl)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^(?:teaspoons?|tsps?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^(?:cups?|tasses?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.CUP,
        Regex("^(?:ounces?|oz)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.OUNCE,
        Regex("^(?:pounds?|lbs?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.POUND,

        Regex("^(?:kilogrammes?|kilograms?|kilos?|kg)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.KILOGRAM,
        Regex("^(?:grammes?|grams?|gr|g)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.GRAM,
        Regex("^(?:millilitres?|milliliters?|ml)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.MILLILITER,
        Regex("^(?:centilitres?|centiliters?|cl)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.CENTILITER,
        Regex("^(?:litres?|liters?|l)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.LITER,

        Regex("^(?:pinc[ée]es?|pinch(?:es)?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.PINCH,
        Regex("^(?:gousses?|cloves?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.CLOVE,
        Regex("^(?:tranches?|slices?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.SLICE,
        Regex("^(?:bottes?|bunch(?:es)?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.BUNCH,
        Regex("^(?:bo[îi]tes?|cans?|tins?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.CAN,
        Regex("^(?:sachets?|packets?)(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.SACHET,
        Regex("^pi[èe]ces?(?![\\p{L}\\p{N}_])", RegexOption.IGNORE_CASE) to MeasurementUnit.PIECE
    )

    private val prepositionRegex = Regex(
        "^(?:de\\s+la\\s+|de\\s+l['’]|des\\s+|du\\s+|de\\s+|d['’]|of\\s+)",
        RegexOption.IGNORE_CASE
    )

    /** "une pincée de sel", "a pinch of salt": the article stands for the missing quantity. */
    private val leadingArticleRegex = Regex("^(?:une?|an?)\\s+", RegexOption.IGNORE_CASE)

    fun parseLines(rawText: String): List<ParsedIngredient> =
        rawText.lineSequence()
            .mapNotNull { parseLine(it) }
            .toList()

    /** Writes an ingredient line in the app language ([locale]), which [parseLine] reads back. */
    fun formatLine(
        quantity: Double?,
        unit: MeasurementUnit,
        name: String,
        note: String? = null,
        locale: Locale = Locale.getDefault()
    ): String = buildString {
        val qtyText = UnitConverter.formatQuantity(quantity, locale)
        val unitToken = if (locale.language == "en") englishUnitToken(unit, quantity) else frenchUnitToken(unit)
        if (qtyText.isNotEmpty()) {
            append(qtyText)
            if (unitToken.isNotEmpty()) {
                append(' ')
                append(unitToken)
            }
            append(' ')
        } else if (unitToken.isNotEmpty()) {
            append(unitToken)
            append(' ')
        }
        append(name.trim())
        if (!note.isNullOrBlank()) {
            append(" (")
            append(note.trim())
            append(')')
        }
    }

    private fun frenchUnitToken(unit: MeasurementUnit): String = when (unit) {
        MeasurementUnit.GRAM -> "g"
        MeasurementUnit.KILOGRAM -> "kg"
        MeasurementUnit.MILLILITER -> "ml"
        MeasurementUnit.CENTILITER -> "cl"
        MeasurementUnit.LITER -> "l"
        MeasurementUnit.TEASPOON -> "c. à café"
        MeasurementUnit.TABLESPOON -> "c. à soupe"
        MeasurementUnit.PIECE -> ""
        MeasurementUnit.CLOVE -> "gousse"
        MeasurementUnit.SLICE -> "tranche"
        MeasurementUnit.BUNCH -> "botte"
        MeasurementUnit.CAN -> "boîte"
        MeasurementUnit.SACHET -> "sachet"
        MeasurementUnit.PINCH -> "pincée"
        MeasurementUnit.CUP -> "tasse"
        MeasurementUnit.OUNCE -> "oz"
        MeasurementUnit.POUND -> "lb"
        MeasurementUnit.NONE -> ""
    }

    private fun englishUnitToken(unit: MeasurementUnit, quantity: Double?): String {
        val plural = quantity != null && quantity > 1.0
        fun noun(singular: String, pluralForm: String = singular + "s") = if (plural) pluralForm else singular
        return when (unit) {
            MeasurementUnit.GRAM -> "g"
            MeasurementUnit.KILOGRAM -> "kg"
            MeasurementUnit.MILLILITER -> "ml"
            MeasurementUnit.CENTILITER -> "cl"
            MeasurementUnit.LITER -> "l"
            MeasurementUnit.TEASPOON -> "tsp"
            MeasurementUnit.TABLESPOON -> "tbsp"
            MeasurementUnit.CUP -> noun("cup")
            MeasurementUnit.OUNCE -> "oz"
            MeasurementUnit.POUND -> "lb"
            MeasurementUnit.PIECE -> ""
            MeasurementUnit.CLOVE -> noun("clove")
            MeasurementUnit.SLICE -> noun("slice")
            MeasurementUnit.BUNCH -> noun("bunch", "bunches")
            MeasurementUnit.CAN -> noun("can")
            MeasurementUnit.SACHET -> noun("packet")
            MeasurementUnit.PINCH -> noun("pinch", "pinches")
            MeasurementUnit.NONE -> ""
        }
    }

    fun parseLine(rawLine: String): ParsedIngredient? {
        val cleaned = rawLine.replace(leadingBulletRegex, "").trim()
        if (cleaned.isEmpty()) return null

        val noteMatch = trailingNoteRegex.matchEntire(cleaned)
        val body = (noteMatch?.groupValues?.get(1) ?: cleaned).trim()
        val note = noteMatch?.groupValues?.get(2)?.trim()?.takeIf { it.isNotEmpty() }
        if (body.isEmpty()) return null

        val numberMatch = leadingNumberRegex.matchEntire(body)
        if (numberMatch != null) {
            var quantity = parseQuantityToken(numberMatch.groupValues[1])
            var afterNumber = numberMatch.groupValues[2].trim()
            rangeEndRegex.matchEntire(afterNumber)?.let { range ->
                quantity = parseQuantityToken(range.groupValues[1]) ?: quantity
                afterNumber = range.groupValues[2].trim()
            }
            val (detectedUnit, afterUnit) = extractUnit(afterNumber)

            if (detectedUnit != null) {
                val equivalent = leadingParentheticalRegex.matchEntire(afterUnit)
                val strippedName = stripPreposition(equivalent?.groupValues?.get(2) ?: afterUnit)
                if (strippedName.isNotEmpty()) {
                    val equivalentNote = equivalent?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
                    return ParsedIngredient(
                        name = strippedName,
                        quantity = quantity,
                        unit = detectedUnit,
                        note = listOfNotNull(equivalentNote, note).joinToString("; ").ifEmpty { null }
                    )
                }
            }

            if (afterNumber.isNotEmpty()) {
                val strippedName = stripPreposition(afterNumber)
                return ParsedIngredient(
                    name = strippedName.ifEmpty { afterNumber },
                    quantity = quantity,
                    unit = MeasurementUnit.PIECE,
                    note = note
                )
            }
        }

        // Quantity written after the name, as in a quick list: "Farine 100g", "Lait : 1,5 l", "Œufs 6".
        parseTrailingQuantity(body)?.let { (name, amount) ->
            return ParsedIngredient(
                name = name,
                quantity = amount.quantity,
                unit = amount.unit ?: MeasurementUnit.PIECE,
                note = note
            )
        }

        // Handle unit without numeric quantity (e.g. "pincée de sel", "a pinch of salt")
        val (unitWithoutQty, afterUnit) = extractUnit(body.replace(leadingArticleRegex, ""))
        if (unitWithoutQty != null) {
            val strippedName = stripPreposition(afterUnit)
            if (strippedName.isNotEmpty()) {
                return ParsedIngredient(
                    name = strippedName,
                    quantity = null,
                    unit = unitWithoutQty,
                    note = note
                )
            }
        }

        return ParsedIngredient(
            name = body,
            quantity = null,
            unit = MeasurementUnit.NONE,
            note = note
        )
    }

    /**
     * Reads a bare amount such as "500 g", "500g", "1,5 l" or "2". The unit is null when none is
     * written, so the caller can apply its own. Returns null for anything else.
     */
    fun parseAmount(text: String): ParsedAmount? {
        val match = leadingNumberRegex.matchEntire(text.trim()) ?: return null
        val quantity = parseQuantityToken(match.groupValues[1]) ?: return null
        val rest = match.groupValues[2].trim()
        if (rest.isEmpty()) return ParsedAmount(quantity, unit = null)
        val (unit, afterUnit) = extractUnit(rest)
        return if (unit != null && afterUnit.isBlank()) ParsedAmount(quantity, unit) else null
    }

    /**
     * Splits "Farine 100g" into the name and its amount. The amount must end the text and be separated
     * from the name by a space, ":" or a dash, so "Farine T55" keeps its name. The last number wins:
     * "Pâte 7 épices 200 g" is 200 g of "Pâte 7 épices".
     */
    private fun parseTrailingQuantity(body: String): Pair<String, ParsedAmount>? {
        val match = trailingAmountRegex.matchEntire(body) ?: return null
        val name = match.groupValues[1].trimEnd(' ', ':', '-', '–').trim()
        val amount = parseAmount(match.groupValues[2]) ?: return null
        return if (name.isNotEmpty()) name to amount else null
    }

    private fun extractUnit(text: String): Pair<MeasurementUnit?, String> {
        for ((regex, unit) in unitAliases) {
            val match = regex.find(text)
            if (match != null && match.range.first == 0) {
                val rest = text.substring(match.range.last + 1).trimStart('.', ' ')
                return unit to rest
            }
        }
        return null to text
    }

    private fun stripPreposition(text: String): String =
        text.replace(prepositionRegex, "").trim()

    private fun parseQuantityToken(token: String): Double? {
        val mixed = mixedNumberRegex.matchEntire(token.trim())
        if (mixed != null) {
            val whole = mixed.groupValues[1].toDoubleOrNull() ?: return null
            val fraction = parseSimpleQuantity(mixed.groupValues[2]) ?: return null
            return whole + fraction
        }
        return parseSimpleQuantity(token)
    }

    private val mixedNumberRegex = Regex("^(\\d+)\\s*(\\d+/\\d+|[½¼¾⅓⅔])$")

    private fun parseSimpleQuantity(token: String): Double? = when (token) {
        "½" -> 0.5
        "¼" -> 0.25
        "¾" -> 0.75
        "⅓" -> 1.0 / 3.0
        "⅔" -> 2.0 / 3.0
        else -> {
            if ('/' in token) {
                val parts = token.split('/')
                val num = parts.getOrNull(0)?.toDoubleOrNull()
                val den = parts.getOrNull(1)?.toDoubleOrNull()
                if (num != null && den != null && den != 0.0) num / den else null
            } else {
                token.replace(',', '.').toDoubleOrNull()
            }
        }
    }
}
