package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.recipeimport.RecipeLinks
import com.khmarigou.weekdish.domain.recipeimport.RecipeTextReader
import com.khmarigou.weekdish.domain.recipeimport.VideoPlatform
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.net.ssl.SSLException

class OkHttpWebRecipeImporter(
    private val httpClient: OkHttpClient,
    private val htmlExtractor: RecipeHtmlExtractor,
    private val videoExtractor: VideoPageExtractor,
    private val facebookExtractor: FacebookPostExtractor,
    private val textReader: RecipeTextReader,
    private val instagramCaptionReader: InstagramCaptionReader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : WebRecipeImporter {

    override suspend fun importFromUrl(url: String): RecipeImportResult {
        val normalizedUrl = url.trim().let { raw ->
            if (raw.startsWith("http://", ignoreCase = true) ||
                raw.startsWith("https://", ignoreCase = true)
            ) {
                raw
            } else if (raw.contains('.')) {
                "https://$raw"
            } else {
                raw
            }
        }
        val httpUrl = normalizedUrl.toHttpUrlOrNull()
            ?: return RecipeImportResult.Failure(ImportFailureReason.INVALID_URL)
        val instagramPostCode = RecipeLinks.instagramPostCode(normalizedUrl)
        if (instagramPostCode == null && RecipeLinks.isSocialNetwork(normalizedUrl)) {
            return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        }

        val videoPlatform = RecipeLinks.videoPlatform(normalizedUrl)

        return withContext(ioDispatcher) {
            try {
                when {
                    instagramPostCode != null -> importInstagramPost(instagramPostCode)
                    videoPlatform != null -> importVideo(videoPlatform, httpUrl)
                    RecipeLinks.isFacebook(normalizedUrl) -> importFacebookPost(httpUrl)
                    else -> importRecipePage(httpUrl)
                }
            } catch (_: SSLException) {
                RecipeImportResult.Failure(ImportFailureReason.SECURE_CONNECTION_ERROR)
            } catch (_: IOException) {
                RecipeImportResult.Failure(ImportFailureReason.NETWORK_ERROR)
            }
        }
    }

    /** [url] is the address reached after the redirections. */
    private class Page(val url: HttpUrl, val html: String)

    /** Returns null when the site answers with an error status. */
    private fun fetch(url: HttpUrl, userAgent: String, extraHeaders: Map<String, String> = emptyMap()): Page? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept-Language", "fr-FR,fr;q=0.9,en;q=0.5")
            .apply { extraHeaders.forEach { (name, value) -> header(name, value) } }
            .get()
            .build()
        return httpClient.newCall(request).execute().use { response ->
            if (response.isSuccessful) Page(response.request.url, response.body.string()) else null
        }
    }

    private fun importRecipePage(url: HttpUrl): RecipeImportResult {
        val page = fetch(url, MOBILE_USER_AGENT)
            ?: return RecipeImportResult.Failure(ImportFailureReason.HTTP_ERROR)
        val draft = htmlExtractor.extract(page.html, url.toString())
            ?: return RecipeImportResult.Failure(ImportFailureReason.NO_RECIPE_FOUND)
        return RecipeImportResult.Success(draft)
    }

    private suspend fun importVideo(platform: VideoPlatform, url: HttpUrl): RecipeImportResult {
        val sharedPage = fetch(url, DESKTOP_USER_AGENT)
        val captionUrl = sharedPage?.url?.let { RecipeLinks.tikTokCaptionUrl(it.toString()) }?.toHttpUrlOrNull()
        val page = if (captionUrl != null) fetch(captionUrl, DESKTOP_USER_AGENT) else sharedPage
        if (sharedPage == null || page == null) {
            return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        }
        return readVideo(platform, page.html, sharedPage.url)
    }

    private suspend fun readVideo(platform: VideoPlatform, html: String, pageUrl: HttpUrl): RecipeImportResult {
        val post = videoExtractor.extract(platform, html)
            ?: return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        return readPost(post, fallbackUrl = pageUrl.newBuilder().query(null).build().toString())
    }

    private suspend fun importFacebookPost(url: HttpUrl): RecipeImportResult {
        val post = fetch(url, DESKTOP_USER_AGENT, FACEBOOK_HEADERS)
            ?.let { page -> facebookExtractor.extract(page.html, page.url) }
            ?: return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        return readPost(
            // The picture is left out: like the covers of TikTok, its address expires.
            VideoPost(title = null, description = videoExtractor.withoutPromotion(post.text)),
            fallbackUrl = post.url
        )
    }

    private suspend fun importInstagramPost(postCode: String): RecipeImportResult {
        val caption = instagramCaptionReader.readCaption(postCode)
            ?: return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        return readPost(
            VideoPost(title = null, description = videoExtractor.withoutPromotion(caption)),
            fallbackUrl = "https://www.instagram.com/p/$postCode/"
        )
    }

    private suspend fun readPost(post: VideoPost, fallbackUrl: String): RecipeImportResult {
        val draft = textReader.read(post.description, suggestedTitle = post.title)
            // With fewer ingredients, the text is only the author presenting the post ("5 cooking tips…").
            ?.takeIf { it.rawIngredientLines.size >= MIN_POST_INGREDIENTS }
            ?: return RecipeImportResult.Failure(ImportFailureReason.NO_RECIPE_IN_VIDEO)
        return RecipeImportResult.Success(
            draft.copy(
                imageUri = post.imageUrl,
                // Shared links carry tracking parameters, and the links in a description lead elsewhere.
                sourceUrl = post.canonicalUrl ?: fallbackUrl
            )
        )
    }

    private companion object {
        const val MIN_POST_INGREDIENTS = 2

        /** Without them, Facebook answers with an error or a page that does not hold the text of the post. */
        val FACEBOOK_HEADERS = mapOf("Accept" to "text/html", "Sec-Fetch-Mode" to "navigate")

        const val MOBILE_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

        /** The mobile page of TikTok gives the caption without its line breaks, which the text parser needs. */
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
