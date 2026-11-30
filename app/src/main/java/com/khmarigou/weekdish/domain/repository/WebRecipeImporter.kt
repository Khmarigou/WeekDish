package com.khmarigou.weekdish.domain.repository

import com.khmarigou.weekdish.domain.model.RecipeImportResult

interface WebRecipeImporter {
    suspend fun importFromUrl(url: String): RecipeImportResult
}
