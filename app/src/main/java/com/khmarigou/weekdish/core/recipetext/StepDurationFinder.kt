package com.khmarigou.weekdish.core.recipetext

import kotlin.math.roundToInt

/**
 * Finds the durations written in a preparation step ("Cuire 20 min", "1h30", "10 à 15 minutes", "half an hour"),
 * in French and in English, to offer a timer for each. A range gives its two ends.
 */
object StepDurationFinder {

    const val MAX_SECONDS = 24 * 3600

    private const val HOUR = "(?:heures?|hours?|hrs?|h)(?!\\p{L})"
    private const val MINUTE = "(?:minutes?|mins?|mn)(?!\\p{L})"
    private const val SECOND = "(?:secondes?|seconds?|secs?|s)(?!\\p{L})"

    private const val DIGITS =
        "\\d+\\s*[½¼¾]|[½¼¾]|\\d+[\\s-]\\d\\s*/\\s*\\d|\\d\\s*/\\s*\\d|\\d+(?:[.,]\\d+)?"
    private const val NUMBER = "(?:$DIGITS|une?|one|an?)(?:\\s+and\\s+a\\s+half)?"
    private const val NUMBER_START = "(?<![\\p{L}\\d])(?<!\\d[.,/])"

    /** "th. 6 - 20 min" is an oven setting followed by a duration, not a range. */
    private const val NOT_THERMOSTAT = "(?<!th[. ])(?<!th\\. )(?<!thermostat )"
    private const val AND = "\\s*(?:et|and)\\s+"
    private const val HALF = "(?:une?\\s+|a\\s+)?(?:demie?|half)(?!\\p{L})"
    private const val QUARTER = "(?:une?\\s+|a\\s+)?(?:quart|quarter)(?!\\p{L})"

    /** "1 h 30": the minutes may have no unit, unless what follows makes them a quantity ("1 h 30 g"). */
    private const val BARE_MINUTES =
        "\\d{2}(?!\\d|[.,/]\\d)(?!\\s*(?:g|kg|mg|ml|cl|dl|l|cm|mm|s|secondes?|seconds?|sec|°|%)(?!\\p{L}))"

    /** "1 min 30": only at the end of a phrase, as "10 min 20 crêpes" is something else. */
    private const val BARE_SECONDS = "\\d{2}(?=\\s*(?:$|[.,;:!?)]))"

    private val durationRegex = Regex(
        listOf(
            "(?<![\\p{L}\\d])(?<threequarters>(?:trois|3)\\s+quarts?\\s+d['’]\\s*heure|three\\s+quarters\\s+of\\s+an\\s+hour)(?!\\p{L})",
            "(?<![\\p{L}\\d])(?<halfhour>demie?[\\s-]+heure|half[\\s-]+(?:an?[\\s-]+)?hour)(?!\\p{L})",
            "(?<![\\p{L}\\d])(?<quarterhour>quart\\s+d['’]\\s*heure|quarter[\\s-]+(?:of\\s+an[\\s-]+)?hour)(?!\\p{L})",
            "$NUMBER_START${rangeStart("lowhours")}(?<hours>$NUMBER)[\\s-]*$HOUR" +
                "(?:$AND(?<hourhalf>$HALF)|$AND(?<hourquarter>$QUARTER)" +
                "|\\s*(?:(?:et|and)\\s+)?(?<hourminutes>\\d+)\\s*$MINUTE|\\s?(?<hourbare>$BARE_MINUTES))?",
            "$NUMBER_START${rangeStart("lowminutes")}(?<minutes>$NUMBER)[\\s-]*$MINUTE" +
                "(?:$AND(?<minutehalf>$HALF)" +
                "|\\.?\\s*(?:(?:et|and)\\s+)?(?<minuteseconds>\\d+)\\s*$SECOND|\\s?(?<minutebare>$BARE_SECONDS))?",
            // Digits only: "une seconde fois" and "a second bowl" are not durations.
            "$NUMBER_START${rangeStart("lowseconds")}(?<seconds>$DIGITS)[\\s-]*$SECOND"
        ).joinToString("|"),
        RegexOption.IGNORE_CASE
    )

    private fun rangeStart(groupName: String): String =
        "(?:$NOT_THERMOSTAT(?<$groupName>$DIGITS)\\s*(?:-|–|—|à|to|ou|or|et|and)\\s*)?"

    /** Durations in seconds, in the order of the text and without repeats. */
    fun find(text: String): List<Int> =
        durationRegex.findAll(text.replace('\u00A0', ' ').replace('\u202F', ' '))
            .flatMap(::secondsOf)
            .filter { it in 1..MAX_SECONDS }
            .distinct()
            .toList()

    private fun secondsOf(match: MatchResult): List<Int> {
        fun group(name: String): String? = match.groups[name]?.value

        if (group("threequarters") != null) return listOf(45 * 60)
        if (group("halfhour") != null) return listOf(30 * 60)
        if (group("quarterhour") != null) return listOf(15 * 60)

        val (unitSeconds, number) = group("hours")?.let { 3600 to it }
            ?: group("minutes")?.let { 60 to it }
            ?: group("seconds")?.let { 1 to it }
            ?: return emptyList()
        val extra = when {
            group("hourhalf") != null -> 1800
            group("hourquarter") != null -> 900
            group("minutehalf") != null -> 30
            else -> {
                val minutes = (group("hourminutes") ?: group("hourbare"))?.toIntOrNull() ?: 0
                val seconds = (group("minuteseconds") ?: group("minutebare"))?.toIntOrNull() ?: 0
                minutes * 60 + seconds
            }
        }
        val high = (numberOf(number) * unitSeconds).roundToInt() + extra
        val low = (group("lowhours") ?: group("lowminutes") ?: group("lowseconds"))
            ?.let { (numberOf(it) * unitSeconds).roundToInt() }
        return if (low != null && low < high) listOf(low, high) else listOf(high)
    }

    private val halfSuffixRegex = Regex("\\s+and\\s+a\\s+half$", RegexOption.IGNORE_CASE)
    private val fractionRegex = Regex("(?:(\\d+)[\\s-])?(\\d)\\s*/\\s*(\\d)")
    private val fractionSigns = mapOf('½' to 0.5, '¼' to 0.25, '¾' to 0.75)

    private fun numberOf(text: String): Double {
        val base = text.replace(halfSuffixRegex, "")
        val half = if (base.length < text.length) 0.5 else 0.0
        val sign = fractionSigns[base.last()]
        val fraction = fractionRegex.matchEntire(base)
        return half + when {
            sign != null -> (base.dropLast(1).trim().toDoubleOrNull() ?: 0.0) + sign
            fraction != null -> {
                val (whole, numerator, denominator) = fraction.destructured
                val divisor = denominator.toDouble()
                (whole.toDoubleOrNull() ?: 0.0) + if (divisor > 0) numerator.toDouble() / divisor else 0.0
            }
            // Anything else than digits is "une", "one", "an".
            else -> base.replace(',', '.').toDoubleOrNull() ?: 1.0
        }
    }
}
