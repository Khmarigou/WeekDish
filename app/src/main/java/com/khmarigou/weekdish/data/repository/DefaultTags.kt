package com.khmarigou.weekdish.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import com.khmarigou.weekdish.R
import java.util.Locale

/** Tags offered until the user edits the list, in the app language. */
fun interface DefaultTags {
    fun names(): List<String>
}

class ResourceDefaultTags(private val context: Context) : DefaultTags {

    // Only matters to app bundles split by language: the app is published as an APK holding every language.
    @SuppressLint("AppBundleLocaleChanges")
    override fun names(): List<String> {
        // Before Android 13 the application context keeps the device language, whatever the app language is.
        val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.getDefault()) }
        val localized = context.createConfigurationContext(configuration)
        return labels.map(localized::getString)
    }

    private companion object {
        val labels = listOf(
            R.string.tag_quick,
            R.string.tag_healthy,
            R.string.tag_vegetarian,
            R.string.tag_party,
            R.string.tag_budget,
            R.string.tag_comfort
        )
    }
}
