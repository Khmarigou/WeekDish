package com.khmarigou.weekdish.core.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class WebViewDataTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `closing a web view removes the cookies of the visited sites`() {
        val cookies = CookieManager.getInstance()
        cookies.setCookie("https://www.google.com", "NID=1")
        assertTrue(cookies.hasCookies())

        WebView(context).destroyAndForget()

        assertFalse(cookies.hasCookies())
    }

    @Test
    fun `startup cleaning deletes the web view files and nothing else`() {
        val cookieFile = File(context.dataDir, "app_webview/Default/Cookies").apply {
            parentFile?.mkdirs()
            writeText("x")
        }
        val cacheFile = File(context.cacheDir, "WebView/Default/HTTP Cache/0").apply {
            parentFile?.mkdirs()
            writeText("x")
        }
        val photo = File(context.filesDir, "recipe_images/1.jpg").apply {
            parentFile?.mkdirs()
            writeText("x")
        }

        deleteWebViewFiles(context)

        assertFalse(cookieFile.exists())
        assertFalse(cacheFile.exists())
        assertTrue(photo.exists())
    }
}
