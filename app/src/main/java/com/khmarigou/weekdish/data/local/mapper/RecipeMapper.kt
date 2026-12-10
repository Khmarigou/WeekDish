package com.khmarigou.weekdish.data.local.mapper

import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.relation.RecipeIngredientWithIngredient
import com.khmarigou.weekdish.data.local.relation.RecipeWithDetails
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep

fun IngredientEntity.toDomain(): Ingredient = Ingredient(
    id = id,
    name = name,
    normalizedName = normalizedName,
    defaultUnit = defaultUnit
)

fun RecipeIngredientWithIngredient.toDomain(): RecipeIngredient = RecipeIngredient(
    id = recipeIngredient.id,
    ingredient = ingredient.toDomain(),
    quantity = recipeIngredient.quantity,
    unit = recipeIngredient.unit,
    note = recipeIngredient.note
)

fun RecipeStepEntity.toDomain(): RecipeStep = RecipeStep(
    id = id,
    position = position,
    instruction = instruction,
    imageUri = imageUri
)

fun RecipeWithDetails.toDomain(): Recipe = Recipe(
    id = recipe.id,
    title = recipe.title,
    description = recipe.description,
    baseServings = recipe.baseServings,
    prepTimeMinutes = recipe.prepTimeMinutes,
    cookTimeMinutes = recipe.cookTimeMinutes,
    tags = tags.map { it.tag }.sortedBy { it.lowercase() },
    ingredients = ingredients
        .sortedBy { it.recipeIngredient.position }
        .map { it.toDomain() },
    steps = steps
        .sortedBy { it.position }
        .map { it.toDomain() },
    imageUri = recipe.imageUri,
    sourceUrl = recipe.sourceUrl
)

fun Recipe.toEntity(): RecipeEntity = RecipeEntity(
    id = id,
    title = title.trim(),
    description = description.trim(),
    baseServings = baseServings.coerceAtLeast(1),
    prepTimeMinutes = prepTimeMinutes.coerceAtLeast(0),
    cookTimeMinutes = cookTimeMinutes.coerceAtLeast(0),
    imageUri = imageUri,
    sourceUrl = sourceUrl
)
