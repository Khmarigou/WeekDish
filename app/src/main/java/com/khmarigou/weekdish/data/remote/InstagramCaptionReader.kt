package com.khmarigou.weekdish.data.remote

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.khmarigou.weekdish.core.web.destroyAndForget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import kotlin.coroutines.resume

interface InstagramCaptionReader {
    /**
     * The caption of the public post [postCode], or null when Instagram does not show it (private or
     * deleted post, changed page).
     * @throws IOException when the page cannot be loaded.
     */
    suspend fun readCaption(postCode: String): String?
}

/** The caption block as displayed: the author, the caption, then the link to the comments. */
@Serializable
internal data class InstagramCaptionBlock(val text: String, val author: String, val comments: String) {
    fun caption(): String = text.trim().removePrefix(author.trim()).trim().removeSuffix(comments.trim()).trim()
}

/**
 * Opens the page Instagram offers to show a post on other sites in a WebView that is never displayed: its
 * HTML is empty until its scripts have run, so a plain request is not enough.
 */
class WebViewInstagramCaptionReader(private val context: Context) : InstagramCaptionReader {

    @SuppressLint("SetJavaScriptEnabled")
    override suspend fun readCaption(postCode: String): String? = withContext(Dispatchers.Main) {
        var loadFailed = false
        val webView = WebView(context)
        try {
            webView.settings.javaScriptEnabled = true
            webView.settings.domStorageEnabled = true
            webView.settings.blockNetworkImage = true
            webView.webViewClient = object : WebViewClient() {
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) loadFailed = true
                }
            }
            // The page only lays out its text in a view that has a size.
            webView.measure(
                View.MeasureSpec.makeMeasureSpec(VIEW_WIDTH, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(VIEW_HEIGHT, View.MeasureSpec.EXACTLY)
            )
            webView.layout(0, 0, VIEW_WIDTH, VIEW_HEIGHT)
            webView.loadUrl("https://www.instagram.com/p/$postCode/embed/captioned/")
            withTimeoutOrNull(TIMEOUT_MILLIS) {
                var block: InstagramCaptionBlock? = null
                while (block == null) {
                    delay(POLL_MILLIS)
                    if (loadFailed) throw IOException("Instagram page not loaded")
                    block = webView.readBlock()
                }
                block.caption()
            }
        } finally {
            webView.destroyAndForget()
        }
    }

    private suspend fun WebView.readBlock(): InstagramCaptionBlock? {
        val result = suspendCancellableCoroutine { continuation ->
            evaluateJavascript(CAPTION_SCRIPT) { if (continuation.isActive) continuation.resume(it) }
        }
        return runCatching { Json.decodeFromString<InstagramCaptionBlock?>(result) }.getOrNull()
    }

    private companion object {
        const val VIEW_WIDTH = 1080
        const val VIEW_HEIGHT = 1920
        const val TIMEOUT_MILLIS = 15_000L
        const val POLL_MILLIS = 300L

        val CAPTION_SCRIPT = """
            (function () {
              var block = document.querySelector('.Caption');
              if (!block) return null;
              var textOf = function (selector) {
                var element = block.querySelector(selector);
                return element ? element.innerText : '';
              };
              return {text: block.innerText, author: textOf('.CaptionUsername'), comments: textOf('.CaptionComments')};
            })()
        """.trimIndent()
    }
}
