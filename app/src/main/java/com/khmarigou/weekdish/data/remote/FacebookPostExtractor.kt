package com.khmarigou.weekdish.data.remote

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.parser.Parser

/** The text of a public Facebook post and its address without tracking parameters. */
data class FacebookPost(val text: String, val url: String)

/**
 * Reads the text of a public post in the data its page embeds. That page also holds other posts (next reels,
 * similar recipes), so a text is only taken when it carries the id of the requested post. Like the video
 * pages, this is not a public API: anything unexpected gives null.
 */
class FacebookPostExtractor {

    /** [pageUrl] is the address reached after the redirections of a share link. */
    fun extract(html: String, pageUrl: HttpUrl): FacebookPost? {
        // A page post is often addressed by an opaque "pfbid…": only the canonical link has its number.
        val canonicalUrl = canonicalRegex.find(html)?.groupValues?.get(1)
            ?.let { Parser.unescapeEntities(it, true) }
            ?.toHttpUrlOrNull()
        val postId = canonicalUrl?.let(::postIdOf) ?: postIdOf(pageUrl) ?: return null
        val text = embeddedData(html)
            .filter { postId in it && "\"message\"" in it }
            .mapNotNull { data -> runCatching { Json.parseToJsonElement(data) }.getOrNull() }
            .firstNotNullOfOrNull { findMessage(it, postId, enclosingIds = emptyList()) }
            ?: return null
        return FacebookPost(text, (canonicalUrl ?: withoutTracking(pageUrl)).toString())
    }

    private fun postIdOf(url: HttpUrl): String? =
        idParameters.firstNotNullOfOrNull { name -> url.queryParameter(name)?.takeIf(::isId) }
            ?: url.pathSegments.lastOrNull { it.isNotEmpty() }?.takeIf(::isId)

    private fun withoutTracking(url: HttpUrl): HttpUrl {
        val builder = url.newBuilder().query(null)
        addressParameters.forEach { name ->
            url.queryParameter(name)?.let { builder.addQueryParameter(name, it) }
        }
        return builder.build()
    }

    /** One block at a time: a page can weigh several megabytes, and the post is usually in the first ones. */
    private fun embeddedData(html: String): Sequence<String> = sequence {
        var position = html.indexOf(DATA_START)
        while (position >= 0) {
            val start = html.indexOf('>', position) + 1
            val end = html.indexOf(DATA_END, start)
            if (start == 0 || end < 0) break
            yield(html.substring(start, end))
            position = html.indexOf(DATA_START, end)
        }
    }

    /** The first message whose closest enclosing post, video or photo is [postId]. */
    private fun findMessage(element: JsonElement, postId: String, enclosingIds: List<String>): String? = when (element) {
        is JsonArray -> element.firstNotNullOfOrNull { findMessage(it, postId, enclosingIds) }
        is JsonObject -> {
            // A reel has two ids, the one of its post and the one of its video, which is in its address.
            val ids = listOfNotNull(element.id("post_id"), (element["video"] as? JsonObject)?.id("id"), element.id("id"))
                .ifEmpty { enclosingIds }
            val message = if (postId in ids) (element["message"] as? JsonObject)?.string("text") else null
            message?.takeIf { it.isNotBlank() }
                ?: element.values.firstNotNullOfOrNull { findMessage(it, postId, ids) }
        }
        is JsonPrimitive -> null
    }

    /** Other ids are encoded texts that name a part of the page, not a post. */
    private fun JsonObject.id(key: String): String? = string(key)?.takeIf(::isId)

    private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

    private fun isId(text: String): Boolean = text.length >= MIN_ID_LENGTH && text.all { it in '0'..'9' }

    private companion object {
        const val DATA_START = "<script type=\"application/json\""
        const val DATA_END = "</script>"
        const val MIN_ID_LENGTH = 6
        val canonicalRegex = Regex("<link rel=\"canonical\" href=\"([^\"]+)\"")

        /** The parameters that name a post: /photo/?fbid=…, /watch/?v=…, /permalink.php?story_fbid=…&id=<author>. */
        val idParameters = listOf("fbid", "v", "story_fbid")
        val addressParameters = idParameters + "id"
    }
}
