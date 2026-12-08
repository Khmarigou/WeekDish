package com.khmarigou.weekdish.core.web

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import java.io.File

/**
 * Closes the WebView and erases what the visited sites left in the app: cookies, site storage and cache.
 * Must replace [WebView.destroy] everywhere, as Android keeps this data from one WebView to the next.
 */
fun WebView.destroyAndForget() {
    stopLoading()
    clearCache(true)
    destroy()
    WebStorage.getInstance().deleteAllData()
    val cookies = CookieManager.getInstance()
    cookies.removeAllCookies { cookies.flush() }
}

/**
 * Deletes the files of the WebViews, for when the app was killed before [destroyAndForget]. Only safe at
 * startup, before the first WebView of the process is created.
 */
fun deleteWebViewFiles(context: Context) {
    File(context.dataDir, "app_webview").deleteRecursively()
    File(context.cacheDir, "WebView").deleteRecursively()
}
