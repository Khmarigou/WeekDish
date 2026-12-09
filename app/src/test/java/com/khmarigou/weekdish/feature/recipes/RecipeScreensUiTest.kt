package com.khmarigou.weekdish.feature.recipes

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.theme.WeekDishTheme
import com.khmarigou.weekdish.core.ui.SKELETON_TAG
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.domain.model.ImportFailureReason
import com.khmarigou.weekdish.domain.model.Recipe
import com.khmarigou.weekdish.domain.model.RecipeStep
import com.khmarigou.weekdish.domain.model.RecipeViewMode
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailContent
import com.khmarigou.weekdish.feature.recipes.detail.RecipeDetailUiState
import com.khmarigou.weekdish.feature.recipes.detail.ScaledIngredientUi
import com.khmarigou.weekdish.feature.recipes.detail.ShareFormat
import com.khmarigou.weekdish.feature.recipes.edit.RECIPE_PHOTO_TAG
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditContent
import com.khmarigou.weekdish.feature.recipes.edit.RecipeEditUiState
import com.khmarigou.weekdish.feature.recipes.edit.RecipeTagActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class RecipeScreensUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `RecipesScreenContent list mode shows one line per recipe and toggles back to grid`() {
        var toggled = false
        var openedId: Long? = null
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        hasAnyRecipes = true,
                        viewMode = RecipeViewMode.LIST,
                        recipes = listOf(
                            Recipe(id = 7L, title = "Velouté de potimarron"),
                            Recipe(id = 8L, title = "Quiche lorraine")
                        )
                    ),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = { openedId = it },
                    onAddRecipeClick = {},
                    onToggleViewMode = { toggled = true }
                )
            }
        }

        composeRule.onNodeWithText("Velouté de potimarron").assertIsDisplayed().performClick()
        assertEquals(7L, openedId)

        composeRule.onNodeWithContentDescription("Afficher les recettes en grille").performClick()
        assertTrue(toggled)
    }

    @Test
    fun `RecipesScreenContent search bar tells how many recipes it searches`() {
        var count by mutableIntStateOf(42)
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        hasAnyRecipes = true,
                        searchableCount = count,
                        recipes = listOf(Recipe(id = 1L, title = "Quiche lorraine"))
                    ),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onToggleViewMode = {}
                )
            }
        }

        composeRule.onNodeWithText("Rechercher parmi 42 recettes").assertIsDisplayed()
        count = 1
        composeRule.onNodeWithText("Rechercher parmi 1 recette").assertIsDisplayed()
    }

    @Test
    fun `RecipesScreenContent shows skeletons instead of the empty state while loading`() {
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(isLoading = true),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {}
                )
            }
        }

        // Regression: "Aucune recette" used to flash before the recipes were loaded.
        composeRule.onAllNodesWithTag(SKELETON_TAG).assertCountEquals(6)
        composeRule.onNodeWithText("Aucune recette").assertDoesNotExist()
    }

    @Test
    fun `RecipesScreenContent add button opens menu for manual and web import`() {
        var manualClicked = false
        var importClicked = false
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = { manualClicked = true },
                    onOpenImportClick = { importClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Aucune recette").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ajouter une recette").performClick()
        composeRule.onNodeWithText("Nouvelle recette").assertIsDisplayed()
        composeRule.onNodeWithText("Importer depuis un lien").assertIsDisplayed().performClick()
        assertTrue(importClicked)

        composeRule.onNodeWithContentDescription("Ajouter une recette").performClick()
        composeRule.onNodeWithText("Nouvelle recette").performClick()
        assertTrue(manualClicked)
    }

    @Test
    fun `RecipesScreenContent add menu imports a recipe file and reports invalid ones`() {
        var importFileClicked = false
        var errorShown = false
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(showFileImportError = true),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onImportFileClick = { importFileClicked = true },
                    onFileImportErrorShown = { errorShown = true }
                )
            }
        }

        composeRule.onNodeWithText("Aucune recette reconnue dans ce fichier.").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ajouter une recette").performClick()
        composeRule.onNodeWithText("Importer un fichier de recette").performClick()
        assertTrue(importFileClicked)
        composeRule.waitUntil(timeoutMillis = 10_000) { errorShown }
    }

    @Test
    fun `RecipesScreenContent imports from text and offers manual entry when nothing is recognised`() {
        var state by mutableStateOf(RecipesUiState())
        var submitted = false
        var manualClicked = false
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = state,
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = { manualClicked = true },
                    onOpenTextImportClick = { state = state.copy(showTextImportDialog = true) },
                    onImportTextChange = { state = state.copy(importText = it) },
                    onSubmitTextImport = {
                        submitted = true
                        state = state.copy(textImportNotRecognized = true)
                    },
                    onDismissTextImport = { state = RecipesUiState() }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Ajouter une recette").performClick()
        composeRule.onNodeWithText("Depuis un texte").performClick()
        composeRule.onNodeWithText("Importer depuis un texte").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("Salut, tu viens ce soir ?")
        assertEquals("Salut, tu viens ce soir ?", state.importText)
        composeRule.onNodeWithText("Analyser").performClick()
        assertTrue(submitted)

        composeRule.onNodeWithText("Aucune recette reconnue dans ce texte.").assertIsDisplayed()
        composeRule.onNodeWithText("Saisir manuellement").performScrollTo().performClick()
        assertTrue(manualClicked)
    }

    @Test
    fun `RecipesScreenContent link from a social network points to the text import`() {
        var textImportOpened = false
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(
                        showImportDialog = true,
                        importUrl = "https://www.instagram.com/p/abc/",
                        importError = ImportFailureReason.SOCIAL_NETWORK
                    ),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onOpenTextImportClick = { textImportOpened = true }
                )
            }
        }

        composeRule.onNodeWithText(
            "Cette publication ne peut pas être importée par son lien. Copiez le texte de la publication, puis importez-le depuis un texte."
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Saisir manuellement").assertDoesNotExist()
        composeRule.onNodeWithText("Importer depuis un texte").performClick()
        assertTrue(textImportOpened)
    }

    @Test
    fun `RecipesScreenContent web search asks for a query then launches the search`() {
        var searchedQuery: String? = null
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onWebSearch = { searchedQuery = it }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Ajouter une recette").performClick()
        composeRule.onNodeWithText("Rechercher sur le web").performClick()
        composeRule.onNodeWithText("Rechercher une recette").assertIsDisplayed()
        composeRule.onNode(hasSetTextAction()).performTextInput("  gratin dauphinois ")
        composeRule.onNodeWithText("Rechercher").performClick()

        assertEquals("gratin dauphinois", searchedQuery)
        composeRule.onNodeWithText("Rechercher une recette").assertDoesNotExist()
    }

    @Test
    fun `RecipeDetailContent displays scaled ingredients bullet steps and increments servings`() {
        var incremented = false
        composeRule.setContent {
            WeekDishTheme {
                RecipeDetailContent(
                    uiState = RecipeDetailUiState(
                        isLoading = false,
                        recipe = Recipe(
                            id = 1L,
                            title = "Crêpes",
                            baseServings = 4,
                            steps = listOf(RecipeStep(1L, 1, "Mélanger le tout."))
                        ),
                        desiredServings = 6,
                        scaledIngredients = listOf(
                            ScaledIngredientUi("Farine", 300.0, MeasurementUnit.GRAM, null)
                        )
                    ),
                    onBackClick = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onDismissDelete = {},
                    onConfirmDelete = {},
                    onIncrementServings = { incremented = true },
                    onDecrementServings = {}
                )
            }
        }

        composeRule.onNodeWithText("300 g · Farine").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Mélanger le tout.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Augmenter le nombre de personnes").performClick()
        assertTrue(incremented)
    }

    @Test
    fun `the share button offers a WeekDish file, sending or saving a PDF, or printing`() {
        val chosen = mutableListOf<ShareFormat>()
        composeRule.setContent {
            WeekDishTheme {
                RecipeDetailContent(
                    uiState = RecipeDetailUiState(isLoading = false, recipe = Recipe(id = 1L, title = "Crêpes")),
                    onBackClick = {},
                    onEditClick = {},
                    onDeleteClick = {},
                    onDismissDelete = {},
                    onConfirmDelete = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onShareClick = { chosen += it }
                )
            }
        }

        composeRule.onNodeWithContentDescription("Partager la recette").performClick()
        composeRule.onNodeWithText("Envoyer en PDF").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Envoyer en PDF").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Partager la recette").performClick()
        composeRule.onNodeWithText("Fichier WeekDish").performClick()
        composeRule.onNodeWithContentDescription("Partager la recette").performClick()
        composeRule.onNodeWithText("Imprimer").performClick()
        composeRule.onNodeWithContentDescription("Partager la recette").performClick()
        composeRule.onNodeWithText("Enregistrer le PDF").performClick()

        assertEquals(
            listOf(ShareFormat.PDF, ShareFormat.WEEKDISH_FILE, ShareFormat.PRINT, ShareFormat.SAVE_PDF),
            chosen
        )
    }

    @Test
    fun `RecipeEditContent accepts title multiline ingredients and steps and triggers save`() {
        var uiState by mutableStateOf(RecipeEditUiState())
        var saved = false
        composeRule.setContent {
            WeekDishTheme {
                RecipeEditContent(
                    uiState = uiState,
                    onBackClick = {},
                    onSaveClick = { saved = true },
                    onTitleChange = { uiState = uiState.copy(title = it) },
                    onIngredientsTextChange = { uiState = uiState.copy(ingredientsText = it) },
                    onStepsTextChange = {},
                    onDescriptionChange = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onPrepTimeChange = {},
                    onCookTimeChange = {},
                    tagActions = RecipeTagActions()
                )
            }
        }

        val textFields = composeRule.onAllNodes(hasSetTextAction())
        textFields[0].performTextInput("Tarte aux pommes")
        textFields[1].performTextInput("3 pommes")
        composeRule.onNodeWithText("Enregistrer").performClick()
        assertEquals("Tarte aux pommes", uiState.title)
        assertEquals("3 pommes", uiState.ingredientsText)
        assertTrue(saved)
    }

    @Test
    fun `RecipeEditContent photo header offers camera gallery and removal`() {
        var uiState by mutableStateOf(RecipeEditUiState())
        var tookPhoto = false
        var pickedGallery = false
        var removed = false
        composeRule.setContent {
            WeekDishTheme {
                RecipeEditContent(
                    uiState = uiState,
                    onBackClick = {},
                    onSaveClick = {},
                    onTitleChange = {},
                    onIngredientsTextChange = {},
                    onStepsTextChange = {},
                    onDescriptionChange = {},
                    onIncrementServings = {},
                    onDecrementServings = {},
                    onPrepTimeChange = {},
                    onCookTimeChange = {},
                    tagActions = RecipeTagActions(),
                    onTakePhoto = { tookPhoto = true },
                    onPickFromGallery = { pickedGallery = true },
                    onRemoveImage = { removed = true }
                )
            }
        }

        composeRule.onNodeWithText("Ajouter une photo").assertIsDisplayed()
        composeRule.onNodeWithTag(RECIPE_PHOTO_TAG).performClick()
        composeRule.onNodeWithText("Retirer la photo").assertDoesNotExist()
        composeRule.onNodeWithText("Prendre une photo").performClick()
        assertTrue(tookPhoto)

        composeRule.onNodeWithTag(RECIPE_PHOTO_TAG).performClick()
        composeRule.onNodeWithText("Choisir dans la galerie").performClick()
        assertTrue(pickedGallery)

        uiState = uiState.copy(imageUri = "file:///photo.jpg")
        composeRule.onNodeWithText("Ajouter une photo").assertDoesNotExist()
        composeRule.onNodeWithTag(RECIPE_PHOTO_TAG).performClick()
        composeRule.onNodeWithText("Retirer la photo").performClick()
        assertTrue(removed)
    }

    @Test
    fun `settings button carries a badge while an update is waiting`() {
        var showBadge by mutableStateOf(true)
        var settingsOpened = false
        composeRule.setContent {
            WeekDishTheme {
                RecipesScreenContent(
                    uiState = RecipesUiState(hasAnyRecipes = true, recipes = listOf(Recipe(id = 1L, title = "Quiche lorraine"))),
                    onSearchQueryChange = {},
                    onTagSelected = {},
                    onRecipeClick = {},
                    onAddRecipeClick = {},
                    onSettingsClick = { settingsOpened = true },
                    showSettingsBadge = showBadge
                )
            }
        }

        composeRule.onNodeWithText("!").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Réglages, mise à jour disponible").performClick()
        assertTrue(settingsOpened)

        showBadge = false
        composeRule.onNodeWithText("!").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Réglages").assertIsDisplayed()
    }
}
