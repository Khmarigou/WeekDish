package com.khmarigou.weekdish.feature.recipes

import androidx.annotation.StringRes
import com.khmarigou.weekdish.R
import com.khmarigou.weekdish.domain.model.ImportFailureReason

/** User-facing message for a failed web import, shared by the link dialog and the web search screen. */
@StringRes
internal fun ImportFailureReason.messageRes(): Int = when (this) {
    ImportFailureReason.INVALID_URL -> R.string.import_error_invalid_url
    ImportFailureReason.NETWORK_ERROR -> R.string.import_error_network
    ImportFailureReason.HTTP_ERROR -> R.string.import_error_http
    ImportFailureReason.SECURE_CONNECTION_ERROR -> R.string.import_error_secure_connection
    ImportFailureReason.NO_RECIPE_FOUND -> R.string.import_error_no_recipe
    ImportFailureReason.SOCIAL_NETWORK -> R.string.import_error_social_network
    ImportFailureReason.NO_RECIPE_IN_VIDEO -> R.string.import_error_no_recipe_in_video
}
