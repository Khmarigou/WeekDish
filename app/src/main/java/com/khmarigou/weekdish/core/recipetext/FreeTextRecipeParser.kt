package com.khmarigou.weekdish.core.recipetext

import com.khmarigou.weekdish.core.recipetext.RecipeTextLexicon.Section
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import com.khmarigou.weekdish.domain.model.ingredientMatchKey

/**
 * Reads a recipe written as free text (a pasted caption, a note, a message) without understanding it:
 * each line is scored on clues (quantity, unit, cooking verb, length…), headings are used when present,
 * and otherwise the ingredients are taken as the block that comes before the steps. The result is a
 * draft for the editable preview, never saved as is.
 */
object FreeTextRecipeParser {

    private enum class Label { INGREDIENT, STEP, DESCRIPTION, DROP }

    private class Item(val line: CleanLine, val section: Section?, val evidence: LineEvidence) {
        var label: Label = Label.DROP
    }

    private val inlineSplitRegex = Regex("\\s*[;]\\s*|,\\s+|\\s+(?:et|and|\\+|[-–])\\s+", RegexOption.IGNORE_CASE)
    private val sentenceSplitRegex = Regex("(?<=[.!?])\\s+(?=\\p{Lu})")
    private val groupLabelRegex = Regex("^(?:pour|for)\\s+(?:la|le|les|l['’]|un|une|the|a)\\b", RegexOption.IGNORE_CASE)
    private const val LONG_STEP_WORDS = 25
    private const val MAX_TITLE_WORDS = 12

    /**
     * Returns null when the text holds neither an ingredient nor a step. [suggestedTitle] (the subject of
     * a shared text) wins over a title found in the text; [knownIngredients] are names already used in the
     * app, which help to recognise an ingredient written without a quantity.
     */
    fun parse(
        text: String,
        suggestedTitle: String? = null,
        knownIngredients: Set<String> = emptySet(),
        defaultServings: Int = 4
    ): ImportedRecipeDraft? {
        val known = knownIngredients.map(::ingredientMatchKey).toSet()
        val cleaned = RecipeTextCleaner.clean(text)
        var metadata = RecipeMetadata()
        val items = mutableListOf<Item>()
        var section: Section? = null

        fun addContent(line: CleanLine) {
            val evidence = RecipeLineClassifier.evaluate(line, known)
            if (RecipeTextLexicon.isSocial(line.text) && !evidence.strongIngredient) return
            if (RecipeTextLexicon.isClosing(line.text)) return
            items += Item(line, section, evidence)
        }

        for (line in cleaned.lines) {
            val match = RecipeMetadataExtractor.extract(line.text)
            metadata = metadata.mergedWith(match.metadata)
            val foundMetadata = match.metadata != RecipeMetadata()
            val rest = if (foundMetadata) {
                match.remainder.trim { !it.isLetterOrDigit() && it != '(' && it != '½' }
            } else {
                line.text
            }
            if (foundMetadata && rest.count { it.isLetter() } < 3) continue
            val header = RecipeTextLexicon.sectionHeader(rest)
            if (header != null) {
                section = when {
                    header.first != Section.RECIPE -> header.first
                    hasListedIngredients(items, known) -> Section.STEPS
                    // Same as an ingredients heading without a steps heading: the steps are found by their clues.
                    else -> Section.INGREDIENTS
                }
                if (header.second.isNotBlank()) addContent(CleanLine(header.second))
                continue
            }
            addContent(if (foundMetadata) CleanLine(rest, line.numbered) else line)
        }

        val title = takeTitle(items, suggestedTitle, known)
        label(items)

        val ingredients = items.filter { it.label == Label.INGREDIENT }
            .flatMap { splitInlineIngredients(it.line.text, known) }
            .map { it.trimEnd('.', ',', ';', ':').trim() }
            .filter { it.isNotEmpty() }
        val stepItems = items.filter { it.label == Label.STEP }
        val steps = stepItems.flatMap { splitLongStep(it.line.text) }
        val fromSteps = StepIngredientExtractor.extract(steps, ingredients, known)
        // A message such as "Tu viens dîner ce soir ?" has no ingredient and no instruction: not a recipe.
        val hasInstruction = stepItems.any { it.evidence.startsLikeStep || it.line.numbered || it.section == Section.STEPS }
        if (ingredients.isEmpty() && fromSteps.isEmpty() && !hasInstruction) return null
        return ImportedRecipeDraft(
            title = title,
            description = items.filter { it.label == Label.DESCRIPTION }.joinToString("\n") { it.line.text },
            baseServings = metadata.servings ?: defaultServings,
            prepTimeMinutes = metadata.prepMinutes ?: 0,
            cookTimeMinutes = metadata.cookMinutes ?: 0,
            rawIngredientLines = ingredients + fromSteps,
            steps = steps,
            sourceUrl = cleaned.urls.firstOrNull()
        )
    }

