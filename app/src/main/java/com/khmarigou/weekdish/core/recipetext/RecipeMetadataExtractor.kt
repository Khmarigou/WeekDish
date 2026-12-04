package com.khmarigou.weekdish.core.recipetext

internal data class RecipeMetadata(
    val servings: Int? = null,
    val prepMinutes: Int? = null,
    val cookMinutes: Int? = null
) {
    fun mergedWith(other: RecipeMetadata) = RecipeMetadata(
        servings = servings ?: other.servings,
        prepMinutes = prepMinutes ?: other.prepMinutes,
        cookMinutes = cookMinutes ?: other.cookMinutes
    )
}

/** What a line says about servings and times, and the text left once those mentions are removed. */
internal data class MetadataMatch(val metadata: RecipeMetadata, val remainder: String)

/**
 * Finds "Pour 6 personnes", "Serves 4", "Préparation : 15 min", "1 h 10 de cuisson"… A step such as
 * "Cuire 20 min" is not read: only times named as preparation or cooking count.
 */
internal object RecipeMetadataExtractor {

    private const val PEOPLE =
        "(?:pers(?:onnes?)?\\.?|parts?|portions?|gourmands?|convives|people|persons|servings?|adultes|enfants)"
    private const val DURATION =
        "(\\d+)\\s*(?:heures?|hours?|hrs?|h)\\s*(\\d+)?\\s*(?:min(?:utes?)?\\.?|mn)?|(\\d+)\\s*(?:min(?:utes?)?\\.?|mn|['’])"
    private const val PREP_WORD = "(?:temps\\s+de\\s+)?(?:pr[ée]paration|pr[ée]pa|prep(?:aration)?(?:\\s+time)?)"
    private const val COOK_WORD = "(?:temps\\s+de\\s+)?(?:cuisson|cook(?:ing)?(?:\\s+time)?)"

    private val servingsPatterns = listOf(
        Regex("\\b(?:pour|for)\\s+(\\d+)\\s*(?:[àa-]\\s*\\d+\\s*)?$PEOPLE(?!\\p{L})", RegexOption.IGNORE_CASE),
        Regex("\\b(?:serves|servings?|portions?|yield|makes|nombre\\s+de\\s+(?:parts|personnes|portions))\\s*:?\\s*(\\d+)", RegexOption.IGNORE_CASE),
        Regex("^(\\d+)\\s*$PEOPLE\\s*$", RegexOption.IGNORE_CASE),
        // "Ingrédients (pour 6) :": the number alone, at the end of a short heading.
        Regex("\\(?\\b(?:pour|for)\\s+(\\d+)\\s*\\)?\\s*:?\\s*$", RegexOption.IGNORE_CASE)
    )

    private val prepPatterns = listOf(
        Regex("$PREP_WORD\\s*:?\\s*(?:$DURATION)", RegexOption.IGNORE_CASE),
        Regex("(?:$DURATION)\\s*(?:de\\s+|d['’]\\s*)?(?:pr[ée]paration|pr[ée]pa|prep)\\b", RegexOption.IGNORE_CASE)
    )

    private val cookPatterns = listOf(
        Regex("$COOK_WORD\\s*:?\\s*(?:$DURATION)", RegexOption.IGNORE_CASE),
        Regex("(?:$DURATION)\\s*(?:de\\s+)?(?:cuisson|cooking)\\b", RegexOption.IGNORE_CASE)
    )

    /** Other facts of a recipe card, removed so they are not taken for an ingredient. */
    private val otherFactsRegex = Regex(
        "(?:temps\\s+total|total(?:\\s+time)?|temps\\s+de\\s+repos|repos|rest(?:ing)?\\s+time|difficult[ée]|difficulty|niveau|co[ûu]t|cost|budget)\\s*:?\\s*[^,;/]*",
        RegexOption.IGNORE_CASE
    )
    private val factLineStartRegex = Regex(
        "^(?:temps|dur[ée]e|total|difficult|niveau|co[ûu]t|cost|budget|repos)",
        RegexOption.IGNORE_CASE
    )

    /** "Cook time: 15 min" is a fact, "Cook 15 minutes." an instruction. */
    private val factMarkerRegex = Regex(":|\\btime\\b|\\btemps\\b", RegexOption.IGNORE_CASE)

    fun extract(line: String): MetadataMatch {
        if (RecipeTextLexicon.startsLikeStep(line) && !factMarkerRegex.containsMatchIn(line)) {
            return MetadataMatch(RecipeMetadata(), line)
        }
        var remainder = line
        var servings: Int? = null
        var prep: Int? = null
        var cook: Int? = null

        for (pattern in prepPatterns) {
            val match = pattern.find(remainder) ?: continue
            prep = durationMinutes(match)
            remainder = remainder.removeRange(match.range)
            break
        }
        for (pattern in cookPatterns) {
            val match = pattern.find(remainder) ?: continue
            cook = durationMinutes(match)
            remainder = remainder.removeRange(match.range)
            break
        }
        for (pattern in servingsPatterns) {
            val match = pattern.find(remainder) ?: continue
            servings = match.groupValues[1].toIntOrNull()?.takeIf { it in 1..100 } ?: continue
            remainder = remainder.removeRange(match.range)
            break
        }
        val found = servings != null || prep != null || cook != null
        if (found || factLineStartRegex.containsMatchIn(line.trim())) {
            remainder = otherFactsRegex.replace(remainder, " ")
        }
        return MetadataMatch(RecipeMetadata(servings, prep, cook), remainder.trim())
    }

    private fun durationMinutes(match: MatchResult): Int? {
        val values = match.groupValues
        // The duration groups are the last three of each pattern: hours, minutes after hours, minutes alone.
        val hours = values[values.size - 3].toIntOrNull()
        val minutesAfterHours = values[values.size - 2].toIntOrNull() ?: 0
        val minutesAlone = values[values.size - 1].toIntOrNull()
        val total = when {
            hours != null -> hours * 60 + minutesAfterHours
            else -> minutesAlone
        }
        return total?.takeIf { it in 1..(48 * 60) }
    }
}
