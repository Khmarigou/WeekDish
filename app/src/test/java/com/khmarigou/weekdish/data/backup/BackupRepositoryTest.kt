package com.khmarigou.weekdish.data.backup

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.image.FileRecipeImageStore
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.repository.RoomMealPlanRepository
import com.khmarigou.weekdish.data.repository.RoomPantryRepository
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.data.preferences.InMemoryPreferencesDataStore
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.data.repository.RoomShoppingRepository
import com.khmarigou.weekdish.domain.model.Ingredient
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PantryItem
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeIngredient
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.feature.planner.FakePlannerPreferencesRepository
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class BackupRepositoryTest {

    private lateinit var database: WeekDishDatabase
    private lateinit var preferences: FakePlannerPreferencesRepository
    private val tagLibrary = DataStoreTagLibrary(InMemoryPreferencesDataStore())
    private lateinit var backup: RoomBackupRepository
    private lateinit var recipes: RoomRecipeRepository
    private lateinit var pantry: RoomPantryRepository
    private lateinit var mealPlan: RoomMealPlanRepository
    private lateinit var shopping: RoomShoppingRepository

    private val week = LocalDate.of(2026, 11, 30)
    private val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = FakePlannerPreferencesRepository(initialExcluded = setOf("Dessert"))
        backup = RoomBackupRepository(
            database = database,
            backupDao = database.backupDao(),
            plannerPreferences = preferences,
            tagLibrary = tagLibrary,
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC),
            imageFiles = FileRecipeImageStore(ApplicationProvider.getApplicationContext())
        )
        recipes = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
        pantry = RoomPantryRepository(database, database.pantryDao(), database.ingredientDao())
        mealPlan = RoomMealPlanRepository(database, database.mealPlanDao(), FakeAppSettingsRepository())
        shopping = RoomShoppingRepository(database.shoppingDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun seed() {
        val crepesId = recipes.saveRecipe(
            Recipe(
                title = "Crêpes",
                baseServings = 4,
                tags = listOf("Rapide"),
                ingredients = listOf(
                    RecipeIngredient(ingredient = Ingredient(name = "Farine"), quantity = 250.0, unit = MeasurementUnit.GRAM, note = "tamisée")
                ),
                steps = listOf(RecipeStep(position = 1, instruction = "Mélanger.")),
                sourceUrl = "https://example.com/crepes"
            )
        )
        pantry.addItem(
            PantryItem(
                ingredient = Ingredient(name = "Lait"),
                quantity = 1.0,
                unit = MeasurementUnit.LITER,
                expiryDate = LocalDate.of(2026, 12, 10)
            )
        )
        mealPlan.updateWeekSettings(week, 3, setOf(mondayDinner))
        mealPlan.setMeal(week, mondayDinner, crepesId, locked = true, servingsOverride = 6)
        shopping.setChecked(week, "farine|MASS", true)
        shopping.addManualItem(week, "Éponges", 2.0, MeasurementUnit.PIECE)
        shopping.setRemoved(week, "sel|NONE", removed = true)
        shopping.setRemoved(week, "farine|MASS", removed = true, quantity = 250.0)
    }

    @Test
    fun `kept tags are saved and restored, including an emptied list`() = runTest {
        tagLibrary.set(listOf("Dessert", "Léger"))
        val withTags = backup.exportJson()
        tagLibrary.set(emptyList())
        val emptied = backup.exportJson()

        backup.importJson(withTags)
        assertEquals(listOf("Dessert", "Léger"), tagLibrary.observe().first())

        backup.importJson(emptied)
        assertEquals(emptyList<String>(), tagLibrary.observe().first())
    }

    @Test
    fun `a backup made before tags could be managed goes back to the default tags`() = runTest {
        tagLibrary.set(listOf("Dessert"))

        backup.importJson("""{"format":"weekdish-backup","version":1,"exportedAt":"2026-12-02T10:00:00Z"}""")

        assertEquals(null, tagLibrary.observe().first())
    }

    @Test
    fun `export then import restores every table`() = runTest {
        seed()
        val json = backup.exportJson()
        assertTrue(json.contains("\"format\":\"weekdish-backup\""))
        assertTrue(json.contains("\"exportedAt\":\"2026-12-02T10:00:00Z\""))

        // Change everything, then restore.
        recipes.saveRecipe(Recipe(title = "Gratin"))
        recipes.deleteRecipe(recipes.observeRecipes().first().first { it.title == "Crêpes" }.id)
        pantry.deleteItem(pantry.observePantry().first().single().id)
        preferences.setExcludedTags(emptySet())
        shopping.setRemoved(week, "sel|NONE", removed = false)

        backup.importJson(json)

        val restoredRecipe = recipes.observeRecipes().first().single()
        assertEquals("Crêpes", restoredRecipe.title)
        assertEquals(listOf("Rapide"), restoredRecipe.tags)
        assertEquals("tamisée", restoredRecipe.ingredients.single().note)
        assertEquals("Mélanger.", restoredRecipe.steps.single().instruction)
        assertEquals("https://example.com/crepes", restoredRecipe.sourceUrl)

        val restoredStock = pantry.observePantry().first().single()
        assertEquals("Lait", restoredStock.ingredient.name)
        assertEquals(LocalDate.of(2026, 12, 10), restoredStock.expiryDate)

        val restoredWeek = mealPlan.observeWeek(week).first()
        assertEquals(3, restoredWeek.defaultServings)
        val meal = restoredWeek.meals.single()
        assertEquals("Crêpes", meal.recipeTitle)
        assertTrue(meal.locked)
        assertEquals(6, meal.servingsOverride)

        assertEquals(setOf("farine|MASS"), shopping.observeCheckedKeys(week).first())
        assertEquals("Éponges", shopping.observeManualItems(week).first().single().name)
        assertEquals(mapOf("sel|NONE" to null, "farine|MASS" to 250.0), shopping.observeRemovedLines(week).first())
        assertEquals(setOf("Dessert"), preferences.excludedTags.value)
    }

    @Test
    fun `invalid files are rejected and leave data untouched`() = runTest {
        seed()
        val validJson = backup.exportJson()
        val invalidFiles = listOf(
            "not json at all",
            "{\"hello\":\"world\"}",
            validJson.replace("weekdish-backup", "other-app"),
            validJson.replace("\"version\":1", "\"version\":99"),
            // A meal pointing to a recipe that does not exist breaks a foreign key.
            validJson.replace("\"recipeId\":1,\"servingsOverride\"", "\"recipeId\":999,\"servingsOverride\"")
        )

        for (file in invalidFiles) {
            try {
                backup.importJson(file)
                fail("Expected InvalidBackupException for: ${file.take(40)}")
            } catch (_: InvalidBackupException) {
                // expected
            }
            assertEquals("Crêpes", recipes.observeRecipes().first().single().title)
            assertEquals(1, mealPlan.observeWeek(week).first().meals.size)
        }
    }

    @Test
    fun `an older backup holding cups or spoons is restored in units sold in shops`() = runTest {
        seed()
        shopping.addManualItem(week, "Huile", 30.0, MeasurementUnit.MILLILITER)
        val oldBackup = backup.exportJson()
            .replace("\"unit\":\"LITER\"", "\"unit\":\"CUP\"")
            .replace("\"quantity\":30.0,\"unit\":\"MILLILITER\"", "\"quantity\":2.0,\"unit\":\"TABLESPOON\"")
        assertTrue(oldBackup.contains("CUP") && oldBackup.contains("TABLESPOON"))

        backup.importJson(oldBackup)

        val milk = pantry.observePantry().first().single()
        assertEquals(240.0, requireNotNull(milk.quantity), 0.001)
        assertEquals(MeasurementUnit.MILLILITER, milk.unit)
        val oil = shopping.observeManualItems(week).first().single { it.name == "Huile" }
        assertEquals(30.0, requireNotNull(oil.quantity), 0.001)
        assertEquals(MeasurementUnit.MILLILITER, oil.unit)
    }

    @Test
    fun `an empty backup clears all data`() = runTest {
        seed()
        backup.importJson("{\"format\":\"weekdish-backup\",\"version\":1,\"exportedAt\":\"x\"}")

        assertTrue(recipes.observeRecipes().first().isEmpty())
        assertTrue(pantry.observePantry().first().isEmpty())
        assertTrue(mealPlan.observeWeek(week).first().meals.isEmpty())
        assertTrue(shopping.observeManualItems(week).first().isEmpty())
        // Backups made before lines could be removed have no such list: nothing stays removed.
        assertTrue(shopping.observeRemovedLines(week).first().isEmpty())
        assertTrue(preferences.excludedTags.value.isEmpty())
    }
}
