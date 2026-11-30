package com.khmarigou.weekdish.data.backup

import androidx.room.withTransaction
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.local.dao.BackupDao
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Clock
import java.time.Instant

class RoomBackupRepository(
    private val database: WeekDishDatabase,
    private val backupDao: BackupDao,
    private val plannerPreferences: PlannerPreferencesRepository,
    private val clock: Clock
) : BackupRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override suspend fun exportJson(): String {
        val excludedTags = plannerPreferences.observeExcludedTags().first().sorted()
        val backup = database.withTransaction {
            BackupFile(
                exportedAt = Instant.now(clock).toString(),
                ingredients = backupDao.ingredients().map { it.toDto() },
                recipes = backupDao.recipes().map { it.toDto() },
                recipeIngredients = backupDao.recipeIngredients().map { it.toDto() },
                recipeSteps = backupDao.recipeSteps().map { it.toDto() },
                recipeTags = backupDao.recipeTags().map { it.toDto() },
                pantryItems = backupDao.pantryItems().map { it.toDto() },
                mealPlanWeeks = backupDao.mealPlanWeeks().map { it.toDto() },
                plannedMeals = backupDao.plannedMeals().map { it.toDto() },
                shoppingChecks = backupDao.shoppingChecks().map { it.toDto() },
                shoppingManualItems = backupDao.shoppingManualItems().map { it.toDto() },
                excludedTags = excludedTags
            )
        }
        return json.encodeToString(BackupFile.serializer(), backup)
    }

    override suspend fun importJson(json: String) {
        val backup = try {
            this.json.decodeFromString(BackupFile.serializer(), json)
        } catch (e: SerializationException) {
            throw InvalidBackupException("Not a readable WeekDish backup", e)
        } catch (e: IllegalArgumentException) {
            throw InvalidBackupException("Not a readable WeekDish backup", e)
        }
        if (backup.format != BackupFile.FORMAT) {
            throw InvalidBackupException("Unknown file format: ${backup.format}")
        }
        if (backup.version > BackupFile.CURRENT_VERSION) {
            throw InvalidBackupException("Backup made by a newer version (${backup.version})")
        }

        try {
            database.withTransaction { replaceAll(backup) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Broken references or duplicate ids: the transaction is rolled back, current data stays.
            throw InvalidBackupException("Inconsistent backup content", e)
        }
        plannerPreferences.setExcludedTags(backup.excludedTags.toSet())
    }

    private suspend fun replaceAll(backup: BackupFile) {
        // Children before parents, then parents before children, to satisfy foreign keys.
        backupDao.clearShoppingManualItems()
        backupDao.clearShoppingChecks()
        backupDao.clearPlannedMeals()
        backupDao.clearMealPlanWeeks()
        backupDao.clearPantryItems()
        backupDao.clearRecipeTags()
        backupDao.clearRecipeSteps()
        backupDao.clearRecipeIngredients()
        backupDao.clearRecipes()
        backupDao.clearIngredients()

        backupDao.insertIngredients(backup.ingredients.map { it.toEntity() })
        backupDao.insertRecipes(backup.recipes.map { it.toEntity() })
        backupDao.insertRecipeIngredients(backup.recipeIngredients.map { it.toEntity() })
        backupDao.insertRecipeSteps(backup.recipeSteps.map { it.toEntity() })
        backupDao.insertRecipeTags(backup.recipeTags.map { it.toEntity() })
        backupDao.insertPantryItems(backup.pantryItems.map { it.toEntity() })
        backupDao.insertMealPlanWeeks(backup.mealPlanWeeks.map { it.toEntity() })
        backupDao.insertPlannedMeals(backup.plannedMeals.map { it.toEntity() })
        backupDao.insertShoppingChecks(backup.shoppingChecks.map { it.toEntity() })
        backupDao.insertShoppingManualItems(backup.shoppingManualItems.map { it.toEntity() })
    }
}
