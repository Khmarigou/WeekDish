package com.khmarigou.weekdish.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.repository.RoomPantryRepository
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class PantryDaoAndMigrationTest {

    private lateinit var context: Context
    private lateinit var database: WeekDishDatabase
    private lateinit var repository: RoomPantryRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomPantryRepository(database, database.pantryDao(), database.ingredientDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private fun pantryItem(
        name: String,
        quantity: Double?,
        unit: MeasurementUnit,
        expiry: LocalDate? = null
    ) = PantryItem(
        ingredient = Ingredient(name = name, defaultUnit = unit),
        quantity = quantity,
        unit = unit,
        expiryDate = expiry
    )

    @Test
    fun `migration 3 to 4 creates pantry table and drops app_meta`() = runTest {
        val dbName = "migration_3_to_4_test.db"
        context.deleteDatabase(dbName)

        val v3Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.MIGRATION_1_2.migrate(db)
                    WeekDishDatabase.MIGRATION_2_3.migrate(db)
                    db.execSQL(
                        "INSERT INTO `ingredients` (`id`, `name`, `normalizedName`, `defaultUnit`) VALUES (1, 'Farine', 'farine', 'GRAM')"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v3Config).use { helper ->
            helper.writableDatabase.close()
        }

        // Room validates the migrated schema against the v4 entities when the database opens.
        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val migratedRepo = RoomPantryRepository(migratedDb, migratedDb.pantryDao(), migratedDb.ingredientDao())
            migratedRepo.addItem(pantryItem("farine", 500.0, MeasurementUnit.GRAM))

            val items = migratedRepo.observePantry().first()
            assertEquals(1, items.size)
            assertEquals(1L, items.single().ingredient.id)
            assertEquals("Farine", items.single().ingredient.name)

            migratedDb.openHelper.readableDatabase
                .query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'app_meta'")
                .use { cursor -> assertFalse(cursor.moveToFirst()) }
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `addItem merges compatible units and keeps other lines separate`() = runTest {
        val flourId = repository.addItem(pantryItem("Farine", 1.0, MeasurementUnit.KILOGRAM))
        val mergedId = repository.addItem(pantryItem("farine", 200.0, MeasurementUnit.GRAM))
        repository.addItem(pantryItem("Œufs", 6.0, MeasurementUnit.PIECE))
        repository.addItem(pantryItem("Farine", 1.0, MeasurementUnit.KILOGRAM, expiry = LocalDate.of(2027, 1, 10)))

        assertEquals(flourId, mergedId)
        val items = repository.observePantry().first()
        assertEquals(3, items.size)

        val flourLines = items.filter { it.ingredient.name == "Farine" }
        assertEquals(2, flourLines.size)
        val undated = flourLines.single { it.expiryDate == null }
        assertEquals(1.2, requireNotNull(undated.quantity), 0.0001)
        assertEquals(MeasurementUnit.KILOGRAM, undated.unit)
        assertEquals(LocalDate.of(2027, 1, 10), flourLines.single { it.expiryDate != null }.expiryDate)
    }

    @Test
    fun `pantry reuses recipe ingredient catalog and supports update and delete`() = runTest {
        val recipeRepository = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
        recipeRepository.saveRecipe(
            Recipe(
                title = "Crêpes",
                ingredients = listOf(
                    RecipeIngredient(ingredient = Ingredient(name = "Lait"), quantity = 50.0, unit = MeasurementUnit.CENTILITER)
                )
            )
        )
        val recipeIngredientId = recipeRepository.observeRecipes().first().single().ingredients.single().ingredient.id

        val itemId = repository.addItem(pantryItem("lait", 1.0, MeasurementUnit.LITER))
        val stored = repository.observePantry().first().single()
        assertEquals(recipeIngredientId, stored.ingredient.id)

        repository.updateItem(stored.copy(quantity = 0.5, expiryDate = LocalDate.of(2026, 12, 20)))
        val updated = repository.observePantry().first().single()
        assertEquals(itemId, updated.id)
        assertEquals(0.5, requireNotNull(updated.quantity), 0.0001)
        assertEquals(LocalDate.of(2026, 12, 20), updated.expiryDate)

        repository.deleteItem(itemId)
        assertTrue(repository.observePantry().first().isEmpty())
    }
}
