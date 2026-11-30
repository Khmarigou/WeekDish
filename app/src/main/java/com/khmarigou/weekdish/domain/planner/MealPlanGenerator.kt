package com.khmarigou.weekdish.domain.planner

import com.khmarigou.weekdish.domain.model.MealSlot
import com.khmarigou.weekdish.domain.model.Recipe
import kotlin.random.Random

data class MealPlanFilters(
    /** A recipe must carry every one of these tags (case-insensitive). */
    val requiredTags: Set<String> = emptySet(),
    /** A recipe carrying any of these tags (case-insensitive) is never planned, e.g. desserts. */
    val excludedTags: Set<String> = emptySet(),
    /** Maximum prep + cook time; recipes without any time set are accepted. */
    val maxTotalMinutes: Int? = null
)

enum class GenerationOutcome {
    FILLED,
    FILLED_WITH_DUPLICATES,
    NO_MATCHING_RECIPE,
    NOTHING_TO_FILL
}

data class GenerationResult(
    val assignments: Map<MealSlot, Long>,
    val outcome: GenerationOutcome
)

/**
 * Randomly assigns recipes to meal slots. Deterministic for a given [random] seed.
 * Avoids repeating a recipe in the week while unused candidates remain; once they run out,
 * repeats are allowed but never on two adjacent slots when another candidate exists.
 */
class MealPlanGenerator(private val random: Random) {

    fun generate(
        recipes: List<Recipe>,
        slotsToFill: Collection<MealSlot>,
        lockedMeals: Map<MealSlot, Long>,
        filters: MealPlanFilters = MealPlanFilters()
    ): GenerationResult {
        val orderedSlots = slotsToFill.filterNot { it in lockedMeals }.distinct().sorted()
        if (orderedSlots.isEmpty()) {
            return GenerationResult(emptyMap(), GenerationOutcome.NOTHING_TO_FILL)
        }

        val candidateIds = recipes.filter { it.matches(filters) }.map { it.id }.distinct()
        if (candidateIds.isEmpty()) {
            return GenerationResult(emptyMap(), GenerationOutcome.NO_MATCHING_RECIPE)
        }

        val lockedRecipeIds = lockedMeals.values.toSet()
        val freshPool = candidateIds.filterNot { it in lockedRecipeIds }.shuffled(random).toMutableList()
        val repeatPool = mutableListOf<Long>()
        val assignments = mutableMapOf<MealSlot, Long>()
        var hasDuplicates = false

        fun recipeAt(index: Int): Long? {
            val slot = MealSlot.ALL.getOrNull(index) ?: return null
            return assignments[slot] ?: lockedMeals[slot]
        }

        for (slot in orderedSlots) {
            val neighbours = setOfNotNull(recipeAt(slot.index - 1), recipeAt(slot.index + 1))
            val picked = if (freshPool.isNotEmpty()) {
                freshPool.removeAt(0)
            } else {
                hasDuplicates = true
                if (repeatPool.isEmpty()) repeatPool += candidateIds.shuffled(random)
                val position = repeatPool.indexOfFirst { it !in neighbours }.takeIf { it >= 0 } ?: 0
                repeatPool.removeAt(position)
            }
            assignments[slot] = picked
        }

        return GenerationResult(
            assignments = assignments,
            outcome = if (hasDuplicates) GenerationOutcome.FILLED_WITH_DUPLICATES else GenerationOutcome.FILLED
        )
    }

    private fun Recipe.matches(filters: MealPlanFilters): Boolean {
        val tagsMatch = filters.requiredTags.all { required ->
            tags.any { it.equals(required, ignoreCase = true) }
        }
        val notExcluded = filters.excludedTags.none { excluded ->
            tags.any { it.equals(excluded, ignoreCase = true) }
        }
        val timeMatches = filters.maxTotalMinutes == null ||
            totalTimeMinutes == 0 ||
            totalTimeMinutes <= filters.maxTotalMinutes
        return tagsMatch && notExcluded && timeMatches
    }
}
