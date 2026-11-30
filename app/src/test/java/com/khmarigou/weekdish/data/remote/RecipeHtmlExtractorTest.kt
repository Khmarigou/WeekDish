package com.khmarigou.weekdish.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeHtmlExtractorTest {

    private val extractor = RecipeHtmlExtractor()

    @Test
    fun `extract parses single JSON-LD Recipe object`() {
        val html = """
            <!doctype html>
            <html>
            <head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@type": "Recipe",
                "name": "Quiche &amp; l&eacute;gumes",
                "description": "Une quiche maison simple.",
                "recipeYield": "6 personnes",
                "prepTime": "PT15M",
                "cookTime": "PT35M",
                "recipeCategory": "Plat principal",
                "keywords": "Rapide, Végétarien",
                "image": {
                  "@type": "ImageObject",
                  "url": "https://example.com/images/quiche.jpg"
                },
                "recipeIngredient": [
                  "200 g de farine",
                  "3 œufs",
                  "25 cl de crème"
                ],
                "recipeInstructions": [
                  { "@type": "HowToStep", "text": "Préchauffer le four à 180 °C." },
                  { "@type": "HowToStep", "text": "Mélanger tous les ingrédients." }
                ]
              }
              </script>
            </head>
            <body></body>
            </html>
        """.trimIndent()

        val draft = extractor.extract(html, "https://example.com/quiche")
        assertNotNull(draft)
        draft ?: return
        assertEquals("Quiche & légumes", draft.title)
        assertEquals("Une quiche maison simple.", draft.description)
        assertEquals(6, draft.baseServings)
        assertEquals(15, draft.prepTimeMinutes)
        assertEquals(35, draft.cookTimeMinutes)
        assertEquals("https://example.com/images/quiche.jpg", draft.imageUri)
        assertEquals("https://example.com/quiche", draft.sourceUrl)
        assertEquals(listOf("200 g de farine", "3 œufs", "25 cl de crème"), draft.rawIngredientLines)
        assertEquals(
            listOf("Préchauffer le four à 180 °C.", "Mélanger tous les ingrédients."),
            draft.steps
        )
    }

    @Test
    fun `extract parses JSON-LD graph with HowToSection and relative image`() {
        val html = """
            <html><head>
              <script type="application/ld+json">
              {
                "@context": "https://schema.org",
                "@graph": [
                  { "@type": "WebPage", "name": "Blog" },
                  {
                    "@type": ["Recipe"],
                    "name": "Gâteau au chocolat",
                    "recipeYield": ["8 parts"],
                    "totalTime": "PT45M",
                    "image": ["/img/gateau.webp"],
                    "recipeIngredient": ["200 g de chocolat", "100 g de beurre"],
                    "recipeInstructions": [
                      {
                        "@type": "HowToSection",
                        "name": "Appareil",
                        "itemListElement": [
                          { "@type": "HowToStep", "text": "Faire fondre le chocolat." },
                          { "@type": "HowToStep", "text": "Enfourner 25 minutes." }
                        ]
                      }
                    ]
                  }
                ]
              }
              </script>
            </head></html>
        """.trimIndent()

        val draft = extractor.extract(html, "https://cuisine.example.fr/recette/gateau")
        assertNotNull(draft)
        draft ?: return
        assertEquals("Gâteau au chocolat", draft.title)
        assertEquals(8, draft.baseServings)
        assertEquals(45, draft.prepTimeMinutes)
        assertEquals("https://cuisine.example.fr/img/gateau.webp", draft.imageUri)
        assertEquals(listOf("Faire fondre le chocolat.", "Enfourner 25 minutes."), draft.steps)
    }

    @Test
    fun `extract parses top-level JSON-LD array`() {
        val html = """
            <html><head>
              <script type="application/ld+json">
              [
                { "@type": "BreadcrumbList" },
                {
                  "@type": "http://schema.org/Recipe",
                  "name": "Soupe de tomates",
                  "recipeIngredient": ["1 kg de tomates"],
                  "recipeInstructions": "Mixer les tomates.\nServir chaud."
                }
              ]
              </script>
            </head></html>
        """.trimIndent()

        val draft = extractor.extract(html, "https://example.com/soupe")
        assertNotNull(draft)
        draft ?: return
        assertEquals("Soupe de tomates", draft.title)
        assertEquals(listOf("1 kg de tomates"), draft.rawIngredientLines)
        assertEquals(listOf("Mixer les tomates.", "Servir chaud."), draft.steps)
    }

    @Test
    fun `extract falls back to Microdata when JSON-LD is absent`() {
        val html = """
            <html>
            <head><meta property="og:image" content="https://example.com/og.jpg" /></head>
            <body>
              <div itemscope itemtype="https://schema.org/Recipe">
                <h1 itemprop="name">Crêpes simples</h1>
                <meta itemprop="prepTime" content="PT10M" />
                <meta itemprop="cookTime" content="PT20M" />
                <span itemprop="recipeYield">4</span>
                <ul>
                  <li itemprop="recipeIngredient">250 g de farine</li>
                  <li itemprop="recipeIngredient">3 œufs</li>
                </ul>
                <ol itemprop="recipeInstructions">
                  <li itemprop="text">Mélanger la pâte.</li>
                  <li itemprop="text">Cuire à la poêle.</li>
                </ol>
              </div>
            </body>
            </html>
        """.trimIndent()

        val draft = extractor.extract(html, "https://example.com/crepes")
        assertNotNull(draft)
        draft ?: return
        assertEquals("Crêpes simples", draft.title)
        assertEquals(4, draft.baseServings)
        assertEquals(10, draft.prepTimeMinutes)
        assertEquals(20, draft.cookTimeMinutes)
        assertEquals("https://example.com/og.jpg", draft.imageUri)
        assertEquals(listOf("250 g de farine", "3 œufs"), draft.rawIngredientLines)
        assertEquals(listOf("Mélanger la pâte.", "Cuire à la poêle."), draft.steps)
    }

    @Test
    fun `extract strips html tags kept or encoded in JSON-LD strings`() {
        // Regression: <em>, <a>, <br>... from site markup ended up in titles, ingredients and steps.
        val html = requireNotNull(javaClass.getResource("/fixtures/recipe_with_markup.html")).readText()

        val draft = requireNotNull(extractor.extract(html, "https://example.com/crepes"))

        assertEquals("Crêpes faciles", draft.title)
        assertEquals("Une recette rapide et inratable.", draft.description)
        assertEquals(
            listOf(
                "250 g de farine",
                "50 cl de lait",
                "1 pincée de sel",
                "sucre (un peu moins de 50 g < 1 tasse)"
            ),
            draft.rawIngredientLines
        )
        assertEquals(
            listOf("Mélanger la farine.", "Ajouter le lait.", "Laisser reposer.", "Servir chaud."),
            draft.steps
        )
    }

    @Test
    fun `extract returns null when page contains no recipe`() {
        val html = "<html><body><h1>Article quelconque</h1><p>Bonjour.</p></body></html>"
        assertNull(extractor.extract(html, "https://example.com/article"))
    }
}
