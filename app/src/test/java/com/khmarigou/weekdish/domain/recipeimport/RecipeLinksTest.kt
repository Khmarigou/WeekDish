package com.khmarigou.weekdish.domain.recipeimport

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeLinksTest {

    @Test
    fun `a lone link or a link in a short sentence is imported from the web`() {
        assertEquals("https://www.marmiton.org/tarte", RecipeLinks.linkToImport("https://www.marmiton.org/tarte"))
        assertEquals(
            "https://example.com/r",
            RecipeLinks.linkToImport("Découvre la recette Tarte aux pommes sur Example : https://example.com/r.")
        )
    }

    @Test
    fun `a recipe text containing a link is read as text`() {
        assertNull(RecipeLinks.linkToImport("Crêpes\n250 g de farine\nPlus d'idées sur https://example.com"))
        assertNull(RecipeLinks.linkToImport("Deux liens https://a.fr et https://b.fr"))
        assertNull(RecipeLinks.linkToImport("200 g de farine, 3 oeufs"))
    }

    @Test
    fun `social networks are recognised whatever the subdomain`() {
        assertTrue(RecipeLinks.isSocialNetwork("https://www.instagram.com/p/abc/?igsh=1"))
        assertTrue(RecipeLinks.isSocialNetwork("https://www.threads.net/@chef/post/1"))
        assertFalse(RecipeLinks.isSocialNetwork("https://www.marmiton.org/recettes"))
        assertFalse(RecipeLinks.isSocialNetwork("https://notinstagram.com/p"))
    }

    @Test
    fun `video sites are recognised from full, mobile and short links`() {
        assertEquals(VideoPlatform.YOUTUBE, RecipeLinks.videoPlatform("https://www.youtube.com/shorts/abc?feature=share"))
        assertEquals(VideoPlatform.YOUTUBE, RecipeLinks.videoPlatform("youtu.be/abc"))
        assertEquals(VideoPlatform.TIKTOK, RecipeLinks.videoPlatform("https://vm.tiktok.com/xyz/"))
        assertFalse(RecipeLinks.isSocialNetwork("https://www.tiktok.com/@chef/video/1"))
        assertNull(RecipeLinks.videoPlatform("https://www.instagram.com/reel/abc/"))
        assertNull(RecipeLinks.videoPlatform("https://notyoutube.com/watch"))
    }

    @Test
    fun `facebook links are recognised from full, mobile and short links`() {
        assertTrue(RecipeLinks.isFacebook("https://www.facebook.com/share/r/abc/?mibextid=x"))
        assertTrue(RecipeLinks.isFacebook("m.facebook.com/story.php?story_fbid=1&id=2"))
        assertTrue(RecipeLinks.isFacebook("https://fb.watch/abc/"))
        assertFalse(RecipeLinks.isSocialNetwork("https://www.facebook.com/reel/1"))
        assertFalse(RecipeLinks.isFacebook("https://notfacebook.com/reel/1"))
    }

    @Test
    fun `the code of an instagram post is read from every form of link`() {
        assertEquals("DV1q_W-8E", RecipeLinks.instagramPostCode("https://www.instagram.com/reel/DV1q_W-8E/?igsh=abc"))
        assertEquals("abc", RecipeLinks.instagramPostCode("instagram.com/p/abc"))
        assertEquals("abc", RecipeLinks.instagramPostCode("https://www.instagram.com/chef/reel/abc/"))
        assertNull(RecipeLinks.instagramPostCode("https://www.instagram.com/chef/"))
        assertNull(RecipeLinks.instagramPostCode("https://example.com/?u=instagram.com/p/abc"))
    }
}
