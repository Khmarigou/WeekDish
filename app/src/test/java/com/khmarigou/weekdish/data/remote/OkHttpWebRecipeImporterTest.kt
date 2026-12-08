package com.khmarigou.weekdish.data.remote

import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.RecipeImportResult
import com.khmarigou.weekdish.domain.recipeimport.RecipeTextReader
import com.khmarigou.weekdish.domain.recipeimport.VideoPlatform
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import javax.net.ssl.SSLHandshakeException

class OkHttpWebRecipeImporterTest {

    private val textReader = RecipeTextReader(
        recipeRepository = mockk { every { observeRecipes() } returns flowOf(emptyList()) },
        settingsRepository = FakeAppSettingsRepository()
    )

    private val instagram = mockk<InstagramCaptionReader>()

    private fun importerAnswering(block: (Request) -> Response): OkHttpWebRecipeImporter {
        val client = mockk<OkHttpClient> {
            every { newCall(any()) } answers {
                val request = firstArg<Request>()
                mockk<Call> { every { execute() } answers { block(request) } }
            }
        }
        return OkHttpWebRecipeImporter(
            client, RecipeHtmlExtractor(), VideoPageExtractor(), FacebookPostExtractor(), textReader, instagram, Dispatchers.Unconfined
        )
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
            failure(importer.importFromUrl("https://www.threads.net/@chef/post/1"))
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

    private fun youTubePage(description: String) = """
        <html><script>var ytInitialPlayerResponse = {"videoDetails":{"videoId":"abc","title":"Pancakes moelleux | Recette facile #shorts",
        "shortDescription":"$description","thumbnail":{"thumbnails":[{"url":"https://i.ytimg.com/s.jpg"},{"url":"https://i.ytimg.com/l.jpg"}]}},"x":1};var y = {};</script></html>
    """.trimIndent()

    @Test
    fun `the description of a youtube video is read as a recipe`() = runTest {
        val page = youTubePage("""Ingrédients :\n300 g de farine\n3 œufs\n\nPréparation :\nMélanger la farine et les œufs.\nMa boutique : https://shop.example.com""")
        val importer = importerAnswering { response(it, 200, page) }

        val draft = (importer.importFromUrl("https://youtu.be/abc?si=tracking") as RecipeImportResult.Success).draft

        assertEquals("Pancakes moelleux", draft.title)
        assertEquals(listOf("300 g de farine", "3 œufs"), draft.rawIngredientLines)
        assertEquals(listOf("Mélanger la farine et les œufs."), draft.steps)
        assertEquals("https://i.ytimg.com/l.jpg", draft.imageUri)
        assertEquals("https://www.youtube.com/watch?v=abc", draft.sourceUrl)
    }

    @Test
    fun `the caption of a tiktok video is read with its lines and a clean source link`() = runTest {
        val page = """
            <html><script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">
            {"__DEFAULT_SCOPE__":{"webapp.video-detail":{"itemInfo":{"itemStruct":{"desc":"Crêpes 250 g de farine 4 œufs Mélanger.",
            "contents":[{"desc":"Crêpes 🥞"},{"desc":""},{"desc":"250 g de farine"},{"desc":"4 œufs"},{"desc":"Mélanger le tout."},{"desc":"#recette"}]}}}}}
            </script></html>
        """.trimIndent()
        var userAgent = ""
        val importer = importerAnswering {
            userAgent = it.header("User-Agent").orEmpty()
            response(it, 200, page)
        }

        val draft = (importer.importFromUrl("https://www.tiktok.com/@chef/video/1?_r=1") as RecipeImportResult.Success).draft

        assertEquals("Crêpes", draft.title)
        assertEquals(listOf("250 g de farine", "4 œufs"), draft.rawIngredientLines)
        assertEquals(listOf("Mélanger le tout."), draft.steps)
        assertEquals("https://www.tiktok.com/@chef/video/1", draft.sourceUrl)
        // The mobile page has no "contents", hence no line breaks.
        assertFalse(userAgent.contains("Mobile"))
    }

    @Test
    fun `a video without recipe and an unreadable video page are told apart`() = runTest {
        val presentation = importerAnswering {
            response(it, 200, youTubePage("""Les astuces du chef :\n1. Remuer au centre.\nAbonnez-vous !"""))
        }
        assertEquals(ImportFailureReason.NO_RECIPE_IN_VIDEO, failure(presentation.importFromUrl("https://youtu.be/abc")))

        val changedPage = importerAnswering { response(it, 200, "<html></html>") }
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(changedPage.importFromUrl("https://youtu.be/abc")))
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(changedPage.importFromUrl("https://vm.tiktok.com/x/")))

