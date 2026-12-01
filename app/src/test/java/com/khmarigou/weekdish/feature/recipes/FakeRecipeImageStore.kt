package com.khmarigou.weekdish.feature.recipes

import com.khmarigou.weekdish.domain.repository.RecipeImageStore

/** Pretends to copy pictures into "stored://n" and records which photos were deleted. */
class FakeRecipeImageStore : RecipeImageStore {
    val imported = mutableListOf<String>()
    val deleted = mutableListOf<String>()
    var failImports = false
    private var counter = 0

    override suspend fun importImage(sourceUri: String): String? {
        if (failImports) return null
        imported += sourceUri
        counter += 1
        return "stored://$counter"
    }

    override fun deleteIfOwned(imageUri: String?) {
        // Web images are never owned; anything else stands for a photo stored by the app.
        if (imageUri != null && !imageUri.startsWith("http")) deleted += imageUri
    }

    override fun createCameraTarget(): String = "content://camera/capture.jpg"
}
