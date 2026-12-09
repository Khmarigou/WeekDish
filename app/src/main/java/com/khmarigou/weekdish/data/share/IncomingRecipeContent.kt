package com.khmarigou.weekdish.data.share

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What another app handed over to WeekDish: a file (`.weekdish` or text) or a shared text or link. */
sealed interface IncomingRecipe {
    data class File(val uri: String) : IncomingRecipe

    /** Several files shared at once, saved without a preview. */
    data class Files(val uris: List<String>) : IncomingRecipe

    /** [subject] is the title some apps send along with the text, such as a note title. */
    data class Text(val text: String, val subject: String? = null) : IncomingRecipe
}

/** Content received from another app, waiting for the recipe list to import it. */
class IncomingRecipeContent {
    private val _pending = MutableStateFlow<IncomingRecipe?>(null)
    val pending: StateFlow<IncomingRecipe?> = _pending.asStateFlow()

    fun offer(content: IncomingRecipe) {
        _pending.value = content
    }

    /** Returns the waiting content, if any, and forgets it so it is imported only once. */
    fun consume(): IncomingRecipe? {
        val content = _pending.value
        _pending.value = null
        return content
    }
}
