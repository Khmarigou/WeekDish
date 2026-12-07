package com.khmarigou.weekdish.domain.tags

import com.khmarigou.weekdish.domain.model.RecipeTag
import java.text.Collator

/** Rules on tag names: two names that only differ by case are the same tag. Pure Kotlin. */
object TagList {

    private val whitespaceRegex = Regex("\\s+")

    /** What the user typed, without leading, trailing or repeated spaces; empty when there is nothing left. */
    fun clean(raw: String): String = raw.trim().replace(whitespaceRegex, " ")

    /** The tag of [tags] that is the same as [name], as it is written there. */
    fun find(tags: Collection<String>, name: String): String? = tags.firstOrNull { it.equals(name, ignoreCase = true) }

    fun contains(tags: Collection<String>, name: String): Boolean = find(tags, name) != null

    /** [tags] followed by the [added] ones they do not have yet. */
    fun merge(tags: Collection<String>, added: Collection<String>): List<String> =
        (tags + added).map(::clean).filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

    fun remove(tags: Collection<String>, name: String): List<String> = tags.filterNot { it.equals(name, ignoreCase = true) }

    /** Replaces [from] by [to] in place; when both were there, a single [to] remains. */
    fun rename(tags: Collection<String>, from: String, to: String): List<String> = tags
        .map { if (it.equals(from, ignoreCase = true) || it.equals(to, ignoreCase = true)) to else it }
        .distinct()

    /** The [defaults] that [tags] no longer have. */
    fun missing(tags: Collection<String>, defaults: Collection<String>): List<String> =
        defaults.filterNot { contains(tags, it) }

    fun sorted(tags: Collection<String>): List<String> = tags.sortedWith(alphabetical())

    /** Every tag of [library] or carried by a recipe, in alphabetical order; [tagsByRecipe] is keyed by recipe id. */
    fun withCounts(library: Collection<String>, tagsByRecipe: Map<Long, Collection<String>>): List<RecipeTag> {
        val counts = tagsByRecipe.values
            .flatMap { tags -> tags.map { it.lowercase() }.distinct() }
            .groupingBy { it }
            .eachCount()
        return sorted(merge(library, tagsByRecipe.values.flatten()))
            .map { RecipeTag(name = it, recipeCount = counts[it.lowercase()] ?: 0) }
    }

    /** Follows the language, so that "Économique" comes before "Fête" and not after "Végétarien". */
    private fun alphabetical(): Comparator<String> {
        val collator = Collator.getInstance()
        return Comparator { a, b -> collator.compare(a, b) }
    }
}
