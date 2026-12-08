package com.khmarigou.weekdish.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pages reduced to the structure seen on facebook.com for each kind of post. */
class FacebookPostExtractorTest {

    private val extractor = FacebookPostExtractor()

    private fun page(vararg data: String, canonical: String? = null) = buildString {
        append("<html><head>")
        if (canonical != null) append("<link rel=\"canonical\" href=\"$canonical\" />")
        append("</head><body>")
        data.forEach { append("<script type=\"application/json\" data-content-len=\"1\" data-sjs>$it</script>") }
        append("</body></html>")
    }

    private fun textOf(html: String, url: String) = extractor.extract(html, url.toHttpUrl())?.text

    @Test
    fun `the next reels of the page are not taken for the requested one`() {
        val html = page(
            """{"video":{"id":"1000001"},"next":{"edges":[{"node":{"id":"UzpfS","post_id":"9000002","video":{"id":"1000002"},"message":{"text":"Autre reel"}}}]}}""",
            """{"data":{"video":{"id":"1000001","creation_story":{"id":"UzpfS","post_id":"9000001","video":{"id":"1000001"},"message":{"text":"Le bon reel"}}}}}"""
        )
        assertEquals("Le bon reel", textOf(html, "https://www.facebook.com/reel/1000001/?rdid=x"))
        assertNull(textOf(html, "https://www.facebook.com/reel/1000003/"))
    }

    @Test
    fun `a post addressed by an opaque id is found with its canonical link`() {
        val html = page(
            """{"related":[{"post_id":"2000002","message":{"text":"Recette similaire"}}]}""",
            """{"node":{"post_id":"2000001","comet_sections":{"content":{"story":{"id":"UzpfS","message":{"text":"Ma recette"}}}}}}""",
            canonical = "https://www.facebook.com/chef/posts/ma-recette/2000001/"
        )
        val post = extractor.extract(html, "https://www.facebook.com/permalink.php?story_fbid=pfbid02abc&id=3000001&rdid=x".toHttpUrl())

        assertEquals("Ma recette", post?.text)
        assertEquals("https://www.facebook.com/chef/posts/ma-recette/2000001/", post?.url)
    }

    @Test
    fun `a photo is found with the id of its address, kept without tracking`() {
        val html = page("""{"data":{"id":"4000001","message":{"text":"Crêpes\n4 œufs"}}}""")
        val post = extractor.extract(html, "https://www.facebook.com/photo/?fbid=4000001&set=a.1&rdid=x".toHttpUrl())

        assertEquals("Crêpes\n4 œufs", post?.text)
        assertEquals("https://www.facebook.com/photo/?fbid=4000001", post?.url)
    }

    @Test
    fun `a page without post or with broken data gives nothing`() {
        assertNull(textOf(page("""{"id":"5000001","message":{"text":"""), "https://www.facebook.com/reel/5000001"))
        assertNull(textOf(page("""{"id":"5000001","message":null}"""), "https://www.facebook.com/reel/5000001"))
        assertNull(textOf(page("""{"post_id":"5000001","message":{"text":"Une publication"}}"""), "https://www.facebook.com/chef"))
        assertNull(textOf("<script type=\"application/json\"", "https://www.facebook.com/reel/5000001"))
    }
}
