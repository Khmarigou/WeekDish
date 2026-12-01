package com.khmarigou.weekdish.domain.donation

/**
 * The Ko-fi page where donations are made, outside the app. Donations unlock nothing, which keeps them
 * outside Google Play's billing (peer-to-peer tips).
 */
object DonationLink {
    const val URL = "https://ko-fi.com/lucapolicastro"

    private const val PLACEHOLDER_MARKER = "REMPLACER"

    /** While the link is provisional, the app shows no donation button and no reminder. */
    fun isConfigured(url: String = URL): Boolean = url.startsWith("https://") && PLACEHOLDER_MARKER !in url
}
