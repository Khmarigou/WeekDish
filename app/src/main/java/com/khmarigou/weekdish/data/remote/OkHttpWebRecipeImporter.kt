package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.recipeimport.RecipeLinks
import com.khmarigou.weekdish.domain.repository.WebRecipeImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import javax.net.ssl.SSLException

class OkHttpWebRecipeImporter(
    private val httpClient: OkHttpClient,
    private val htmlExtractor: RecipeHtmlExtractor,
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
        if (RecipeLinks.isSocialNetwork(normalizedUrl)) {
            return RecipeImportResult.Failure(ImportFailureReason.SOCIAL_NETWORK)
        }

        return withContext(ioDispatcher) {
            val request = Request.Builder()
                .url(httpUrl)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept-Language", "fr-FR,fr;q=0.9,en;q=0.5")
                .get()
                .build()

            val html = try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext RecipeImportResult.Failure(ImportFailureReason.HTTP_ERROR)
                    }
                    response.body.string()
                }
            } catch (_: SSLException) {
                return@withContext RecipeImportResult.Failure(ImportFailureReason.SECURE_CONNECTION_ERROR)
            } catch (_: IOException) {
                return@withContext RecipeImportResult.Failure(ImportFailureReason.NETWORK_ERROR)
            }

            val draft = htmlExtractor.extract(html, httpUrl.toString())
                ?: return@withContext RecipeImportResult.Failure(ImportFailureReason.NO_RECIPE_FOUND)

            RecipeImportResult.Success(draft)
        }
    }
}
