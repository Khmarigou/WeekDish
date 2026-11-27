package com.khmarigou.weekdish.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity

data class RecipeIngredientWithIngredient(
    @Embedded val recipeIngredient: RecipeIngredientEntity,
    @Relation(
        parentColumn = "ingredientId",
        entityColumn = "id"
    )
    val ingredient: IngredientEntity
)

data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        entity = RecipeIngredientEntity::class,
        parentColumn = "id",
        entityColumn = "recipeId"
    )
    val ingredients: List<RecipeIngredientWithIngredient>,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipeId"
    )
    val steps: List<RecipeStepEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipeId"
    )
    val tags: List<RecipeTagEntity>
)
