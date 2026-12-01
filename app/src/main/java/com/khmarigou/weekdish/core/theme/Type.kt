package com.khmarigou.weekdish.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.khmarigou.weekdish.R

/*
 * Fraunces (big titles) gives the app its personality; Nunito (everything else) keeps lists,
 * quantities and forms easy to read. Both are variable fonts bundled in res/font, so the app stays
 * fully offline; their SIL Open Font Licenses are shipped in assets/licenses.
 */

private val usedWeights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

/** Fraunces with its "soft" axis at the maximum: rounded terminals that match the app's shapes. */
private const val FRAUNCES_SOFTNESS = 100f

val FrauncesFamily = FontFamily(
    usedWeights.map { weight ->
        Font(
            resId = R.font.fraunces,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight.weight),
                FontVariation.Setting("SOFT", FRAUNCES_SOFTNESS)
            )
        )
    }
)

val NunitoFamily = FontFamily(
    usedWeights.map { weight ->
        Font(
            resId = R.font.nunito,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
        )
    }
)

private val base = Typography()

private fun TextStyle.titles() = copy(fontFamily = FrauncesFamily)

private fun TextStyle.text() = copy(fontFamily = NunitoFamily)

val WeekDishTypography = Typography(
    displayLarge = base.displayLarge.titles(),
    displayMedium = base.displayMedium.titles(),
    displaySmall = base.displaySmall.titles(),
    headlineLarge = base.headlineLarge.titles(),
    headlineMedium = base.headlineMedium.titles(),
    headlineSmall = base.headlineSmall.titles().copy(fontWeight = FontWeight.SemiBold),
    // Screen and sheet titles ("Nouvelle recette", "Modifier le produit") are big titles too.
    titleLarge = base.titleLarge.titles().copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.text().copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.text(),
    bodyLarge = base.bodyLarge.text(),
    bodyMedium = base.bodyMedium.text(),
    bodySmall = base.bodySmall.text(),
    labelLarge = base.labelLarge.text().copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.text().copy(fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.text().copy(fontWeight = FontWeight.SemiBold)
)
