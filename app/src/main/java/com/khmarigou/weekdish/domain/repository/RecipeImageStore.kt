package com.khmarigou.weekdish.domain.repository

/** Recipe photos taken with the camera or picked from the gallery, kept in the app's private storage. */
interface RecipeImageStore {

    /** Copies (and downsizes) the picture at [sourceUri]; returns the stored copy's uri, or null if unreadable. */
    suspend fun importImage(sourceUri: String): String?

    /** Deletes [imageUri] if it is a photo stored by the app; web images and other uris are left alone. */
    fun deleteIfOwned(imageUri: String?)

    /** A fresh uri the camera app can write the photo into, to be passed to [importImage] afterwards. */
    fun createCameraTarget(): String
}
