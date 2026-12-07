package com.khmarigou.weekdish.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.khmarigou.weekdish.data.local.WeekDishDatabase
import com.khmarigou.weekdish.data.preferences.DataStoreTagLibrary
import com.khmarigou.weekdish.data.preferences.InMemoryPreferencesDataStore
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeTag
import com.khmarigou.weekdish.domain.repository.TagChange
import com.khmarigou.weekdish.feature.planner.FakePlannerPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DefaultTagRepositoryTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val library = DataStoreTagLibrary(InMemoryPreferencesDataStore())
    private val planner = FakePlannerPreferencesRepository(initialExcluded = setOf("Dessert", "Fête"))
    private lateinit var database: WeekDishDatabase
    private lateinit var recipes: RoomRecipeRepository
    private lateinit var repository: DefaultTagRepository

    private val defaults = listOf("Économique", "Fête", "Healthy", "Rapide", "Réconfortant", "Végétarien")

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(context, WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        recipes = RoomRecipeRepository(database, database.recipeDao(), database.ingredientDao())
        repository = DefaultTagRepository(database, database.recipeDao(), library, planner, ResourceDefaultTags(context))
    }

    @After
    fun tearDown() {
        database.close()
    }

    private suspend fun names() = repository.observeTags().first().map { it.name }

    private suspend fun tagsOf(title: String) = recipes.observeRecipes().first().single { it.title == title }.tags

    @Test
    fun `an unedited list shows the defaults and the tags of the recipes`() = runTest {
        recipes.saveRecipe(Recipe(title = "Tarte", tags = listOf("Dessert", "Rapide")))

        assertEquals((defaults + "Dessert").size, names().size)
        assertEquals(RecipeTag("Dessert", 1), repository.observeTags().first().first())
        assertEquals(emptyList<String>(), repository.observeMissingDefaults().first())
    }

    @Test
    fun `unedited defaults follow the app language, an edited list does not`() = runTest {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.ENGLISH)
            assertEquals(true, "Quick" in names())
            repository.addTags(listOf("Dessert"))
            Locale.setDefault(Locale.FRENCH)
            assertEquals(true, "Quick" in names())
            assertEquals(false, "Rapide" in names())
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun `deleting a tag removes it from recipes and planner exclusions whatever its case`() = runTest {
        recipes.saveRecipe(Recipe(title = "Soupe", tags = listOf("Économique", "Rapide")))
        recipes.saveRecipe(Recipe(title = "Riz", tags = listOf("économique")))

        repository.deleteTag("Économique")
        repository.deleteTag("Fête")

        assertEquals(listOf("Rapide"), tagsOf("Soupe"))
        assertEquals(emptyList<String>(), tagsOf("Riz"))
        assertEquals(defaults - "Économique" - "Fête", names())
        assertEquals(setOf("Dessert"), planner.excludedTags.value)
        assertEquals(setOf("Économique", "Fête"), repository.observeMissingDefaults().first().toSet())
    }

    @Test
    fun `every tag can be deleted and the defaults put back`() = runTest {
        repository.addTags(listOf("Dessert"))
        defaults.forEach { repository.deleteTag(it) }
        assertEquals(listOf("Dessert"), names())
        repository.deleteTag("Dessert")
        assertEquals(emptyList<String>(), names())

        repository.addTags(listOf("Apéro"))
        repository.restoreDefaults()

        assertEquals(listOf("Apéro") + defaults, names())
    }

    @Test
    fun `renaming follows in recipes and planner exclusions`() = runTest {
        recipes.saveRecipe(Recipe(title = "Tarte", tags = listOf("Dessert")))

        repository.renameTag("Dessert", "  Douceurs ")

        assertEquals(listOf("Douceurs"), tagsOf("Tarte"))
        assertEquals(setOf("Douceurs", "Fête"), planner.excludedTags.value)
        assertEquals(defaults.size + 1, names().size)
    }

    @Test
    fun `renaming onto an existing tag merges both without duplicates`() = runTest {
        recipes.saveRecipe(Recipe(title = "Tarte", tags = listOf("Desserts", "dessert")))
        recipes.saveRecipe(Recipe(title = "Flan", tags = listOf("Desserts")))
        repository.addTags(listOf("Dessert"))

        repository.renameTag("Desserts", "DESSERT")

        assertEquals(tagsOf("Tarte"), tagsOf("Flan"))
        assertEquals(1, tagsOf("Tarte").size)
        assertEquals(2, repository.observeTags().first().single { it.name.equals("dessert", ignoreCase = true) }.recipeCount)
    }

    @Test
    fun `only the case of a tag can be changed`() = runTest {
        recipes.saveRecipe(Recipe(title = "Riz", tags = listOf("épicé")))

        repository.renameTag("épicé", "Épicé")

        assertEquals(listOf("Épicé"), tagsOf("Riz"))
    }

    @Test
    fun `a tag typed in a recipe stays once no recipe uses it`() = runTest {
        val id = recipes.saveRecipe(Recipe(title = "Tarte", tags = listOf("Dessert")))
        repository.addTags(listOf("Dessert"))

        recipes.deleteRecipe(id)

        assertEquals(RecipeTag("Dessert", 0), repository.observeTags().first().first())
    }

    @Test
    fun `adding tags already kept does not count as editing the list`() = runTest {
        repository.addTags(listOf("rapide", "Fête"))

        assertNull(library.observe().first())
    }

    @Test
    fun `deletions and renames are announced`() = runTest {
        repository.changes.test {
            repository.deleteTag("Fête")
            assertEquals(TagChange.Deleted("Fête"), awaitItem())
            repository.renameTag("Healthy", "rapide")
            assertEquals(TagChange.Renamed("Healthy", "Rapide"), awaitItem())
        }
    }
}
