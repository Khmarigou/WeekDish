package com.khmarigou.weekdish.core.recipetext

/** A line freed from its decoration; [numbered] remembers a removed "1." or "Étape 2 :", a hint of a step. */
internal data class CleanLine(val text: String, val numbered: Boolean = false)

internal data class CleanedText(val lines: List<CleanLine>, val urls: List<String>)

/**
 * Turns pasted text (social media captions, notes, messages) into plain lines: emojis, hashtags, mentions,
 * links, bullets and numbering go, and lists written on one line ("1. … 2. …", "a • b • c",
 * "✨ 50 g a ✨ 2 b") are split.
 */
internal object RecipeTextCleaner {

    private val urlRegex = Regex("https?://\\S+|www\\.\\S+", RegexOption.IGNORE_CASE)
    private val keycapRegex = Regex("(\\d)\\uFE0F?\\u20E3")
    private val hashtagRegex = Regex("(?<!\\S)#[\\p{L}\\p{N}_]+")
    private val mentionRegex = Regex("(?<!\\S)@[\\p{L}\\p{N}_.]+")
    private val inlineSeparatorRegex = Regex("\\s*[•▪◦●|]\\s*")
    private val inlineNumberingRegex = Regex("(?<=\\S)\\s+(?=(?:\\d{1,2}[.)]|(?:étape|etape|step)\\s*\\d{1,2}\\s*[:.)-])\\s+\\p{L})", RegexOption.IGNORE_CASE)
    private val numberMarkerRegex = Regex("(?:^|\\s)(?:\\d{1,2}[.)]|(?:étape|etape|step)\\s*\\d{1,2}\\s*[:.)-])\\s+\\p{L}", RegexOption.IGNORE_CASE)
    /** "190g oats" or "½ lemon", but not the "1. " of a numbered step. */
    private val quantifiedPartRegex = Regex("^\\s*(?:\\d++(?![.)]\\s)|[½¼¾⅓⅔]).*\\p{L}{3}")
    private val bulletRegex = Regex("^[-–—*·►▶→➔>✓✔☞+~]+\\s*")
    private val numberingRegex = Regex(
        "^(?:(?:étape|etape|step)\\s*\\d{1,2}\\s*[:.)\\-–]?\\s*|\\d{1,2}\\s*[.)]\\s+|\\d{1,2}\\s*/\\s+|\\d{1,2}\\s*[-–]\\s+(?=\\p{L}))",
        RegexOption.IGNORE_CASE
    )
    private val spacesRegex = Regex("[ \\t\\u00A0\\u202F]+")

    fun clean(text: String): CleanedText {
        val urls = mutableListOf<String>()
        val prepared = keycapRegex.replace(text.replace("\r\n", "\n").replace('\r', '\n')) { "${it.groupValues[1]}. " }
        val withoutUrls = urlRegex.replace(prepared) { match ->
            urls += match.value.trimEnd('.', ',', ')', ';', '!')
            " "
        }
        val lines = withoutUrls.lineSequence()
            .flatMap(::removeDecoration)
            .flatMap(::splitInlineLists)
            .mapNotNull(::cleanLine)
            .toList()
        return CleanedText(lines, urls)
    }

    /** The line without its emojis, or the parts between them when they are the bullets of a list of ingredients. */
    private fun removeDecoration(line: String): Sequence<String> {
        val withoutTags = mentionRegex.replace(hashtagRegex.replace(line, " "), " ")
        val parts = mutableListOf(StringBuilder())
        var index = 0
        while (index < withoutTags.length) {
            val codePoint = withoutTags.codePointAt(index)
            if (isDecoration(codePoint)) parts += StringBuilder() else parts.last().appendCodePoint(codePoint)
            index += Character.charCount(codePoint)
        }
        val written = parts.filter { it.isNotBlank() }
        val quantified = written.count { quantifiedPartRegex.containsMatchIn(it) }
        val isList = quantified >= 2 && quantified * 2 >= written.size
        return if (isList) written.asSequence().map { it.toString() } else sequenceOf(parts.joinToString(""))
    }

    /** Emojis and pictographs; "°", "½" and the letters they sit next to stay. */
    private fun isDecoration(codePoint: Int): Boolean {
        if (codePoint == 0xFE0F || codePoint == 0x200D || codePoint == 0x20E3) return true
        if (codePoint < 0x2000) return false
        val type = Character.getType(codePoint)
        return type == Character.OTHER_SYMBOL.toInt() || type == Character.MODIFIER_SYMBOL.toInt() ||
            type == Character.SURROGATE.toInt() || type == Character.PRIVATE_USE.toInt()
    }

    private fun splitInlineLists(line: String): Sequence<String> {
        val bySeparator = line.split(inlineSeparatorRegex)
        return bySeparator.asSequence().flatMap { part ->
            // Two markers at least: "Couper en 4. Ajouter…" holds a single one and stays whole.
            if (numberMarkerRegex.findAll(part).count() >= 2) {
                inlineNumberingRegex.split(part).asSequence()
            } else {
                sequenceOf(part)
            }
        }
    }

    private fun cleanLine(raw: String): CleanLine? {
        var text = spacesRegex.replace(raw, " ").trim()
        text = text.replace(bulletRegex, "")
        val numbering = numberingRegex.find(text)
        val numbered = numbering != null
        if (numbering != null) text = text.substring(numbering.range.last + 1)
        text = text.replace(bulletRegex, "").trim().trimEnd(',', ';', '-', '–').trim()
        if (text.none { it.isLetterOrDigit() }) return null
        return CleanLine(text, numbered)
    }
}
