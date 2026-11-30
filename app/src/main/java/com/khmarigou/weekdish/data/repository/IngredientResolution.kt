package com.khmarigou.weekdish.data.repository

import com.khmarigou.weekdish.data.local.dao.IngredientDao
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.normalizeIngredientName

/**
 * Returns the id of the catalog ingredient matching [ingredient]'s normalized name, creating it if needed.
 * Must run inside the caller's transaction so lookup and insert stay atomic.
 */
internal suspend fun IngredientDao.resolveOrInsert(ingredient: Ingredient): Long {
    val displayName = ingredient.name.trim()
    val normalized = normalizeIngredientName(displayName)
    findByNormalizedName(normalized)?.let { return it.id }
    return insert(
        IngredientEntity(
            name = displayName,
            normalizedName = normalized,
            defaultUnit = ingredient.defaultUnit
        )
    )
}
