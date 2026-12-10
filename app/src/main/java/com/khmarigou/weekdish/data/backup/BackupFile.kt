package com.khmarigou.weekdish.data.backup

import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.entity.PantryItemEntity
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingCheckEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingRemovedEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingManualItemEntity
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Serialized snapshot of every user table. Mirrors the Room entities but is versioned on its own,
 * so the file format stays stable when the database schema evolves.
 */
@Serializable
data class BackupFile(
    val format: String = FORMAT,
    val version: Int = CURRENT_VERSION,
    val exportedAt: String,
    val ingredients: List<IngredientDto> = emptyList(),
    val recipes: List<RecipeDto> = emptyList(),
    val recipeIngredients: List<RecipeIngredientDto> = emptyList(),
    val recipeSteps: List<RecipeStepDto> = emptyList(),
    val recipeTags: List<RecipeTagDto> = emptyList(),
    val pantryItems: List<PantryItemDto> = emptyList(),
    val mealPlanWeeks: List<MealPlanWeekDto> = emptyList(),
    val plannedMeals: List<PlannedMealDto> = emptyList(),
    val shoppingChecks: List<ShoppingCheckDto> = emptyList(),
    val shoppingManualItems: List<ShoppingManualItemDto> = emptyList(),
    /** Absent from backups made before lines could be removed: defaults to none. */
    val shoppingRemoved: List<ShoppingRemovedDto> = emptyList(),
    val excludedTags: List<String> = emptyList(),
    /** Tags kept by the user; null when never edited, or in backups made before tags could be managed. */
    val tagLibrary: List<String>? = null
) {
    companion object {
        const val FORMAT = "weekdish-backup"
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class IngredientDto(val id: Long, val name: String, val normalizedName: String, val defaultUnit: String)

@Serializable
data class RecipeDto(
    val id: Long,
    val title: String,
    val description: String,
    val baseServings: Int,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val imageUri: String? = null,
    val sourceUrl: String? = null
)

@Serializable
data class RecipeIngredientDto(
    val id: Long,
    val recipeId: Long,
    val ingredientId: Long,
    val quantity: Double? = null,
    val unit: String,
    val note: String? = null,
    val position: Int
)

@Serializable
data class RecipeStepDto(
    val id: Long,
    val recipeId: Long,
    val position: Int,
    val instruction: String,
    val imageUri: String? = null
)

@Serializable
data class RecipeTagDto(val recipeId: Long, val tag: String)

@Serializable
data class PantryItemDto(
    val id: Long,
    val ingredientId: Long,
    val quantity: Double? = null,
    val unit: String,
    val expiryEpochDay: Long? = null
)

@Serializable
data class MealPlanWeekDto(val weekStartEpochDay: Long, val defaultServings: Int, val selectedSlots: String)

@Serializable
data class PlannedMealDto(
    val id: Long,
    val weekStartEpochDay: Long,
    val dayOfWeek: Int,
    val mealType: String,
    val recipeId: Long,
    val servingsOverride: Int? = null,
    val locked: Boolean
)

@Serializable
data class ShoppingCheckDto(val weekStartEpochDay: Long, val itemKey: String)

@Serializable
data class ShoppingRemovedDto(val weekStartEpochDay: Long, val itemKey: String, val quantity: Double? = null)

@Serializable
data class ShoppingManualItemDto(
    val id: Long,
    val weekStartEpochDay: Long,
    val name: String,
    val quantity: Double? = null,
    val unit: String,
    val checked: Boolean
)

private fun unitOf(name: String): MeasurementUnit =
    runCatching { MeasurementUnit.valueOf(name) }.getOrDefault(MeasurementUnit.NONE)

fun IngredientEntity.toDto() = IngredientDto(id, name, normalizedName, defaultUnit.name)
fun IngredientDto.toEntity() = IngredientEntity(id, name, normalizedName, unitOf(defaultUnit))

fun RecipeEntity.toDto() =
    RecipeDto(id, title, description, baseServings, prepTimeMinutes, cookTimeMinutes, imageUri, sourceUrl)
fun RecipeDto.toEntity() =
    RecipeEntity(id, title, description, baseServings, prepTimeMinutes, cookTimeMinutes, imageUri, sourceUrl)

fun RecipeIngredientEntity.toDto() =
    RecipeIngredientDto(id, recipeId, ingredientId, quantity, unit.name, note, position)
fun RecipeIngredientDto.toEntity() =
    RecipeIngredientEntity(id, recipeId, ingredientId, quantity, unitOf(unit), note, position)

fun RecipeStepEntity.toDto() = RecipeStepDto(id, recipeId, position, instruction, imageUri)
fun RecipeStepDto.toEntity() = RecipeStepEntity(id, recipeId, position, instruction, imageUri)

fun RecipeTagEntity.toDto() = RecipeTagDto(recipeId, tag)
fun RecipeTagDto.toEntity() = RecipeTagEntity(recipeId, tag)

fun PantryItemEntity.toDto() = PantryItemDto(id, ingredientId, quantity, unit.name, expiryDate?.toEpochDay())
fun PantryItemDto.toEntity() =
    PantryItemEntity(id, ingredientId, quantity, unitOf(unit), expiryEpochDay?.let(LocalDate::ofEpochDay))

fun MealPlanWeekEntity.toDto() = MealPlanWeekDto(weekStartEpochDay, defaultServings, selectedSlots)
fun MealPlanWeekDto.toEntity() = MealPlanWeekEntity(weekStartEpochDay, defaultServings, selectedSlots)

fun PlannedMealEntity.toDto() =
    PlannedMealDto(id, weekStartEpochDay, dayOfWeek, mealType, recipeId, servingsOverride, locked)
fun PlannedMealDto.toEntity() =
    PlannedMealEntity(id, weekStartEpochDay, dayOfWeek, mealType, recipeId, servingsOverride, locked)

fun ShoppingCheckEntity.toDto() = ShoppingCheckDto(weekStartEpochDay, itemKey)
fun ShoppingCheckDto.toEntity() = ShoppingCheckEntity(weekStartEpochDay, itemKey)
fun ShoppingRemovedEntity.toDto() = ShoppingRemovedDto(weekStartEpochDay, itemKey, quantity)
fun ShoppingRemovedDto.toEntity() = ShoppingRemovedEntity(weekStartEpochDay, itemKey, quantity)

fun ShoppingManualItemEntity.toDto() =
    ShoppingManualItemDto(id, weekStartEpochDay, name, quantity, unit.name, checked)
fun ShoppingManualItemDto.toEntity() =
    ShoppingManualItemEntity(id, weekStartEpochDay, name, quantity, unitOf(unit), checked)
