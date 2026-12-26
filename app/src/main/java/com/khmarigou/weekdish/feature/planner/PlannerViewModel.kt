package com.khmarigou.weekdish.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.MealType
import com.khmarigou.weekdish.domain.model.PlannedMeal
import com.khmarigou.weekdish.domain.planner.CopyWeekMode
import com.khmarigou.weekdish.domain.planner.CopyWeekUseCase
import com.khmarigou.weekdish.domain.planner.GenerateWeekPlanUseCase
import com.khmarigou.weekdish.domain.planner.GenerationOutcome
import com.khmarigou.weekdish.domain.planner.MealPlanFilters
import com.khmarigou.weekdish.domain.planner.ReplaceMealUseCase
import com.khmarigou.weekdish.domain.planner.startOfWeek
import com.khmarigou.weekdish.domain.repository.MealPlanRepository
import com.khmarigou.weekdish.domain.repository.PlannerPreferencesRepository
import com.khmarigou.weekdish.domain.repository.RecipeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

class PlannerViewModel(
    private val mealPlanRepository: MealPlanRepository,
    recipeRepository: RecipeRepository,
    private val plannerPreferences: PlannerPreferencesRepository,
    private val generateWeekPlan: GenerateWeekPlanUseCase,
    private val replaceMeal: ReplaceMealUseCase,
    private val copyWeek: CopyWeekUseCase,
    private val clock: Clock
) : ViewModel() {

    private data class Overlays(
        val generator: GeneratorSheetState?,
        val selectedMealId: Long?,
        val pickerSlot: MealSlot?,
        val pickerQuery: String,
        val weekCopy: WeekCopyState
    )

    private val weekStart = MutableStateFlow(today().startOfWeek())
    private val generator = MutableStateFlow<GeneratorSheetState?>(null)
    private val selectedMealId = MutableStateFlow<Long?>(null)
    private val pickerSlot = MutableStateFlow<MealSlot?>(null)
    private val pickerQuery = MutableStateFlow("")
    private val weekCopy = MutableStateFlow(WeekCopyState())
    private val message = MutableStateFlow<PlannerMessage?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val week = weekStart.flatMapLatest { mealPlanRepository.observeWeek(it) }

    private val overlays = combine(generator, selectedMealId, pickerSlot, pickerQuery, weekCopy, ::Overlays)

    val uiState: StateFlow<PlannerUiState> = combine(
        week,
        recipeRepository.observeAllTags(),
        recipeRepository.observeRecipes(),
        overlays,
        message
    ) { weekPlan, tags, recipes, overlay, currentMessage ->
        val today = today()
        PlannerUiState(
            isLoading = false,
            hasRecipes = recipes.isNotEmpty(),
            weekStart = weekPlan.weekStart,
            today = today,
            isCurrentWeek = weekPlan.weekStart == today.startOfWeek(),
            defaultServings = weekPlan.defaultServings,
            selectedSlots = weekPlan.selectedSlots,
            meals = weekPlan.meals.associateBy { it.slot },
            availableTags = tags,
            generator = overlay.generator,
            selectedMeal = weekPlan.meals.firstOrNull { it.id == overlay.selectedMealId },
            picker = overlay.pickerSlot?.let { slot ->
                val query = overlay.pickerQuery.trim()
                RecipePickerState(
                    slot = slot,
                    query = overlay.pickerQuery,
                    results = recipes.filter { query.isEmpty() || it.title.contains(query, ignoreCase = true) }
                )
            },
            weekCopy = overlay.weekCopy,
            message = currentMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState(weekStart = weekStart.value, today = today())
    )

    /** Read again on each use: the app can stay open past midnight. */
    private fun today(): LocalDate = LocalDate.now(clock)

    fun onPreviousWeek() = moveWeek(-1)

    fun onNextWeek() = moveWeek(1)

    fun onGoToCurrentWeek() = onDateSelected(today())

    /** Shows the week that contains [date]. */
    fun onDateSelected(date: LocalDate) {
        selectedMealId.value = null
        weekStart.value = date.startOfWeek()
    }

    private fun moveWeek(offset: Long) {
        selectedMealId.value = null
        weekStart.update { it.plusWeeks(offset) }
    }

    fun onOpenWeekCopy() {
        val state = uiState.value
        if (state.meals.isEmpty()) return
        weekCopy.value = WeekCopyState(calendarSource = state.weekStart)
    }

    fun onDismissWeekCopyCalendar() {
        weekCopy.update { it.copy(calendarSource = null) }
    }

    /** Copies straight onto a week without meals; otherwise asks what to do with the ones it has. */
    fun onWeekCopyTargetSelected(date: LocalDate) {
        val current = weekCopy.value
        val source = current.calendarSource ?: return
        val target = date.startOfWeek()
        if (current.targetPicked || target == source) return
        weekCopy.value = current.copy(targetPicked = true)
        launchSafely {
            if (mealPlanRepository.observeWeek(target).first().meals.isEmpty()) {
                copyAndShow(source, target, CopyWeekMode.REPLACE)
            } else {
                weekCopy.update { it.copy(conflict = WeekCopyConflict(source, target)) }
            }
        }
    }

    fun onWeekCopyModeChosen(mode: CopyWeekMode) {
        val conflict = weekCopy.value.conflict ?: return
        onDismissWeekCopyConflict()
        launchSafely { copyAndShow(conflict.source, conflict.target, mode) }
    }

    fun onDismissWeekCopyConflict() {
        weekCopy.update { it.copy(conflict = null) }
    }

    private suspend fun copyAndShow(source: LocalDate, target: LocalDate, mode: CopyWeekMode) {
        copyWeek(source, target, mode)
        onDateSelected(target)
        message.value = PlannerMessage.WEEK_COPIED
    }

    fun onIncrementServings() = changeServings(1)

    fun onDecrementServings() = changeServings(-1)

    private fun changeServings(delta: Int) {
        val state = uiState.value
        val target = (state.defaultServings + delta).coerceIn(1, 50)
        if (target == state.defaultServings) return
        launchSafely {
            mealPlanRepository.updateWeekSettings(state.weekStart, target, state.selectedSlots)
        }
    }

    fun onOpenGenerator() {
        val slots = uiState.value.selectedSlots
        launchSafely {
            val excluded = plannerPreferences.observeExcludedTags().first()
            generator.value = GeneratorSheetState(slots = slots, excludedTags = excluded)
        }
    }

    fun onDismissGenerator() {
        if (generator.value?.isGenerating != true) generator.value = null
    }

    fun onToggleGeneratorSlot(slot: MealSlot) = updateGenerator {
        it.copy(slots = if (slot in it.slots) it.slots - slot else it.slots + slot)
    }

    fun onSelectAllSlots() = updateGenerator { it.copy(slots = MealSlot.ALL.toSet()) }

    fun onSelectMealTypeSlots(mealType: MealType) = updateGenerator { state ->
        state.copy(slots = MealSlot.ALL.filter { it.mealType == mealType }.toSet())
    }

    fun onToggleGeneratorTag(tag: String) = updateGenerator { state ->
        state.copy(
            selectedTags = state.selectedTags.toggleIgnoringCase(tag),
            excludedTags = state.excludedTags.removeIgnoringCase(tag)
        )
    }

    fun onToggleExcludedTag(tag: String) {
        updateGenerator { state ->
            state.copy(
                excludedTags = state.excludedTags.toggleIgnoringCase(tag),
                selectedTags = state.selectedTags.removeIgnoringCase(tag)
            )
        }
        persistExcludedTags()
    }

    private fun persistExcludedTags() {
        val excluded = generator.value?.excludedTags ?: return
        launchSafely { plannerPreferences.setExcludedTags(excluded) }
    }

    fun onMaxTotalMinutesChange(minutes: Int?) = updateGenerator { it.copy(maxTotalMinutes = minutes) }

    private fun updateGenerator(transform: (GeneratorSheetState) -> GeneratorSheetState) {
        generator.update { current -> current?.let { transform(it).copy(showNoMatch = false) } }
    }

    fun onGenerate() {
        val current = generator.value ?: return
        if (current.isGenerating || current.slots.isEmpty()) return
        if (!uiState.value.hasRecipes) {
            generator.value = null
            message.value = PlannerMessage.NO_RECIPES
            return
        }

        val targetWeek = uiState.value.weekStart
        generator.value = current.copy(isGenerating = true, showNoMatch = false)
        viewModelScope.launch {
            try {
                val outcome = generateWeekPlan(
                    weekStart = targetWeek,
                    selectedSlots = current.slots,
                    filters = MealPlanFilters(
                        requiredTags = current.selectedTags,
                        excludedTags = current.excludedTags,
                        maxTotalMinutes = current.maxTotalMinutes
                    )
                )
                if (outcome == GenerationOutcome.NO_MATCHING_RECIPE) {
                    generator.update { it?.copy(isGenerating = false, showNoMatch = true) }
                } else {
                    generator.value = null
                    message.value = if (outcome == GenerationOutcome.FILLED_WITH_DUPLICATES) {
                        PlannerMessage.GENERATED_WITH_DUPLICATES
                    } else {
                        PlannerMessage.GENERATED
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                generator.update { it?.copy(isGenerating = false) }
                message.value = PlannerMessage.ERROR
            }
        }
    }

    fun onMealClick(meal: PlannedMeal) {
        selectedMealId.value = meal.id
    }

    fun onDismissMealSheet() {
        selectedMealId.value = null
    }

    fun onToggleLock(meal: PlannedMeal) {
        launchSafely { mealPlanRepository.setMealLocked(meal.id, !meal.locked) }
    }

    fun onReplaceRandomly(meal: PlannedMeal) {
        selectedMealId.value = null
        val targetWeek = uiState.value.weekStart
        launchSafely {
            if (!replaceMeal(targetWeek, meal)) {
                message.value = PlannerMessage.NO_OTHER_RECIPE
            }
        }
    }

    fun onIncrementMealServings(meal: PlannedMeal) = changeMealServings(meal, 1)

    fun onDecrementMealServings(meal: PlannedMeal) = changeMealServings(meal, -1)

    /** Stores an override only when it differs from the week default, so the meal keeps following it otherwise. */
    private fun changeMealServings(meal: PlannedMeal, delta: Int) {
        val weekDefault = uiState.value.defaultServings
        val current = meal.servingsOverride ?: weekDefault
        val target = (current + delta).coerceIn(1, 50)
        if (target == current) return
        launchSafely {
            mealPlanRepository.setMealServings(meal.id, target.takeIf { it != weekDefault })
        }
    }

    fun onRemoveMeal(meal: PlannedMeal) {
        selectedMealId.value = null
        launchSafely { mealPlanRepository.removeMeal(meal.id) }
    }

    fun onEmptySlotClick(slot: MealSlot) = openPicker(slot)

    fun onChooseOtherRecipe(meal: PlannedMeal) {
        selectedMealId.value = null
        openPicker(meal.slot)
    }

    private fun openPicker(slot: MealSlot) {
        pickerQuery.value = ""
        pickerSlot.value = slot
    }

    fun onPickerQueryChange(query: String) {
        pickerQuery.value = query
    }

    fun onDismissPicker() {
        pickerSlot.value = null
    }

    /** A hand-picked dish is locked so that regenerating the week keeps the user's choice. */
    fun onRecipePicked(recipeId: Long) {
        val slot = pickerSlot.value ?: return
        val targetWeek = uiState.value.weekStart
        pickerSlot.value = null
        launchSafely { mealPlanRepository.setMeal(targetWeek, slot, recipeId, locked = true) }
    }

    fun onMessageShown() {
        message.value = null
    }

    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message.value = PlannerMessage.ERROR
            }
        }
    }
}

private fun Set<String>.toggleIgnoringCase(tag: String): Set<String> {
    val existing = firstOrNull { it.equals(tag, ignoreCase = true) }
    return if (existing != null) this - existing else this + tag
}

private fun Set<String>.removeIgnoringCase(tag: String): Set<String> =
    filterNot { it.equals(tag, ignoreCase = true) }.toSet()
