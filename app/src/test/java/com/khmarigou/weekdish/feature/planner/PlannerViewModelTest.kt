package com.khmarigou.weekdish.feature.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.planner.CopyWeekMode
import com.khmarigou.weekdish.domain.planner.CopyWeekUseCase
import com.khmarigou.weekdish.domain.planner.GenerateWeekPlanUseCase
import com.khmarigou.weekdish.domain.planner.MealPlanGenerator
import com.khmarigou.weekdish.domain.planner.ReplaceMealUseCase
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    // Wednesday 2 December 2026: the current week starts on Monday 30 November.
    private val clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
    private val currentWeek = LocalDate.of(2026, 11, 30)

    private val recipes = listOf(
        Recipe(id = 1L, title = "Gratin", tags = listOf("Réconfortant"), prepTimeMinutes = 20, cookTimeMinutes = 60),
        Recipe(id = 2L, title = "Salade", tags = listOf("Rapide"), prepTimeMinutes = 10),
        Recipe(id = 3L, title = "Omelette", tags = listOf("Rapide"), prepTimeMinutes = 5, cookTimeMinutes = 5)
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(
        availableRecipes: List<Recipe> = recipes,
        preferences: FakePlannerPreferencesRepository = FakePlannerPreferencesRepository()
    ): Pair<PlannerViewModel, FakeMealPlanRepository> {
        val recipeRepository = mockk<RecipeRepository> {
            every { observeRecipes() } returns flowOf(availableRecipes)
            every { observeAllTags() } returns flowOf(availableRecipes.flatMap { it.tags }.distinct().sorted())
        }
        val mealPlanRepository = FakeMealPlanRepository(availableRecipes.associate { it.id to it.title })
        val viewModel = PlannerViewModel(
            mealPlanRepository = mealPlanRepository,
            recipeRepository = recipeRepository,
            plannerPreferences = preferences,
            generateWeekPlan = GenerateWeekPlanUseCase(recipeRepository, mealPlanRepository, MealPlanGenerator(Random(11))),
            replaceMeal = ReplaceMealUseCase(recipeRepository, mealPlanRepository, preferences, MealPlanGenerator(Random(11))),
            copyWeek = CopyWeekUseCase(mealPlanRepository),
            clock = clock
        )
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        return viewModel to mealPlanRepository
    }

    @Test
    fun `starts on the current week and navigates between weeks`() = runTest {
        val (viewModel, _) = createViewModel()
        assertEquals(currentWeek, viewModel.uiState.value.weekStart)
        assertTrue(viewModel.uiState.value.isCurrentWeek)

        viewModel.onNextWeek()
        advanceUntilIdle()
        assertEquals(currentWeek.plusWeeks(1), viewModel.uiState.value.weekStart)
        assertFalse(viewModel.uiState.value.isCurrentWeek)

        viewModel.onGoToCurrentWeek()
        viewModel.onPreviousWeek()
        advanceUntilIdle()
        assertEquals(currentWeek.minusWeeks(1), viewModel.uiState.value.weekStart)
    }

    @Test
    fun `picking a date shows its week`() = runTest {
        val (viewModel, _) = createViewModel()
        assertEquals(LocalDate.of(2026, 12, 2), viewModel.uiState.value.today)

        // A Sunday belongs to the week of the Monday before it.
        viewModel.onDateSelected(LocalDate.of(2027, 1, 17))
        advanceUntilIdle()
        assertEquals(LocalDate.of(2027, 1, 11), viewModel.uiState.value.weekStart)
        assertFalse(viewModel.uiState.value.isCurrentWeek)

        viewModel.onDateSelected(LocalDate.of(2026, 12, 6))
        advanceUntilIdle()
        assertEquals(currentWeek, viewModel.uiState.value.weekStart)
        assertTrue(viewModel.uiState.value.isCurrentWeek)
    }

    @Test
    fun `copying onto a week without meals is immediate and shows that week`() = runTest {
        val (viewModel, repository) = createViewModel()
        val target = currentWeek.plusWeeks(2)
        viewModel.onOpenWeekCopy()
        advanceUntilIdle()
        assertNull("an empty week cannot be copied", viewModel.uiState.value.weekCopy.calendarSource)

        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        repository.setMeal(currentWeek, mondayDinner, 1L, locked = true)
        advanceUntilIdle()
        viewModel.onOpenWeekCopy()
        advanceUntilIdle()
        assertEquals(currentWeek, viewModel.uiState.value.weekCopy.calendarSource)

        // The copied week itself is ignored, and so is a second tap while the calendar closes.
        viewModel.onWeekCopyTargetSelected(currentWeek.plusDays(3))
        viewModel.onWeekCopyTargetSelected(target.plusDays(6))
        viewModel.onWeekCopyTargetSelected(target.plusWeeks(1))
        viewModel.onDismissWeekCopyCalendar()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(target, state.weekStart)
        assertEquals(1L, state.meals.getValue(mondayDinner).recipeId)
        assertFalse(state.meals.getValue(mondayDinner).locked)
        assertEquals(PlannerMessage.WEEK_COPIED, state.message)
        assertNull(state.weekCopy.calendarSource)
        assertNull(state.weekCopy.conflict)
        assertEquals(setOf(currentWeek, target), repository.weeks.value.keys)
    }

    @Test
    fun `copying onto a week with meals asks what to do with them`() = runTest {
        val (viewModel, repository) = createViewModel()
        val target = currentWeek.plusWeeks(1)
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val tuesdayDinner = MealSlot(DayOfWeek.TUESDAY, MealType.DINNER)
        repository.setMeal(currentWeek, mondayDinner, 1L, locked = false)
        repository.setMeal(currentWeek, tuesdayDinner, 2L, locked = false)
        repository.setMeal(target, mondayDinner, 3L, locked = true)
        fun targetRecipes() = repository.weeks.value.getValue(target).meals.map { it.recipeId }
        fun TestScope.askToCopy() {
            viewModel.onDateSelected(currentWeek)
            advanceUntilIdle()
            viewModel.onOpenWeekCopy()
            viewModel.onWeekCopyTargetSelected(target)
            viewModel.onDismissWeekCopyCalendar()
            advanceUntilIdle()
            assertEquals(WeekCopyConflict(currentWeek, target), viewModel.uiState.value.weekCopy.conflict)
        }
        advanceUntilIdle()

        askToCopy()
        viewModel.onDismissWeekCopyConflict()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.weekCopy.conflict)
        assertEquals(listOf(3L), targetRecipes())
        assertEquals(currentWeek, viewModel.uiState.value.weekStart)

        askToCopy()
        viewModel.onWeekCopyModeChosen(CopyWeekMode.FILL_FREE_SLOTS)
        advanceUntilIdle()
        assertEquals(listOf(3L, 2L), targetRecipes())
        assertEquals(target, viewModel.uiState.value.weekStart)

        askToCopy()
        viewModel.onWeekCopyModeChosen(CopyWeekMode.REPLACE)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), targetRecipes())
        assertNull(viewModel.uiState.value.weekCopy.conflict)
    }

    @Test
    fun `generating with filters fills selected slots and closes the sheet`() = runTest {
        val (viewModel, repository) = createViewModel()

        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onSelectMealTypeSlots(MealType.LUNCH)
        viewModel.onToggleGeneratorTag("rapide")
        viewModel.onMaxTotalMinutesChange(15)
        advanceUntilIdle()
        assertEquals(MealSlot.ALL.filter { it.mealType == MealType.LUNCH }.toSet(), viewModel.uiState.value.generator?.slots)

        viewModel.onGenerate()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.generator)
        assertEquals(PlannerMessage.GENERATED_WITH_DUPLICATES, state.message)
        assertEquals(7, state.meals.size)
        // Only "Salade" (10 min) and "Omelette" (10 min) are quick enough and tagged.
        assertEquals(setOf(2L, 3L), state.meals.values.map { it.recipeId }.toSet())
        assertTrue(state.meals.keys.all { it.mealType == MealType.LUNCH })
        assertEquals(state.meals.keys, repository.weeks.value.getValue(currentWeek).selectedSlots)
    }

    @Test
    fun `no matching recipe keeps the sheet open with an error and changes nothing`() = runTest {
        val (viewModel, repository) = createViewModel()

        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onToggleGeneratorTag("Réconfortant")
        viewModel.onMaxTotalMinutesChange(30)
        viewModel.onGenerate()
        advanceUntilIdle()

        val generator = requireNotNull(viewModel.uiState.value.generator)
        assertTrue(generator.showNoMatch)
        assertFalse(generator.isGenerating)
        assertTrue(repository.weeks.value.isEmpty())

        viewModel.onMaxTotalMinutesChange(null)
        advanceUntilIdle()
        assertFalse(requireNotNull(viewModel.uiState.value.generator).showNoMatch)
    }

    @Test
    fun `without recipes generation shows a message`() = runTest {
        val (viewModel, _) = createViewModel(availableRecipes = emptyList())

        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onGenerate()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.generator)
        assertEquals(PlannerMessage.NO_RECIPES, viewModel.uiState.value.message)
        viewModel.onMessageShown()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `locked meals survive regeneration and meals can be removed`() = runTest {
        val (viewModel, _) = createViewModel()
        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onGenerate()
        advanceUntilIdle()

        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val mondayMeal = viewModel.uiState.value.meals.getValue(mondayDinner)
        viewModel.onToggleLock(mondayMeal)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.meals.getValue(mondayDinner).locked)

        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onGenerate()
        advanceUntilIdle()
        val kept = viewModel.uiState.value.meals.getValue(mondayDinner)
        assertEquals(mondayMeal.id, kept.id)
        assertEquals(mondayMeal.recipeId, kept.recipeId)

        val tuesdayMeal = viewModel.uiState.value.meals.getValue(MealSlot(DayOfWeek.TUESDAY, MealType.DINNER))
        viewModel.onMealClick(tuesdayMeal)
        advanceUntilIdle()
        assertEquals(tuesdayMeal, viewModel.uiState.value.selectedMeal)
        viewModel.onRemoveMeal(tuesdayMeal)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedMeal)
        assertFalse(MealSlot(DayOfWeek.TUESDAY, MealType.DINNER) in viewModel.uiState.value.meals)
    }

    @Test
    fun `servings are clamped and saved per week`() = runTest {
        val (viewModel, repository) = createViewModel()
        viewModel.onIncrementServings()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.defaultServings)

        repeat(5) {
            viewModel.onDecrementServings()
            advanceUntilIdle()
        }
        assertEquals(1, viewModel.uiState.value.defaultServings)
        assertEquals(1, repository.weeks.value.getValue(currentWeek).defaultServings)
    }

    @Test
    fun `excluded tags are remembered and never planned`() = runTest {
        val withDessert = recipes + Recipe(id = 4L, title = "Fondant chocolat", tags = listOf("Dessert"))
        val preferences = FakePlannerPreferencesRepository(initialExcluded = setOf("dessert"))
        val (viewModel, _) = createViewModel(availableRecipes = withDessert, preferences = preferences)

        viewModel.onOpenGenerator()
        advanceUntilIdle()
        assertEquals(setOf("dessert"), viewModel.uiState.value.generator?.excludedTags)

        viewModel.onSelectAllSlots()
        viewModel.onGenerate()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.meals.values.none { it.recipeId == 4L })

        // Excluding a tag removes it from the required ones and is saved immediately.
        viewModel.onOpenGenerator()
        advanceUntilIdle()
        viewModel.onToggleGeneratorTag("Rapide")
        viewModel.onToggleExcludedTag("rapide")
        advanceUntilIdle()
        val generator = requireNotNull(viewModel.uiState.value.generator)
        assertTrue(generator.selectedTags.isEmpty())
        assertEquals(setOf("dessert", "rapide"), preferences.excludedTags.value)

        viewModel.onToggleExcludedTag("Dessert")
        advanceUntilIdle()
        assertEquals(setOf("rapide"), preferences.excludedTags.value)
    }

    @Test
    fun `picking a dish fills an empty slot locked and can replace an existing meal`() = runTest {
        val (viewModel, repository) = createViewModel()
        val saturdayLunch = MealSlot(DayOfWeek.SATURDAY, MealType.LUNCH)

        viewModel.onEmptySlotClick(saturdayLunch)
        advanceUntilIdle()
        assertEquals(saturdayLunch, viewModel.uiState.value.picker?.slot)
        assertEquals(3, viewModel.uiState.value.picker?.results?.size)

        viewModel.onPickerQueryChange("ome")
        advanceUntilIdle()
        assertEquals(listOf(3L), viewModel.uiState.value.picker?.results?.map { it.id })

        viewModel.onRecipePicked(3L)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.picker)
        val picked = viewModel.uiState.value.meals.getValue(saturdayLunch)
        assertEquals(3L, picked.recipeId)
        assertTrue(picked.locked)

        viewModel.onMealClick(picked)
        viewModel.onChooseOtherRecipe(picked)
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.selectedMeal)
        assertEquals("", viewModel.uiState.value.picker?.query)
        viewModel.onRecipePicked(1L)
        advanceUntilIdle()

        val week = repository.weeks.value.getValue(currentWeek)
        assertEquals(listOf(1L), week.meals.filter { it.slot == saturdayLunch }.map { it.recipeId })
    }

    @Test
    fun `random replacement picks another allowed recipe and keeps lock and servings`() = runTest {
        val withDessert = recipes + Recipe(id = 4L, title = "Fondant", tags = listOf("Dessert"))
        val preferences = FakePlannerPreferencesRepository(initialExcluded = setOf("Dessert"))
        val (viewModel, repository) = createViewModel(availableRecipes = withDessert, preferences = preferences)
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        val tuesdayDinner = MealSlot(DayOfWeek.TUESDAY, MealType.DINNER)
        repository.setMeal(currentWeek, mondayDinner, 1L, locked = true, servingsOverride = 5)
        repository.setMeal(currentWeek, tuesdayDinner, 2L, locked = false)
        advanceUntilIdle()

        viewModel.onReplaceRandomly(viewModel.uiState.value.meals.getValue(mondayDinner))
        advanceUntilIdle()

        val replaced = viewModel.uiState.value.meals.getValue(mondayDinner)
        // 1 is the current recipe, 2 is already planned this week and 4 is an excluded dessert.
        assertEquals(3L, replaced.recipeId)
        assertTrue(replaced.locked)
        assertEquals(5, replaced.servingsOverride)
    }

    @Test
    fun `random replacement without alternative shows a message`() = runTest {
        val single = listOf(Recipe(id = 1L, title = "Gratin"))
        val (viewModel, repository) = createViewModel(availableRecipes = single)
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        repository.setMeal(currentWeek, mondayDinner, 1L, locked = false)
        advanceUntilIdle()

        viewModel.onReplaceRandomly(viewModel.uiState.value.meals.getValue(mondayDinner))
        advanceUntilIdle()

        assertEquals(PlannerMessage.NO_OTHER_RECIPE, viewModel.uiState.value.message)
        assertEquals(1L, viewModel.uiState.value.meals.getValue(mondayDinner).recipeId)
    }

    @Test
    fun `meal servings override only differs from the week default`() = runTest {
        val (viewModel, repository) = createViewModel()
        val mondayDinner = MealSlot(DayOfWeek.MONDAY, MealType.DINNER)
        repository.setMeal(currentWeek, mondayDinner, 1L, locked = false)
        advanceUntilIdle()
        fun meal() = viewModel.uiState.value.meals.getValue(mondayDinner)

        assertEquals(2, viewModel.uiState.value.servingsFor(meal()))
        viewModel.onIncrementMealServings(meal())
        advanceUntilIdle()
        assertEquals(3, meal().servingsOverride)
        assertEquals(3, viewModel.uiState.value.servingsFor(meal()))

        viewModel.onDecrementMealServings(meal())
        advanceUntilIdle()
        assertNull(meal().servingsOverride)

        // Without an override the meal follows the week default.
        viewModel.onIncrementServings()
        advanceUntilIdle()
        assertEquals(3, viewModel.uiState.value.servingsFor(meal()))
    }
}
