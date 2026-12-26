package com.khmarigou.weekdish.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.data.repository.RoomMealPlanRepository
import com.khmarigou.weekdish.data.repository.RoomRecipeRepository
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.WeekPlan
import com.khmarigou.weekdish.feature.settings.FakeAppSettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.DayOfWeek
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class MealPlanDaoAndMigrationTest {

    private lateinit var context: Context
    private lateinit var database: WeekDishDatabase
    private lateinit var repository: RoomMealPlanRepository
    private lateinit var recipeRepository: RoomRecipeRepository
    private val settings = FakeAppSettingsRepository()

    private val week = LocalDate.of(2026, 11, 30)
    private val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
    private val tuesdayDinner = MealSlot(DayOfWeek.TUESDAY, MealType.DINNER)
    private val saturdayLunch = MealSlot(DayOfWeek.SATURDAY, MealType.LUNCH)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomMealPlanRepository(database, database.mealPlanDao(), settings)
        recipeRepository = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `migration 4 to 5 adds planner tables to an existing database`() = runTest {
        val dbName = "migration_4_to_5_test.db"
        context.deleteDatabase(dbName)

        val v4Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.MIGRATION_1_2.migrate(db)
                    WeekDishDatabase.MIGRATION_2_3.migrate(db)
                    WeekDishDatabase.MIGRATION_3_4.migrate(db)
                    db.execSQL(
                        "INSERT INTO `recipes` (`id`, `title`, `description`, `baseServings`, `prepTimeMinutes`, `cookTimeMinutes`, `imageUri`, `sourceUrl`) VALUES (1, 'Crêpes', '', 4, 10, 15, NULL, NULL)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v4Config).use { helper ->
            helper.writableDatabase.close()
        }

        // Room validates the migrated schema against the v5 entities when the database opens.
        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        try {
            val migratedRepo = RoomMealPlanRepository(migratedDb, migratedDb.mealPlanDao(), FakeAppSettingsRepository())
            migratedRepo.applyGeneration(week, setOf(mondayDinner), mapOf(mondayDinner to 1L))
            val plan = migratedRepo.observeWeek(week).first()
            assertEquals("Crêpes", plan.meals.single().recipeTitle)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `unknown week uses defaults and settings are persisted`() = runTest {
        val empty = repository.observeWeek(week).first()
        assertEquals(WeekPlan.DEFAULT_SERVINGS, empty.defaultServings)
        assertEquals(MealSlot.DINNERS, empty.selectedSlots)
        assertTrue(empty.meals.isEmpty())

        repository.updateWeekSettings(week, 4, setOf(saturdayLunch, mondayDinner))
        val saved = repository.observeWeek(week).first()
        assertEquals(4, saved.defaultServings)
        assertEquals(setOf(saturdayLunch, mondayDinner), saved.selectedSlots)

        assertEquals(WeekPlan.DEFAULT_SERVINGS, repository.observeWeek(week.plusWeeks(1)).first().defaultServings)

        // A new week follows the default servings chosen in the settings; saved weeks keep theirs.
        settings.setDefaultServings(5)
        assertEquals(5, repository.observeWeek(week.plusWeeks(1)).first().defaultServings)
        assertEquals(4, repository.observeWeek(week).first().defaultServings)
        repository.applyGeneration(week.plusWeeks(2), MealSlot.DINNERS, emptyMap())
        assertEquals(5, repository.observeWeek(week.plusWeeks(2)).first().defaultServings)
    }

    @Test
    fun `saving a week replaces its settings and meals but keeps the ids of the kept ones`() = runTest {
        val gratin = recipeRepository.saveRecipe(Recipe(title = "Gratin"))
        val risotto = recipeRepository.saveRecipe(Recipe(title = "Risotto"))
        val otherWeek = week.plusWeeks(1)
        repository.setMeal(week, mondayDinner, gratin, locked = true, servingsOverride = 5)
        repository.setMeal(week, tuesdayDinner, gratin, locked = false)
        repository.setMeal(otherWeek, mondayDinner, gratin, locked = false)
        val before = repository.observeWeek(week).first()
        val kept = before.meals.first { it.slot == mondayDinner }

        repository.saveWeek(
            before.copy(
                defaultServings = 3,
                selectedSlots = setOf(saturdayLunch),
                meals = listOf(kept, PlannedMeal(slot = saturdayLunch, recipeId = risotto, servingsOverride = 6))
            )
        )

        val saved = repository.observeWeek(week).first()
        assertEquals(3, saved.defaultServings)
        assertEquals(setOf(saturdayLunch), saved.selectedSlots)
        assertEquals(listOf(mondayDinner, saturdayLunch), saved.meals.map { it.slot })
        assertEquals(kept, saved.meals.first())
        assertEquals("Risotto", saved.meals.last().recipeTitle)
        assertEquals(6, saved.meals.last().servingsOverride)
        assertEquals(1, repository.observeWeek(otherWeek).first().meals.size)
    }

    @Test
    fun `regeneration keeps locked meals, replaces others and keeps servings`() = runTest {
        val gratin = recipeRepository.saveRecipe(Recipe(title = "Gratin"))
        val risotto = recipeRepository.saveRecipe(Recipe(title = "Risotto"))
        val salade = recipeRepository.saveRecipe(Recipe(title = "Salade"))
        repository.updateWeekSettings(week, 3, MealSlot.DINNERS)

        repository.applyGeneration(week, setOf(mondayDinner, tuesdayDinner), mapOf(mondayDinner to gratin, tuesdayDinner to risotto))
        val first = repository.observeWeek(week).first()
        assertEquals(listOf(mondayDinner, tuesdayDinner), first.meals.map { it.slot })
        val mondayMeal = first.meals.first { it.slot == mondayDinner }
        repository.setMealLocked(mondayMeal.id, true)

        repository.applyGeneration(week, setOf(saturdayLunch), mapOf(saturdayLunch to salade))
        val second = repository.observeWeek(week).first()
        assertEquals(3, second.defaultServings)
        assertEquals(setOf(saturdayLunch), second.selectedSlots)
        assertEquals(listOf(mondayDinner, saturdayLunch), second.meals.map { it.slot })
        assertTrue(second.meals.first { it.slot == mondayDinner }.locked)
        assertEquals("Salade", second.meals.first { it.slot == saturdayLunch }.recipeTitle)
    }

    @Test
    fun `setMeal fills or replaces a single slot`() = runTest {
        val gratin = recipeRepository.saveRecipe(Recipe(title = "Gratin"))
        val risotto = recipeRepository.saveRecipe(Recipe(title = "Risotto"))
        repository.applyGeneration(week, MealSlot.DINNERS, mapOf(mondayDinner to gratin, tuesdayDinner to gratin))

        repository.setMeal(week, mondayDinner, risotto, locked = true)
        repository.setMeal(week, saturdayLunch, risotto, locked = false)

        val meals = repository.observeWeek(week).first().meals
        assertEquals(listOf(mondayDinner, tuesdayDinner, saturdayLunch), meals.map { it.slot })
        val monday = meals.first { it.slot == mondayDinner }
        assertEquals("Risotto", monday.recipeTitle)
        assertTrue(monday.locked)
        assertEquals("Gratin", meals.first { it.slot == tuesdayDinner }.recipeTitle)
    }

    @Test
    fun `meal servings override is stored, clamped and cleared`() = runTest {
        val gratin = recipeRepository.saveRecipe(Recipe(title = "Gratin"))
        repository.setMeal(week, mondayDinner, gratin, locked = false, servingsOverride = 6)
        val meal = repository.observeWeek(week).first().meals.single()
        assertEquals(6, meal.servingsOverride)

        repository.setMealServings(meal.id, 99)
        assertEquals(50, repository.observeWeek(week).first().meals.single().servingsOverride)

        repository.setMealServings(meal.id, null)
        assertEquals(null, repository.observeWeek(week).first().meals.single().servingsOverride)
    }

    @Test
    fun `removing a meal or deleting its recipe clears the slot`() = runTest {
        val gratin = recipeRepository.saveRecipe(Recipe(title = "Gratin"))
        val risotto = recipeRepository.saveRecipe(Recipe(title = "Risotto"))
        repository.applyGeneration(week, MealSlot.DINNERS, mapOf(mondayDinner to gratin, tuesdayDinner to risotto))

        val mondayMeal = repository.observeWeek(week).first().meals.first { it.slot == mondayDinner }
        repository.removeMeal(mondayMeal.id)
        assertEquals(listOf(tuesdayDinner), repository.observeWeek(week).first().meals.map { it.slot })

        recipeRepository.deleteRecipe(risotto)
        assertTrue(repository.observeWeek(week).first().meals.isEmpty())
    }
}
