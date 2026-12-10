package com.khmarigou.weekdish.data.share

import kotlinx.serialization.Serializable

/** Content of `recipe.json` in a shared `.weekdish` file. Versioned on its own, like backups. */
@Serializable
data class SharedRecipeFile(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val title: String,
    val description: String = "",
    val baseServings: Int = 4,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val tags: List<String> = emptyList(),
    /** One ingredient per line, as typed in the recipe form ("200 g de farine"). */
    val ingredients: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val sourceUrl: String? = null,
    /** Web image of an imported recipe, kept as a link. */
    val imageUrl: String? = null,
    /** Name of the photo entry in the archive, when the recipe has its own photo. */
    val photo: String? = null,
    /** Names of the step photo entries in the archive, by index in [steps]. Older apps ignore them. */
    val stepPhotos: Map<Int, String> = emptyMap()
) {
    companion object {
        const val FORMAT = "weekdish-recipe"
        const val CURRENT_VERSION = 1
    }
}
