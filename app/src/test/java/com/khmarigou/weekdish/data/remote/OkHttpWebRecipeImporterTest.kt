package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import javax.net.ssl.SSLHandshakeException

class OkHttpWebRecipeImporterTest {

    private fun importerAnswering(block: (Request) -> Response): OkHttpWebRecipeImporter {
        val client = mockk<OkHttpClient> {
            every { newCall(any()) } answers {
                val request = firstArg<Request>()
                mockk<Call> { every { execute() } answers { block(request) } }
            }
        }
        return OkHttpWebRecipeImporter(client, RecipeHtmlExtractor(), Dispatchers.Unconfined)
    }

    private fun response(request: Request, code: Int, body: String = "") = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("status $code")
        .body(body.toResponseBody())
        .build()

    private fun failure(result: RecipeImportResult) = (result as RecipeImportResult.Failure).reason

    @Test
    fun `invalid url is rejected before any request`() = runTest {
        val importer = importerAnswering { error("no request expected") }
        assertEquals(ImportFailureReason.INVALID_URL, failure(importer.importFromUrl("pas une url")))
    }

    @Test
    fun `social network links are refused before any request`() = runTest {
        val importer = importerAnswering { error("no request expected") }
        assertEquals(
            ImportFailureReason.SOCIAL_NETWORK,
            failure(importer.importFromUrl("https://www.instagram.com/p/abc/"))
        )
    }

    @Test
    fun `http error, tls failure and network failure are told apart`() = runTest {
        val forbidden = importerAnswering { response(it, 403) }
        assertEquals(ImportFailureReason.HTTP_ERROR, failure(forbidden.importFromUrl("https://example.com/r")))

        // Regression: a wrong device date made TLS fail and was reported as a connection problem.
        val badCertificate = importerAnswering { throw SSLHandshakeException("certificate not yet valid") }
        assertEquals(
            ImportFailureReason.SECURE_CONNECTION_ERROR,
            failure(badCertificate.importFromUrl("https://example.com/r"))
        )

        val offline = importerAnswering { throw IOException("unreachable") }
        assertEquals(ImportFailureReason.NETWORK_ERROR, failure(offline.importFromUrl("https://example.com/r")))
    }

    @Test
    fun `scheme is added and a recipe page is parsed`() = runTest {
        val html = """
            <html><head><script type="application/ld+json">
            {"@type":"Recipe","name":"Crêpes","recipeIngredient":["250 g de farine"],"recipeInstructions":"Mélanger."}
            </script></head></html>
        """.trimIndent()
        var requestedUrl = ""
        val importer = importerAnswering {
            requestedUrl = it.url.toString()
            response(it, 200, html)
        }

        val result = importer.importFromUrl("example.com/crepes")

        assertEquals("https://example.com/crepes", requestedUrl)
        assertTrue(result is RecipeImportResult.Success)
        assertEquals("Crêpes", (result as RecipeImportResult.Success).draft.title)

        val empty = importerAnswering { response(it, 200, "<html><body>Rien</body></html>") }
        assertEquals(ImportFailureReason.NO_RECIPE_FOUND, failure(empty.importFromUrl("https://example.com/vide")))
    }
}
