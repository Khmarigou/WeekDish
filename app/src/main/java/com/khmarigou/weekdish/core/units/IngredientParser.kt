package com.khmarigou.weekdish.core.units

data class ParsedIngredient(
    val name: String,
    val quantity: Double?,
    val unit: MeasurementUnit,
    val note: String? = null
)

/**
 * Pure Kotlin parser extracting optional quantity, measurement unit, ingredient name,
 * and optional parenthetical note from free-form French ingredient lines.
 */
object IngredientParser {

    private val leadingBulletRegex = Regex("^\\s*(?:[-•*·]+|\\d+\\)|\\d+\\.)\\s*")
    private val trailingNoteRegex = Regex("^(.*?)\\s*\\(([^)]+)\\)\\s*$")
    private val leadingNumberRegex = Regex(
        "^\\s*(\\d+(?:[.,]\\d+)?|\\d+/\\d+|[½¼¾⅓⅔])\\s*(.*)$"
    )

    private val unitAliases: List<Pair<Regex, MeasurementUnit>> = listOf(
        Regex("^c\\.?\\s*[àa]\\.?\\s*soupe\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^cuill[èe]res?\\s+[àa]\\s+soupe\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^c\\.?\\s*[àa]\\.?\\s*s\\.?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,
        Regex("^(?:cas|cs)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TABLESPOON,

        Regex("^c\\.?\\s*[àa]\\.?\\s*caf[ée]\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^cuill[èe]res?\\s+[àa]\\s+caf[ée]\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^c\\.?\\s*[àa]\\.?\\s*c\\.?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,
        Regex("^(?:cac|cc)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.TEASPOON,

        Regex("^(?:kilogrammes?|kilos?|kg)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.KILOGRAM,
        Regex("^(?:grammes?|gr|g)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.GRAM,
        Regex("^(?:millilitres?|ml)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.MILLILITER,
        Regex("^(?:centilitres?|cl)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.CENTILITER,
        Regex("^(?:litres?|l)\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.LITER,

        Regex("^pinc[ée]es?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.PINCH,
        Regex("^gousses?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.CLOVE,
        Regex("^tranches?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.SLICE,
        Regex("^bottes?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.BUNCH,
        Regex("^bo[îi]tes?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.CAN,
        Regex("^sachets?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.SACHET,
        Regex("^pi[èe]ces?\\b", RegexOption.IGNORE_CASE) to MeasurementUnit.PIECE
    )

    private val frenchPrepositionRegex = Regex(
        "^(?:de\\s+la\\s+|de\\s+l['’]|des\\s+|du\\s+|de\\s+|d['’])",
        RegexOption.IGNORE_CASE
    )

    fun parseLines(rawText: String): List<ParsedIngredient> =
        rawText.lineSequence()
            .mapNotNull { parseLine(it) }
            .toList()

    fun formatLine(
        quantity: Double?,
        unit: MeasurementUnit,
        name: String,
        note: String? = null
    ): String = buildString {
        val qtyText = UnitConverter.formatQuantity(quantity)
        val unitToken = unitToken(unit)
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

    private fun unitToken(unit: MeasurementUnit): String = when (unit) {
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
        MeasurementUnit.NONE -> ""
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
            val quantity = parseQuantityToken(numberMatch.groupValues[1])
            val afterNumber = numberMatch.groupValues[2].trim()
            val (detectedUnit, afterUnit) = extractUnit(afterNumber)

            if (detectedUnit != null) {
                val strippedName = stripPreposition(afterUnit)
                if (strippedName.isNotEmpty()) {
                    return ParsedIngredient(
                        name = strippedName,
                        quantity = quantity,
                        unit = detectedUnit,
                        note = note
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

        // Handle unit without numeric quantity (e.g. "pincée de sel")
        val (unitWithoutQty, afterUnit) = extractUnit(body)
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
        text.replace(frenchPrepositionRegex, "").trim()

    private fun parseQuantityToken(token: String): Double? = when (token) {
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
