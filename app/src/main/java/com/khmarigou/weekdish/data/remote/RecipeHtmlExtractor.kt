package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.core.units.IsoDurationParser
import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.net.URI

/**
 * Extracts recipe metadata from HTML documents:
 * Strategy 1 (preferred): schema.org/Recipe JSON-LD (object, array, or @graph).
 * Strategy 2 (fallback): schema.org/Recipe Microdata / HTML attributes.
 */
class RecipeHtmlExtractor {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun extract(html: String, sourceUrl: String): ImportedRecipeDraft? {
        if (html.isBlank()) return null
        val document = Jsoup.parse(html, sourceUrl)

        return extractFromJsonLd(document, sourceUrl)
            ?: extractFromMicrodata(document, sourceUrl)
    }

    private fun extractFromJsonLd(document: Document, sourceUrl: String): ImportedRecipeDraft? {
        val scripts = document.select("script[type=application/ld+json]")
        for (script in scripts) {
            val rawJson = script.data().trim()
            if (rawJson.isEmpty()) continue
            val root = runCatching { json.parseToJsonElement(rawJson) }.getOrNull() ?: continue
            val recipeObj = findRecipeObject(root) ?: continue
            val draft = mapJsonLdRecipe(recipeObj, document, sourceUrl)
            if (draft != null) return draft
        }
        return null
    }

