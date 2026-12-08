package com.khmarigou.weekdish.core.recipetext

import com.khmarigou.weekdish.domain.model.ImportedRecipeDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FreeTextRecipeParserTest {

    private fun parseFixture(name: String, suggestedTitle: String? = null): ImportedRecipeDraft? {
        val text = requireNotNull(javaClass.getResource("/freetext/$name")) { "Missing fixture $name" }
            .readText(Charsets.UTF_8)
        return FreeTextRecipeParser.parse(text, suggestedTitle)
    }

    private fun requireFixture(name: String): ImportedRecipeDraft =
        requireNotNull(parseFixture(name)) { "No recipe found in $name" }

    @Test
    fun `instagram caption without headings is split by its clues`() {
        val draft = requireFixture("instagram_fondant.txt")

        assertEquals("Fondant au chocolat express", draft.title)
        assertEquals(6, draft.baseServings)
        assertEquals(10, draft.prepTimeMinutes)
        assertEquals(20, draft.cookTimeMinutes)
        assertEquals(
            listOf("200g de chocolat noir", "100 g de beurre", "4 oeufs", "80 g de sucre", "1 c. à soupe de farine"),
            draft.rawIngredientLines
        )
        assertEquals(
            listOf(
                "Faire fondre le chocolat et le beurre au micro-ondes.",
                "Ajouter le sucre, puis les oeufs un par un en mélangeant bien.",
                "Incorporer la farine.",
                "Verser dans un moule beurré et cuire 20 min à 180°C."
            ),
            draft.steps
        )
    }

    @Test
    fun `blog recipe uses its headings and keeps the intro as description`() {
        val draft = requireFixture("blog_crepes.txt")

        assertEquals("Crêpes faciles", draft.title)
        assertEquals("Une recette inratable pour la Chandeleur.", draft.description)
        assertEquals(4, draft.baseServings)
        assertEquals(
            listOf("250 g de farine", "4 œufs", "50 cl de lait", "1 pincée de sel", "50 g de beurre fondu"),
            draft.rawIngredientLines
        )
        assertEquals(5, draft.steps.size)
        assertEquals("Mettre la farine dans un saladier et creuser un puits.", draft.steps.first())
    }

    @Test
    fun `note without headings recognises ingredients written without quantity`() {
        val draft = requireFixture("note_quiche.txt")

        assertEquals("Quiche lorraine", draft.title)
        assertEquals(
            listOf(
                "1 pâte brisée", "200 g de lardons", "3 oeufs", "20 cl de crème fraîche", "20 cl de lait",
                "Muscade", "Sel", "poivre"
            ),
            draft.rawIngredientLines
        )
        assertEquals(5, draft.steps.size)
    }

    @Test
    fun `prose recipe is split into sentences and its ingredients are taken from the steps`() {
        val draft = requireFixture("prose_omelette.txt")

        assertEquals("Omelette aux champignons", draft.title)
        assertEquals(4, draft.steps.size)
        assertEquals("Faites fondre 20 g de beurre dans une poêle.", draft.steps.first())
        assertEquals(
            listOf("20 g de beurre", "150 g de champignons émincés", "3 œufs", "une pincée de sel"),
            draft.rawIngredientLines
        )
    }

    @Test
    fun `english recipe with inline ingredients and inline numbered steps`() {
        val draft = requireFixture("pancakes_en.txt")

        assertEquals("Fluffy pancakes", draft.title)
        assertEquals(4, draft.baseServings)
        assertEquals(10, draft.prepTimeMinutes)
        assertEquals(15, draft.cookTimeMinutes)
        assertEquals(listOf("1 cup flour", "2 eggs", "1 cup milk", "1 tbsp sugar"), draft.rawIngredientLines)
        assertEquals(
            listOf(
                "Whisk the flour and sugar in a bowl.",
                "Add the eggs and milk and whisk until smooth.",
                "Cook ladlefuls in a hot pan for 2 minutes on each side."
            ),
            draft.steps
        )
    }

    @Test
    fun `emoji numbering is read and ingredient group labels are dropped`() {
        val draft = requireFixture("keycap_tarte.txt")

        assertEquals("Tarte aux pommes", draft.title)
        assertEquals(
            listOf("1 pâte brisée", "4 pommes", "30 g de sucre", "1 sachet de sucre vanillé"),
            draft.rawIngredientLines
        )
        assertEquals(
            listOf(
                "Préchauffer le four à 200°C.",
                "Éplucher et couper les pommes en lamelles.",
                "Disposer les pommes sur la pâte, saupoudrer de sucre.",
                "Enfourner 30 minutes."
            ),
            draft.steps
        )
    }

    @Test
    fun `quantity written after the name is an ingredient`() {
        val draft = requireFixture("guacamole_en.txt")

        assertEquals("Guacamole", draft.title)
        assertEquals(listOf("Avocados 2", "Lime 1", "Red onion: 1/2", "Cilantro", "Salt"), draft.rawIngredientLines)
        assertEquals(3, draft.steps.size)
    }

    @Test
    fun `a dish named after an ingredient is still a title and tips become the description`() {
        val draft = requireFixture("pesto_notes.txt")

        assertEquals("Pâtes au pesto", draft.title)
        assertEquals(listOf("250 g de pâtes", "3 c. à soupe de pesto", "Parmesan"), draft.rawIngredientLines)
        assertEquals(2, draft.steps.size)
        assertEquals("Ajoutez quelques pignons grillés pour plus de croquant.", draft.description)
    }

    @Test
    fun `social noise is removed and the link is kept as source`() {
        val draft = requireFixture("social_houmous.txt")

        assertEquals("Le meilleur houmous maison", draft.title)
        assertEquals("https://exemple.fr/houmous", draft.sourceUrl)
        assertEquals("Recette complète sur mon blog", draft.description)
        assertEquals(
            listOf("400 g de pois chiches", "2 c. à soupe de tahini", "1 citron", "1 gousse d'ail"),
            draft.rawIngredientLines
        )
        assertEquals(
            listOf("Mixer le tout avec un filet d'huile d'olive jusqu'à obtenir une texture lisse."),
            draft.steps
        )
    }

    @Test
    fun `a message that is not a recipe gives nothing`() {
        assertNull(parseFixture("not_a_recipe.txt"))
        assertNull(FreeTextRecipeParser.parse(""))
        assertNull(FreeTextRecipeParser.parse("  \n #food 😋 \n"))
    }

    @Test
    fun `suggested title wins and its copy in the text is not an ingredient`() {
        val draft = FreeTextRecipeParser.parse(
            "Crêpes\n250 g de farine\n4 oeufs\nMélanger le tout.",
            suggestedTitle = "Crêpes"
        )

        assertEquals("Crêpes", draft?.title)
        assertEquals(listOf("250 g de farine", "4 oeufs"), draft?.rawIngredientLines)
        assertEquals(listOf("Mélanger le tout."), draft?.steps)
    }

    @Test
    fun `missing servings fall back to the default`() {
        val draft = FreeTextRecipeParser.parse("250 g de farine\nMélanger.", defaultServings = 2)

        assertEquals(2, draft?.baseServings)
        assertEquals("", draft?.title)
    }

    @Test
    fun `ingredients already in the app help without a quantity`() {
        val draft = FreeTextRecipeParser.parse(
            "Ma salade d'été\nRoquette\nTomates cerises\nMélanger avec la vinaigrette.",
            knownIngredients = setOf("roquette")
        )

        assertEquals(listOf("Roquette", "Tomates cerises"), draft?.rawIngredientLines)
    }

    @Test
    fun `step mentions of an ingredient already listed are not added twice and repeats are summed`() {
        val draft = FreeTextRecipeParser.parse(
            "Gâteau\n100 g de farine\nAjouter 50 g de sucre puis 100 g de farine. Ajouter encore 20 g de sucre."
        )

        assertEquals(listOf("100 g de farine", "70 g sucre"), draft?.rawIngredientLines)
    }

    @Test
    fun `ingredients separated by dashes on one line are split`() {
        val draft = requireFixture("tiktok_crepes_dashes.txt")

        assertEquals("Mes crêpes du dimanche", draft.title)
        assertEquals(
            listOf("250 g de farine", "50 cl de lait", "4 œufs", "1 càs de sucre vanillé (optionnel)"),
            draft.rawIngredientLines
        )
        assertEquals(listOf("Mélanger la farine et les œufs.", "Ajouter le lait petit à petit."), draft.steps)
    }

    @Test
    fun `a step saying followed by is not taken for a call to follow the author`() {
        val draft = FreeTextRecipeParser.parse(
            """
            Ingredients:
            3 eggs
            1 cup flour
            Instructions:
            Dredge the chicken in the flour, followed by the eggs.
            Follow me for more recipes
            """.trimIndent()
        )

        assertEquals(listOf("Dredge the chicken in the flour, followed by the eggs."), draft?.steps)
    }

    @Test
    fun `a caption with only ingredients, under a heading with an article, is a recipe without steps`() {
        val draft = requireFixture("tiktok_tortillas_no_steps.txt")

        assertEquals("Galettes de blé maison", draft.title)
        assertEquals(listOf("300gr de farine", "5gr de sel", "150ml eau bouillante"), draft.rawIngredientLines)
        assertEquals(emptyList<String>(), draft.steps)
    }

    @Test
    fun `a step starting like a heading with an article stays a step`() {
        val draft = FreeTextRecipeParser.parse(
            """
            Les ingrédients
            200 g de farine
            La préparation :
            Mélanger la farine et l'eau.
            La préparation doit reposer.
            """.trimIndent()
        )

        assertEquals(listOf("200 g de farine"), draft?.rawIngredientLines)
        assertEquals(listOf("Mélanger la farine et l'eau.", "La préparation doit reposer."), draft?.steps)
    }

    @Test
    fun `a recipe heading followed by ingredients announces the whole recipe`() {
        val draft = requireFixture("tiktok_blondies_recipe_heading.txt")

        assertEquals(
            listOf(
                "180g of unsalted butter, melted", "120g of brown sugar", "2 eggs", "1 tsp of vanilla extract",
                "250g of plain flour", "100g of white chocolate, chopped", "150g of speculoos spread"
            ),
            draft.rawIngredientLines
        )
        assertEquals(
            listOf(
                "Add the butter and sugar to a bowl and whisk. Crack in the eggs, then whisk again.",
                "Add the flour. Mix well.",
                "Place in the oven at 160-180 °C (depends on the oven) for 20-25 mins."
            ),
            draft.steps
        )
    }

    @Test
    fun `a recipe heading after the ingredients still announces the steps`() {
        val draft = FreeTextRecipeParser.parse("Vinaigrette\nHuile\nVinaigre\nLa recette :\nUn bol, un fouet, et c'est tout.")

        assertEquals("Vinaigrette", draft?.title)
        assertEquals(listOf("Huile", "Vinaigre"), draft?.rawIngredientLines)
        assertEquals(listOf("Un bol, un fouet, et c'est tout."), draft?.steps)
    }

    @Test
    fun `a recipe heading followed by prose gives steps`() {
        val draft = FreeTextRecipeParser.parse("Couscous express\nLa recette :\nFaites gonfler 200 g de semoule.\nAjoutez le beurre.")

        assertEquals("Couscous express", draft?.title)
        assertEquals(listOf("Faites gonfler 200 g de semoule.", "Ajoutez le beurre."), draft?.steps)
        assertEquals(listOf("200 g de semoule"), draft?.rawIngredientLines)
    }

    @Test
    fun `ingredients separated by emojis on one line are split`() {
        val draft = requireFixture("instagram_cookies_emoji_bullets.txt")

        assertEquals(
            listOf(
                "180g ground oats", "60g rice flour (or plain flour)", "80g chocolate chips", "50ml almond milk",
                "2g baking powder", "pinch of salt"
            ),
            draft.rawIngredientLines
        )
        assertEquals(5, draft.steps.size)
        assertEquals("Set the oven to 180C fan.", draft.steps.first())
        assertEquals(true, draft.description.startsWith("Honestly the best cookies"))
    }

    @Test
    fun `a different emoji before each ingredient also separates them`() {
        val draft = FreeTextRecipeParser.parse("Gâteau 🍰 au 🍫 chocolat\n🧈 100 g de beurre 🥚 3 œufs 🍫 200 g de chocolat\nMélanger 🥣 et cuire 🔥 20 min.")

        assertEquals("Gâteau au chocolat", draft?.title)
        assertEquals(listOf("100 g de beurre", "3 œufs", "200 g de chocolat"), draft?.rawIngredientLines)
        assertEquals(listOf("Mélanger et cuire 20 min."), draft?.steps)
    }
}
