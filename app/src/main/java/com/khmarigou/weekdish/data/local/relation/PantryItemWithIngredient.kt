package com.khmarigou.weekdish.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.PantryItemEntity

data class PantryItemWithIngredient(
    @Embedded val pantryItem: PantryItemEntity,
    @Relation(
        parentColumn = "ingredientId",
        entityColumn = "id"
    )
    val ingredient: IngredientEntity
)
