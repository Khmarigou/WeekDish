package com.khmarigou.weekdish.data.local.mapper

import com.khmarigou.weekdish.data.local.entity.PantryItemEntity
import com.khmarigou.weekdish.data.local.relation.PantryItemWithIngredient
import com.khmarigou.weekdish.domain.model.PantryItem

fun PantryItemWithIngredient.toDomain(): PantryItem = PantryItem(
    id = pantryItem.id,
    ingredient = ingredient.toDomain(),
    quantity = pantryItem.quantity,
    unit = pantryItem.unit,
    expiryDate = pantryItem.expiryDate
)

fun PantryItem.toEntity(ingredientId: Long): PantryItemEntity = PantryItemEntity(
    id = id,
    ingredientId = ingredientId,
    quantity = quantity?.coerceAtLeast(0.0),
    unit = unit,
    expiryDate = expiryDate
)
