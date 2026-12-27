package com.khmarigou.weekdish.core.recipetext

import org.junit.Assert.assertEquals
import org.junit.Test

class StepDurationFinderTest {

    private fun assertDurations(text: String, vararg seconds: Int) =
        assertEquals(text, seconds.toList(), StepDurationFinder.find(text))

    private val minute = 60
    private val hour = 3600

    @Test
    fun `finds simple durations`() {
        assertDurations("Cuire 20 min à feu doux.", 20 * minute)
        assertDurations("Laisser reposer 5 minutes.", 5 * minute)
        assertDurations("Mixer 30 secondes", 30)
        assertDurations("Micro-ondes 45 s.", 45)
        assertDurations("Enfourner 1 h", hour)
        assertDurations("Cuire 20\u00A0min", 20 * minute)
        assertDurations("Bake for 25 mins until golden.", 25 * minute)
        assertDurations("Give it a 20-minute rest", 20 * minute)
        assertDurations("Laisser au frais 12 h", 12 * hour)
    }

    @Test
    fun `finds hours with minutes and minutes with seconds`() {
        assertDurations("Cuire 1h30 à 180 °C", 90 * minute)
        assertDurations("Cuire 1 h 30 min", 90 * minute)
        assertDurations("Cuire 1 heure et 15 minutes", 75 * minute)
        assertDurations("Simmer 1 hour 10 minutes", 70 * minute)
        assertDurations("Cuire 1 min 30.", 90)
        assertDurations("Cuire 2 min 30 s", 150)
    }

    @Test
    fun `finds decimals and fractions`() {
        assertDurations("Mijoter 1,5 h", 90 * minute)
        assertDurations("Mijoter 1/2 heure", 30 * minute)
        assertDurations("Simmer 1 1/2 hours", 90 * minute)
        assertDurations("Simmer 2 ½ hours", 150 * minute)
    }

    @Test
    fun `finds durations in words`() {
        assertDurations("Laisser lever une heure.", hour)
        assertDurations("Laisser lever une heure et demie.", 90 * minute)
        assertDurations("Attendre une demi-heure", 30 * minute)
        assertDurations("Attendre un quart d'heure", 15 * minute)
        assertDurations("Attendre trois quarts d’heure", 45 * minute)
        assertDurations("Rest for half an hour", 30 * minute)
        assertDurations("Rest for an hour and a half", 90 * minute)
        assertDurations("Rest for one and a half hours", 90 * minute)
        assertDurations("Rest for a quarter of an hour", 15 * minute)
    }

    @Test
    fun `a range gives both ends`() {
        assertDurations("Cuire 10 à 15 minutes", 10 * minute, 15 * minute)
        assertDurations("Cuire 10-15 min", 10 * minute, 15 * minute)
        assertDurations("Cuire entre 10 et 15 min", 10 * minute, 15 * minute)
        assertDurations("Cook between 10 and 15 minutes", 10 * minute, 15 * minute)
        assertDurations("Bake 8 to 10 minutes", 8 * minute, 10 * minute)
        assertDurations("Cuire 45 min à 1 h", 45 * minute, hour)
        assertDurations("Cuire 1 h 30 à 2 h", 90 * minute, 2 * hour)
    }

    @Test
    fun `keeps the order of the text without repeats`() {
        assertDurations("Cuire 10 min, retourner, puis 5 min et encore 10 min.", 10 * minute, 5 * minute)
    }

    @Test
    fun `ignores numbers that are not durations`() {
        assertDurations("Préchauffer le four à 180 °C (th. 6).")
        assertDurations("Ajouter 200 g de farine et 30 ml de lait.")
        assertDurations("Mélanger une seconde fois.")
        assertDurations("Use a second bowl.")
        assertDurations("Ajouter 2 sachets et 3 haricots.")
        assertDurations("Cuire 20 minimum")
        assertDurations("Laisser reposer une nuit")
        assertDurations("")
    }

    @Test
    fun `ignores a neighbouring quantity or oven setting`() {
        assertDurations("Four th. 6 - 20 min", 20 * minute)
        assertDurations("Four 180 °C - 20 min", 20 * minute)
        assertDurations("Cuire 1 h 30 g de beurre", hour)
        assertDurations("Cuire 10 min 20 crêpes", 10 * minute)
    }

    @Test
    fun `ignores days and more than a day`() {
        assertDurations("Laisser mariner 2 jours")
        assertDurations("Laisser mariner 48 h")
        assertDurations("Laisser mariner 24 à 48 h", 24 * hour)
    }
}