    private fun hasListedIngredients(items: List<Item>, known: Set<String>): Boolean =
        items.withIndex().any { (index, item) ->
            item.section == Section.INGREDIENTS ||
                item.evidence.strongIngredient && item.evidence.quantified ||
                // The first line may be a dish named after its ingredient ("Couscous").
                index > 0 && RecipeTextLexicon.isExactlyKnownIngredient(item.line.text, known)
        }

    /** The suggested title, or the first line when it reads like a name: short, no quantity, no verb. */
    private fun takeTitle(items: MutableList<Item>, suggestedTitle: String?, known: Set<String>): String {
        val first = items.firstOrNull()
        val suggested = suggestedTitle?.trim().orEmpty()
        if (suggested.isNotEmpty()) {
            if (first != null && RecipeTextLexicon.normalize(first.line.text) == RecipeTextLexicon.normalize(suggested)) {
                items.removeAt(0)
            }
            return suggested
        }
        if (first == null || first.section != null || first.line.numbered) return ""
        val words = first.line.text.split(' ').count { it.isNotBlank() }
        val parsedName = IngredientParser.parseLine(first.line.text)?.name.orEmpty()
        val looksLikeTitle = !first.evidence.quantified &&
            !first.evidence.startsLikeStep &&
            !RecipeTextLexicon.isExactlyKnownIngredient(parsedName, known) &&
            words <= MAX_TITLE_WORDS
        if (!looksLikeTitle) return ""
        items.removeAt(0)
        return first.line.text.trimEnd(' ', ':', '.', '!').trim()
    }

    private fun label(items: List<Item>) {
        val hasIngredientHeader = items.any { it.section == Section.INGREDIENTS }
        val hasStepHeader = items.any { it.section == Section.STEPS }

        val beforeHeaders = items.takeWhile { it.section == null }
        when {
            hasIngredientHeader -> beforeHeaders.forEach { it.label = Label.DESCRIPTION }
            hasStepHeader -> beforeHeaders.forEach { it.label = Label.INGREDIENT }
            else -> cut(beforeHeaders)
        }
        val ingredientSection = items.filter { it.section == Section.INGREDIENTS }
        // Without a steps heading, the steps are written right after the ingredients, under their heading.
        if (hasStepHeader) ingredientSection.forEach { it.label = Label.INGREDIENT } else cut(ingredientSection)
        items.filter { it.section == Section.STEPS }.forEach { it.label = Label.STEP }
        items.filter { it.section == Section.NOTES }.forEach { it.label = Label.DESCRIPTION }

        items.filter { it.label == Label.INGREDIENT && isGroupLabel(it) }.forEach { it.label = Label.DROP }
        // Lines before the first real ingredient ("Une recette facile que j'adore") describe the recipe.
        if (!hasIngredientHeader) {
            for (item in items) {
                if (item.label == Label.DROP) continue
                if (item.label != Label.INGREDIENT || item.evidence.strongIngredient) break
                item.label = Label.DESCRIPTION
            }
        }
    }

    private fun cut(run: List<Item>) {
        val cut = RecipeLineClassifier.bestCut(run.map { it.evidence.balance })
        run.forEachIndexed { index, item -> item.label = if (index < cut) Label.INGREDIENT else Label.STEP }
    }

    /** "Pour la pâte :", "For the sauce": a heading inside the ingredients, not an ingredient. */
    private fun isGroupLabel(item: Item): Boolean {
        if (item.evidence.strongIngredient && !item.line.text.endsWith(':')) return false
        val text = item.line.text
        return text.endsWith(':') || groupLabelRegex.containsMatchIn(text)
    }

    /** "200 g de farine, 3 œufs et 50 cl de lait" becomes three lines, but "200 g de farine, tamisée" stays one. */
    private fun splitInlineIngredients(line: String, known: Set<String>): List<String> {
        val parts = line.split(inlineSplitRegex).map { it.trim() }.filter { part -> part.any { it.isLetter() } }
        if (parts.size < 2) return listOf(line)
        val quantified = parts.count { IngredientParser.parseLine(it)?.quantity != null }
        val allKnown = parts.all { part ->
            IngredientParser.parseLine(part)?.let { RecipeTextLexicon.isKnownIngredient(it.name, known) } == true
        }
        return if (quantified >= 2 && quantified >= parts.size - 1 || allKnown) parts else listOf(line)
    }

    private fun splitLongStep(step: String): List<String> {
        val words = step.split(' ').count { it.isNotBlank() }
        if (words <= LONG_STEP_WORDS) return listOf(step)
        return step.split(sentenceSplitRegex).map { it.trim() }.filter { it.isNotEmpty() }
    }
}
