package com.khmarigou.weekdish.feature.shopping

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.core.units.IngredientParser
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.WeekShoppingList
import com.khmarigou.weekdish.domain.model.normalizeIngredientName
import com.khmarigou.weekdish.domain.planner.startOfWeek
import com.khmarigou.weekdish.domain.repository.AppSettingsRepository
import com.khmarigou.weekdish.domain.repository.ShoppingRepository
import com.khmarigou.weekdish.domain.shopping.ObserveWeekShoppingListUseCase
import com.khmarigou.weekdish.domain.shopping.PurchasedItem
import com.khmarigou.weekdish.domain.shopping.RemovedShoppingLines
import com.khmarigou.weekdish.domain.shopping.StorePurchasesUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

class ShoppingViewModel(
    observeWeekShoppingList: ObserveWeekShoppingListUseCase,
    private val shoppingRepository: ShoppingRepository,
    private val storePurchases: StorePurchasesUseCase,
    private val clock: Clock,
    settingsRepository: AppSettingsRepository
) : ViewModel() {

    private val weekStart = MutableStateFlow(today().startOfWeek())
    private val newItemText = MutableStateFlow("")
    private val isStoring = MutableStateFlow(false)
    private val message = MutableStateFlow<ShoppingMessage?>(null)

    private val sources = settingsRepository.observeSettings()
        .map { ListSources(it.isTabVisible(OptionalTab.PLANNER), it.isTabVisible(OptionalTab.PANTRY)) }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val weekList = combine(weekStart, sources, ::Pair).flatMapLatest { (week, source) ->
        observeWeekShoppingList(week, source.planner, source.pantry).map { list -> WeekListState(week, source, list) }
    }

    val uiState: StateFlow<ShoppingUiState> = combine(
        weekList,
        newItemText,
        isStoring,
        message
    ) { (week, source, list), text, storing, currentMessage ->
        val today = today()
        ShoppingUiState(
            isLoading = false,
            weekStart = week,
            today = today,
            isCurrentWeek = week == today.startOfWeek(),
            hasPlannedMeals = list.hasPlannedMeals,
            hasRemovedNeeds = list.hasRemovedNeeds,
            rows = list.toRows(),
            newItemText = text,
            isStoring = storing,
            message = currentMessage,
            usesPlanner = source.planner,
            usesPantry = source.pantry
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ShoppingUiState(weekStart = weekStart.value, today = today())
    )

    /** Read again on each use: the app can stay open past midnight. */
    private fun today(): LocalDate = LocalDate.now(clock)

    fun onPreviousWeek() = weekStart.update { it.minusWeeks(1) }

    fun onNextWeek() = weekStart.update { it.plusWeeks(1) }

    fun onGoToCurrentWeek() = onDateSelected(today())

    /** Shows the week that contains [date]. */
    fun onDateSelected(date: LocalDate) {
        weekStart.value = date.startOfWeek()
    }

    fun onToggleRow(row: ShoppingRowUi) {
        val week = weekStart.value
        launchSafely {
            val manualId = row.manualItemId
            if (manualId != null) {
                shoppingRepository.setManualItemChecked(manualId, !row.checked)
            } else {
                shoppingRepository.setChecked(week, row.id, !row.checked)
            }
        }
    }

    /** Last removed line and its week, kept to undo the removal from the snackbar. */
    private var lastRemoved: Pair<LocalDate, ShoppingRowUi>? = null

    /** Removes any line: a manual item is deleted, a recipe line is hidden until the week's plan needs more of it. */
    fun onRemoveRow(row: ShoppingRowUi) {
        val week = weekStart.value
        lastRemoved = week to row
        launchSafely {
            val manualId = row.manualItemId
            if (manualId != null) {
                shoppingRepository.deleteManualItem(manualId)
            } else {
                shoppingRepository.setRemoved(
                    week,
                    row.id,
                    removed = true,
                    quantity = RemovedShoppingLines.baseQuantity(row.quantity, row.unit)
                )
            }
            message.value = ShoppingMessage.Removed(row.name)
        }
    }

    fun onUndoRemove() {
        val (week, row) = lastRemoved ?: return
        lastRemoved = null
        launchSafely {
            if (row.isManual) {
                shoppingRepository.addManualItem(week, row.name, row.quantity, row.unit)
            } else {
                shoppingRepository.setRemoved(week, row.id, removed = false)
            }
        }
    }

    fun onNewItemTextChange(text: String) {
        newItemText.value = text
    }

    fun onAddManualItem() {
        val parsed = IngredientParser.parseLine(newItemText.value) ?: return
        val name = parsed.note?.let { "${parsed.name} ($it)" } ?: parsed.name
        val week = weekStart.value
        newItemText.value = ""
        launchSafely { shoppingRepository.addManualItem(week, name, parsed.quantity, parsed.unit) }
    }

    /**
     * Checked lines leave the list once bought: they go into the pantry, or, when the pantry tab is hidden,
     * are simply removed like a swipe would (a recipe line comes back if the plan needs more of it).
     */
    fun onStorePurchases() {
        if (isStoring.value) return
        if (!uiState.value.usesPantry) {
            clearCheckedRows()
            return
        }
        val week = weekStart.value
        val purchased = uiState.value.rows.filter { it.checked }.map { row ->
            PurchasedItem(
                name = row.name,
                quantity = row.quantity,
                unit = row.unit,
                checkKey = row.id.takeUnless { row.isManual },
                manualItemId = row.manualItemId
            )
        }
        if (purchased.isEmpty()) return

        isStoring.value = true
        viewModelScope.launch {
            try {
                storePurchases(week, purchased)
                message.value = ShoppingMessage.Stored(purchased.size)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message.value = ShoppingMessage.Error
            } finally {
                isStoring.value = false
            }
        }
    }

    private fun clearCheckedRows() {
        val week = weekStart.value
        val checked = uiState.value.rows.filter { it.checked }
        if (checked.isEmpty()) return
        launchSafely {
            for (row in checked) {
                val manualId = row.manualItemId
                if (manualId != null) {
                    shoppingRepository.deleteManualItem(manualId)
                } else {
                    // Unchecked too, so a line brought back by the plan is not already marked as bought.
                    shoppingRepository.setChecked(week, row.id, checked = false)
                    shoppingRepository.setRemoved(
                        week,
                        row.id,
                        removed = true,
                        quantity = RemovedShoppingLines.baseQuantity(row.quantity, row.unit)
                    )
                }
            }
            message.value = ShoppingMessage.Cleared(checked.size)
        }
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
                message.value = ShoppingMessage.Error
            }
        }
    }
}

/** Which data feeds the list, following the tabs the user shows. */
private data class ListSources(val planner: Boolean, val pantry: Boolean)

private data class WeekListState(val week: LocalDate, val source: ListSources, val list: WeekShoppingList)

/** Lines still to buy come first, then checked ones; each group is alphabetical. */
private fun WeekShoppingList.toRows(): List<ShoppingRowUi> {
    val computed = needs.map { need ->
        ShoppingRowUi(
            id = need.key,
            name = need.name,
            quantity = need.quantity,
            unit = need.unit,
            checked = need.key in checkedKeys,
            recipeTitles = need.recipeTitles
        )
    }
    val manual = manualItems.map { item ->
        ShoppingRowUi(
            id = "manual-${item.id}",
            name = item.name,
            quantity = item.quantity,
            unit = item.unit,
            checked = item.checked,
            manualItemId = item.id
        )
    }
    return (computed + manual).sortedWith(
        compareBy<ShoppingRowUi> { it.checked }.thenBy { normalizeIngredientName(it.name) }
    )
}
