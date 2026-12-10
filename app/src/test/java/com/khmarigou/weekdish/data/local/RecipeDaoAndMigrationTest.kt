package com.khmarigou.weekdish.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipeDaoAndMigrationTest {

    private lateinit var context: Context
    private lateinit var database: WeekDishDatabase
    private lateinit var repository: RoomRecipeRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            WeekDishDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        repository = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `migration 1 to latest creates and migrates recipe schema cleanly`() = runTest {
        val dbName = "migration_1_to_latest_test.db"
        context.deleteDatabase(dbName)

        val v1Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    db.execSQL("INSERT INTO `app_meta` (`key`, `value`) VALUES ('init', '1')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v1Config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val migratedRepo = RoomRecipeRepository(migratedDb, migratedDb.recipeDao(), migratedDb.ingredientDao())
            val id = migratedRepo.saveRecipe(Recipe(title = "Salade test"))
            assertEquals("Salade test", migratedRepo.observeRecipe(id).first()?.title)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 9 to 10 keeps the steps and gives them an empty photo`() = runTest {
        val dbName = "migration_9_to_10_test.db"
        context.deleteDatabase(dbName)

        val v9Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.ALL_MIGRATIONS.filter { it.endVersion <= 9 }.forEach { it.migrate(db) }
                    db.execSQL(
                        "INSERT INTO recipes (id, title, description, baseServings, prepTimeMinutes, cookTimeMinutes) " +
                            "VALUES (1, 'Gratin', '', 4, 0, 0)"
                    )
                    db.execSQL("INSERT INTO recipe_steps (recipeId, position, instruction) VALUES (1, 1, 'Couper.')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v9Config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = RoomRecipeRepository(migratedDb, migratedDb.recipeDao(), migratedDb.ingredientDao())
            val gratin = requireNotNull(repo.observeRecipe(1L).first())
            assertEquals(listOf(RecipeStep(gratin.steps.single().id, 1, "Couper.", null)), gratin.steps)

            repo.saveRecipe(
                gratin.copy(steps = gratin.steps + RecipeStep(position = 2, instruction = "", imageUri = "file:///p.jpg"))
            )
            assertEquals(
                listOf(null, "file:///p.jpg"),
                requireNotNull(repo.observeRecipe(1L).first()).steps.map { it.imageUri }
            )
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 2 to 3 drops ingredient category column while keeping recipe data`() = runTest {
        val dbName = "migration_2_to_3_test.db"
        context.deleteDatabase(dbName)

        val v2Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.MIGRATION_1_2.migrate(db)
                    db.execSQL(
                        "INSERT INTO `ingredients` (`id`, `name`, `normalizedName`, `category`, `defaultUnit`) VALUES (1, 'Farine', 'farine', 'GROCERY', 'GRAM')"
                    )
                    db.execSQL(
                        "INSERT INTO `recipes` (`id`, `title`, `description`, `baseServings`, `prepTimeMinutes`, `cookTimeMinutes`, `imageUri`, `sourceUrl`) VALUES (1, 'Crêpes', '', 4, 10, 15, NULL, NULL)"
                    )
                    db.execSQL(
                        "INSERT INTO `recipe_ingredients` (`id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`) VALUES (1, 1, 1, 250.0, 'GRAM', NULL, 0)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        FrameworkSQLiteOpenHelperFactory().create(v2Config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val migratedRepo = RoomRecipeRepository(migratedDb, migratedDb.recipeDao(), migratedDb.ingredientDao())
            val loaded = requireNotNull(migratedRepo.observeRecipe(1L).first())
            assertEquals("Crêpes", loaded.title)
            assertEquals("Farine", loaded.ingredients.first().ingredient.name)
            assertEquals(250.0, requireNotNull(loaded.ingredients.first().quantity), 0.001)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `save update and delete recipe preserves normalized ingredients and tags`() = runTest {
        val recipe = Recipe(
            title = "Omelette aux herbes",
            description = "Rapide et simple",
            baseServings = 2,
            prepTimeMinutes = 5,
            cookTimeMinutes = 5,
            tags = listOf("Rapide", "Mon tag perso"),
            ingredients = listOf(
                RecipeIngredient(
                    ingredient = Ingredient(name = "Œufs"),
                    quantity = 4.0,
                    unit = MeasurementUnit.PIECE
                ),
                RecipeIngredient(
                    ingredient = Ingredient(name = "Sel"),
                    quantity = null,
                    unit = MeasurementUnit.PINCH,
                    note = "au goût"
                )
            ),
            steps = listOf(
                RecipeStep(position = 1, instruction = "Battre les œufs."),
                RecipeStep(position = 2, instruction = "Cuire à la poêle.")
            )
        )

        val id = repository.saveRecipe(recipe)
        val loaded = requireNotNull(repository.observeRecipe(id).first())
        assertEquals("Omelette aux herbes", loaded.title)
        assertEquals(2, loaded.ingredients.size)
        assertNull(loaded.ingredients[1].quantity)
        assertEquals(listOf("Mon tag perso", "Rapide"), loaded.tags)

        val updated = loaded.copy(
            title = "Omelette complète",
            tags = listOf("Brunch"),
            ingredients = listOf(
                RecipeIngredient(
                    ingredient = Ingredient(name = "oeufs"),
                    quantity = 6.0,
                    unit = MeasurementUnit.PIECE
                )
            )
        )
        repository.saveRecipe(updated)

        val reloaded = requireNotNull(repository.observeRecipe(id).first())
        assertEquals("Omelette complète", reloaded.title)
        assertEquals(listOf("Brunch"), reloaded.tags)
        assertEquals(1, reloaded.ingredients.size)
        assertEquals(6.0, requireNotNull(reloaded.ingredients.first().quantity), 0.001)

        val allTags = repository.observeAllTags().first()
        assertEquals(listOf("Brunch"), allTags)

        repository.deleteRecipe(id)
        assertNull(repository.observeRecipe(id).first())
    }

    @Test
    fun `deleting several recipes removes only those, with their children`() = runTest {
        val ids = listOf("Crêpes", "Gaufres", "Tarte").map { title ->
            repository.saveRecipe(
                Recipe(
                    title = title,
                    tags = listOf("Dessert"),
                    ingredients = listOf(
                        RecipeIngredient(ingredient = Ingredient(name = "farine"), quantity = 250.0, unit = MeasurementUnit.GRAM)
                    ),
                    steps = listOf(RecipeStep(position = 1, instruction = "Mélanger"))
                )
            )
        }

        repository.deleteRecipes(listOf(ids[0], ids[2], ids[0]))

        assertEquals(listOf("Gaufres"), repository.observeRecipes().first().map { it.title })
        val kept = requireNotNull(repository.observeRecipe(ids[1]).first())
        assertEquals(1, kept.ingredients.size)
        assertEquals(1, kept.steps.size)
        assertEquals(listOf("Dessert"), repository.observeAllTags().first())
    }
}
