package com.khmarigou.weekdish.data.share

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Recipe file opened from another app (messaging, file manager), waiting for the recipe list to import it. */
class IncomingRecipeFiles {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun offer(uri: String) {
        _pending.value = uri
    }

    /** Returns the waiting file, if any, and forgets it so it is imported only once. */
    fun consume(): String? {
        val uri = _pending.value
        _pending.value = null
        return uri
    }
}
