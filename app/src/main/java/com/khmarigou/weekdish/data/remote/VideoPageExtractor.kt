package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.domain.recipeimport.VideoPlatform
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import org.jsoup.Jsoup

/** What the author wrote about a video. On TikTok, only photo posts may have a [title]. */
data class VideoPost(
    val title: String?,
    val description: String,
    val imageUrl: String? = null,
    val canonicalUrl: String? = null
)

/**
 * Reads the description of a video in the data its page embeds for its own player. These pages are not a
 * public API and may change: anything unexpected gives null, and the user is told to copy the text.
 */
class VideoPageExtractor {

    fun extract(platform: VideoPlatform, html: String): VideoPost? = when (platform) {
        VideoPlatform.YOUTUBE -> extractYouTube(html)
        VideoPlatform.TIKTOK -> extractTikTok(html)
    }

    private fun extractYouTube(html: String): VideoPost? {
        val details = jsonObjectAfter(html, "\"videoDetails\":") ?: return null
        val description = details.string("shortDescription") ?: return null
        val thumbnails = details.child("thumbnail")?.get("thumbnails") as? JsonArray
        return VideoPost(
            title = details.string("title")?.let(::cleanTitle),
            description = withoutPromotion(description),
            // Thumbnails are listed from the smallest to the largest.
            imageUrl = (thumbnails?.lastOrNull() as? JsonObject)?.string("url"),
            canonicalUrl = details.string("videoId")?.let { "https://www.youtube.com/watch?v=$it" }
        )
    }

    private fun extractTikTok(html: String): VideoPost? {
        val data = Jsoup.parse(html).getElementById("__UNIVERSAL_DATA_FOR_REHYDRATION__")?.data() ?: return null
        val scope = parseObject(data)?.child("__DEFAULT_SCOPE__") ?: return null
        val item = scope.child("webapp.video-detail")?.child("itemInfo")?.child("itemStruct") ?: return null
        // "desc" holds the caption on a single line; "contents" keeps the lines the author wrote.
        val lines = (item["contents"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.string("desc") }
        val description = lines.joinToString("\n").ifBlank { item.string("desc") } ?: return null
        // The cover is left out: its address expires after a few hours.
        return VideoPost(
            title = item.child("imagePost")?.string("title")?.let(::cleanTitle),
            description = withoutPromotion(description)
        )
    }

    /**
     * Drops what surrounds the recipe in a description: links to a shop or other networks, and the
     * "recipe,easy recipe,quick recipe" keywords written for the search engine.
     */
    private fun withoutPromotion(description: String): String = description.lineSequence()
        .filterNot { line -> linkRegex.containsMatchIn(line) || keywordRegex.findAll(line).count() >= MIN_KEYWORDS }
        .joinToString("\n")

    /** "PANCAKES MOELLEUX 🥞 | Recette facile #shorts" becomes "PANCAKES MOELLEUX". */
    private fun cleanTitle(title: String): String? = title
        .replace(hashtagRegex, " ")
        .substringBefore(" | ")
        .replace(emojiRegex, " ")
        .replace(spacesRegex, " ")
        .trim(' ', '.')
        .takeIf { cleaned -> cleaned.any { it.isLetter() } }

    /** The object starting right after [marker], in a script that goes on after it. */
    private fun jsonObjectAfter(text: String, marker: String): JsonObject? {
        val markerIndex = text.indexOf(marker)
        if (markerIndex < 0) return null
        val start = markerIndex + marker.length
        if (text.getOrNull(start) != '{') return null
        var depth = 0
        var inString = false
        var index = start
        while (index < text.length) {
            val char = text[index]
            when {
                inString && char == '\\' -> index++
                char == '"' -> inString = !inString
                inString -> Unit
                char == '{' -> depth++
                char == '}' -> if (--depth == 0) return parseObject(text.substring(start, index + 1))
            }
            index++
        }
        return null
    }

    private fun parseObject(text: String): JsonObject? =
        runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject

    private fun JsonObject.child(key: String): JsonObject? = get(key) as? JsonObject

    private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    private fun JsonArray?.orEmpty(): List<JsonElement> = this ?: emptyList()

    private companion object {
        const val MIN_KEYWORDS = 5
        val linkRegex = Regex("https?://|www\\.", RegexOption.IGNORE_CASE)
        val keywordRegex = Regex(",(?=[\\p{L}#])")
        val hashtagRegex = Regex("#[\\p{L}\\p{N}_]+")
        val emojiRegex = Regex("[\\p{So}\\p{Cs}\\p{Sk}\\uFE0F\\u200D]+")
        val spacesRegex = Regex("\\s+")
    }
}