        val blocked = importerAnswering { response(it, 403) }
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(blocked.importFromUrl("https://vm.tiktok.com/x/")))
    }

    @Test
    fun `search keywords at the end of a youtube description are ignored`() {
        val post = VideoPageExtractor().extract(
            VideoPlatform.YOUTUBE,
            youTubePage("""3 œufs\nsel, poivre, cumin, paprika, curry, thym, ail\nrapide,recette rapide,goûter,gâteau,cookies,facile""")
        )
        assertEquals("3 œufs\nsel, poivre, cumin, paprika, curry, thym, ail", post?.description)
    }

    @Test
    fun `a short link to a tiktok photo post reads its caption from the video address`() = runTest {
        // Regression: the app shares vm.tiktok.com links, and a /photo/ page does not hold the caption.
        val captionPage = """
            <script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">{"__DEFAULT_SCOPE__":{"webapp.video-detail":{"itemInfo":{"itemStruct":
            {"imagePost":{"title":"Pâtes au pesto"},"contents":[{"desc":"Cuisson : 12 min"},{"desc":"200 g de pâtes"},{"desc":"50 g de pesto"},{"desc":"Cuire les pâtes."}]}}}}}</script>
        """.trimIndent()
        val importer = importerAnswering { request ->
            when (request.url.toString()) {
                "https://vm.tiktok.com/abc/" -> response(
                    request.newBuilder().url("https://www.tiktok.com/@chef/photo/42?_r=1&_t=x").build(),
                    200,
                    """<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__">{"__DEFAULT_SCOPE__":{}}</script>"""
                )
                "https://www.tiktok.com/@chef/video/42" -> response(request, 200, captionPage)
                else -> error("unexpected request ${request.url}")
            }
        }

        val draft = (importer.importFromUrl("https://vm.tiktok.com/abc/") as RecipeImportResult.Success).draft

        assertEquals("Pâtes au pesto", draft.title)
        assertEquals(listOf("200 g de pâtes", "50 g de pesto"), draft.rawIngredientLines)
        assertEquals("https://www.tiktok.com/@chef/photo/42", draft.sourceUrl)
    }

    @Test
    fun `the caption of an instagram post is read as a recipe`() = runTest {
        coEvery { instagram.readCaption("abc") } returns """
            Crêpes 🥞
            Ingrédients :
            250 g de farine
            4 œufs
            Préparation :
            Mélanger le tout.
        """.trimIndent()
        val importer = importerAnswering { error("no request expected") }

        val draft = (importer.importFromUrl("https://www.instagram.com/reel/abc/?igsh=x") as RecipeImportResult.Success).draft

        assertEquals("Crêpes", draft.title)
        assertEquals(listOf("250 g de farine", "4 œufs"), draft.rawIngredientLines)
        assertEquals(listOf("Mélanger le tout."), draft.steps)
        assertEquals("https://www.instagram.com/p/abc/", draft.sourceUrl)
    }

    @Test
    fun `instagram failures are told apart`() = runTest {
        val importer = importerAnswering { error("no request expected") }

        coEvery { instagram.readCaption("abc") } returns null
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(importer.importFromUrl("https://www.instagram.com/p/abc/")))

        coEvery { instagram.readCaption("abc") } returns "5 Cooking Tips from my aunt\nShe owned a bakery for 80 years."
        assertEquals(ImportFailureReason.NO_RECIPE_IN_VIDEO, failure(importer.importFromUrl("https://www.instagram.com/p/abc/")))

        coEvery { instagram.readCaption("abc") } throws IOException("offline")
        assertEquals(ImportFailureReason.NETWORK_ERROR, failure(importer.importFromUrl("https://www.instagram.com/p/abc/")))
    }

    @Test
    fun `a facebook share link is followed and its post read as a recipe`() = runTest {
        val page = """
            <link rel="canonical" href="https://www.facebook.com/chef/videos/crepes/1234567890/" />
            <script type="application/json" data-sjs>{"video":{"id":"1234567890"},
            "message":{"text":"Crêpes 🥞\n\nIngrédients :\n250 g de farine\n4 œufs\n\nPréparation :\nMélanger le tout.\n#recette"}}</script>
        """.trimIndent()
        val headers = mutableMapOf<String, String?>()
        val importer = importerAnswering { request ->
            listOf("Accept", "Sec-Fetch-Mode").forEach { headers[it] = request.header(it) }
            val reached = request.newBuilder().url("https://www.facebook.com/reel/1234567890/?rdid=x&share_url=y").build()
            response(reached, 200, page)
        }

        val draft = (importer.importFromUrl("https://www.facebook.com/share/r/abc/") as RecipeImportResult.Success).draft

        assertEquals("Crêpes", draft.title)
        assertEquals(listOf("250 g de farine", "4 œufs"), draft.rawIngredientLines)
        assertEquals(listOf("Mélanger le tout."), draft.steps)
        assertEquals("https://www.facebook.com/chef/videos/crepes/1234567890/", draft.sourceUrl)
        assertEquals(mapOf("Accept" to "text/html", "Sec-Fetch-Mode" to "navigate"), headers.toMap())
    }

    @Test
    fun `a private facebook post and a post without recipe are told apart`() = runTest {
        val privatePost = importerAnswering { response(it, 200, "<html><title>Facebook</title></html>") }
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(privatePost.importFromUrl("https://www.facebook.com/reel/1234567890")))

        val refused = importerAnswering { response(it, 400) }
        assertEquals(ImportFailureReason.SOCIAL_NETWORK, failure(refused.importFromUrl("https://fb.watch/abc/")))

        val recipeInComments = importerAnswering {
            response(it, 200, """<script type="application/json">{"id":"1234567890","message":{"text":"Recette en commentaire !"}}</script>""")
        }
        assertEquals(
            ImportFailureReason.NO_RECIPE_IN_VIDEO,
            failure(recipeInComments.importFromUrl("https://www.facebook.com/reel/1234567890"))
        )
    }

    @Test
    fun `the author and the comments link are removed from an instagram caption`() {
        val block = InstagramCaptionBlock(
            text = """
                chef

                Crêpes
                4 œufs
                Voir les 12 commentaires
            """.trimIndent(),
            author = "chef",
            comments = "Voir les 12 commentaires"
        )
        assertEquals(listOf("Crêpes", "4 œufs"), block.caption().lines())
    }
}