    private fun findRecipeObject(element: JsonElement): JsonObject? = when (element) {
        is JsonObject -> {
            if (isRecipeType(element["@type"])) {
                element
            } else {
                element["@graph"]?.let(::findRecipeObject)
                    ?: element.values.firstNotNullOfOrNull(::findRecipeObject)
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull(::findRecipeObject)
        else -> null
    }

    private fun isRecipeType(typeElement: JsonElement?): Boolean = when (typeElement) {
        is JsonPrimitive -> typeElement.contentOrNull?.isSchemaRecipeType() == true
        is JsonArray -> typeElement.any {
            (it as? JsonPrimitive)?.contentOrNull?.isSchemaRecipeType() == true
        }
        else -> false
    }

    private fun String.isSchemaRecipeType(): Boolean {
        val normalized = trim().lowercase()
        return normalized == "recipe" || normalized.endsWith("/recipe")
    }

    private fun mapJsonLdRecipe(
        obj: JsonObject,
        document: Document,
        sourceUrl: String
    ): ImportedRecipeDraft? {
        val title = extractString(obj["name"]).cleanHtml()
        if (title.isEmpty()) return null

        val description = extractString(obj["description"]).cleanHtml()
        val ingredients = extractStringList(obj["recipeIngredient"] ?: obj["ingredients"])
            .map { it.cleanHtml() }
            .filter { it.isNotEmpty() }
        val steps = extractInstructions(obj["recipeInstructions"])
            .map { it.cleanHtml() }
            .filter { it.isNotEmpty() }

        if (ingredients.isEmpty() && steps.isEmpty()) return null

        val servings = parseYield(obj["recipeYield"]) ?: 4
        var prepMinutes = IsoDurationParser.parseMinutes(extractString(obj["prepTime"])) ?: 0
        val cookMinutes = IsoDurationParser.parseMinutes(extractString(obj["cookTime"])) ?: 0
        if (prepMinutes == 0 && cookMinutes == 0) {
            prepMinutes = IsoDurationParser.parseMinutes(extractString(obj["totalTime"])) ?: 0
        }

        val imageUri = extractImageUrl(obj["image"], sourceUrl)
            ?: extractOgImage(document, sourceUrl)

        return ImportedRecipeDraft(
            title = title,
            description = description,
            baseServings = servings,
            prepTimeMinutes = prepMinutes,
            cookTimeMinutes = cookMinutes,
            rawIngredientLines = ingredients,
            steps = steps,
            imageUri = imageUri,
            sourceUrl = sourceUrl
        )
    }

    private fun extractInstructions(element: JsonElement?): List<String> = when (element) {
        is JsonPrimitive -> element.contentOrNull
            ?.let { Parser.unescapeEntities(it, false) }
            ?.replace(lineBreakTagsRegex, "\n")
            ?.lineSequence()
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toList()
            .orEmpty()
        is JsonArray -> element.flatMap { extractInstructions(it) }
        is JsonObject -> {
            val nested = element["itemListElement"]?.let { extractInstructions(it) }.orEmpty()
            if (nested.isNotEmpty()) {
                nested
            } else {
                listOfNotNull(
                    extractString(element["text"]).takeIf { it.isNotBlank() }
                        ?: extractString(element["name"]).takeIf { it.isNotBlank() }
                )
            }
        }
        else -> emptyList()
    }

    private fun extractImageUrl(element: JsonElement?, baseUrl: String): String? = when (element) {
        is JsonPrimitive -> element.contentOrNull?.let { resolveUrl(it, baseUrl) }
        is JsonArray -> element.firstNotNullOfOrNull { extractImageUrl(it, baseUrl) }
        is JsonObject -> {
            val candidate = extractString(element["url"]).ifBlank {
                extractString(element["contentUrl"])
            }
            candidate.takeIf { it.isNotBlank() }?.let { resolveUrl(it, baseUrl) }
        }
        else -> null
    }

    private fun extractString(element: JsonElement?): String = when (element) {
        is JsonPrimitive -> element.contentOrNull.orEmpty()
        is JsonArray -> element.firstOrNull()?.let(::extractString).orEmpty()
        else -> ""
    }

    private fun extractStringList(element: JsonElement?): List<String> = when (element) {
        is JsonPrimitive -> element.contentOrNull?.let(::listOf).orEmpty()
        is JsonArray -> element.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        else -> emptyList()
    }

    private fun parseYield(element: JsonElement?): Int? {
        val raw = extractString(element)
        if (raw.isBlank()) return null
        val match = Regex("(\\d+)").find(raw) ?: return null
        return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
    }

    private fun extractFromMicrodata(document: Document, sourceUrl: String): ImportedRecipeDraft? {
        val scope = document.selectFirst("[itemtype*=schema.org/Recipe]") ?: document.body()
        val title = scope.selectFirst("[itemprop=name]")?.text()?.cleanHtml()
            ?: document.selectFirst("meta[property=og:title]")?.attr("content")?.cleanHtml()
            ?: return null
        if (title.isEmpty()) return null

        val ingredients = scope.select("[itemprop=recipeIngredient], [itemprop=ingredients]")
            .map { it.text().cleanHtml() }
            .filter { it.isNotEmpty() }

        val steps = extractMicrodataSteps(scope)
        if (ingredients.isEmpty() && steps.isEmpty()) return null

        val description = scope.selectFirst("[itemprop=description]")?.text()?.cleanHtml()
            ?: document.selectFirst("meta[property=og:description]")?.attr("content")?.cleanHtml()
            ?: ""
        val servings = scope.selectFirst("[itemprop=recipeYield]")?.let { el ->
            val raw = el.attr("content").ifBlank { el.text() }
            Regex("(\\d+)").find(raw)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
        } ?: 4

        val prepMinutes = extractMicrodataDuration(scope, "prepTime") ?: 0
        val cookMinutes = extractMicrodataDuration(scope, "cookTime") ?: 0

        val imageUri = scope.selectFirst("[itemprop=image]")?.let { el ->
            val raw = el.attr("content").ifBlank { el.attr("src") }.ifBlank { el.attr("href") }
            raw.takeIf { it.isNotBlank() }?.let { resolveUrl(it, sourceUrl) }
        } ?: extractOgImage(document, sourceUrl)

        return ImportedRecipeDraft(
            title = title,
            description = description,
            baseServings = servings,
            prepTimeMinutes = prepMinutes,
            cookTimeMinutes = cookMinutes,
            rawIngredientLines = ingredients,
            steps = steps,
            imageUri = imageUri,
            sourceUrl = sourceUrl
        )
    }

    private fun extractMicrodataSteps(scope: Element): List<String> {
        val instructionNodes = scope.select("[itemprop=recipeInstructions]")
        if (instructionNodes.isEmpty()) return emptyList()
        return instructionNodes.flatMap { node ->
            val stepTextNodes = node.select("[itemprop=text], li")
            if (stepTextNodes.isNotEmpty()) {
                stepTextNodes.map { it.text().cleanHtml() }
            } else {
                node.text().cleanHtml()
                    .lineSequence()
                    .map { it.trim() }
                    .toList()
            }
        }.filter { it.isNotEmpty() }
    }

    private fun extractMicrodataDuration(scope: Element, prop: String): Int? {
        val element = scope.selectFirst("[itemprop=$prop]") ?: return null
        val raw = element.attr("datetime")
            .ifBlank { element.attr("content") }
            .ifBlank { element.text() }
        return IsoDurationParser.parseMinutes(raw)
    }

    private fun extractOgImage(document: Document, baseUrl: String): String? {
        val raw = document.selectFirst("meta[property=og:image]")?.attr("content")?.trim()
            ?.takeIf { it.isNotEmpty() } ?: return null
        return resolveUrl(raw, baseUrl)
    }

    private fun resolveUrl(raw: String, baseUrl: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return runCatching {
            URI(baseUrl).resolve(trimmed).toString()
        }.getOrNull()
    }

    /**
     * Turns a JSON-LD or HTML fragment into plain text: decodes entities and drops tags such as
     * `<em>`, `<a>` or `<br>`. Repeated because some sites encode their markup twice (`&amp;lt;em&amp;gt;`).
     */
    private fun String.cleanHtml(): String {
        var text = this
        for (pass in 1..MAX_DECODING_PASSES) {
            val decoded = Jsoup.parse(text).text()
            if (decoded == text) break
            text = decoded
        }
        return text
            .replace('\u00A0', ' ')
            .replace(whitespaceRegex, " ")
            .trim()
    }

    private companion object {
        const val MAX_DECODING_PASSES = 3
        val whitespaceRegex = Regex("\\s+")
        // Tags that separate steps when a site puts all instructions in one string.
        val lineBreakTagsRegex = Regex("(?i)<br\\s*/?>|</p>|</li>")
    }
}
