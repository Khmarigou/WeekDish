package com.khmarigou.weekdish.core.recipetext

import com.khmarigou.weekdish.domain.model.ingredientMatchKey
import com.khmarigou.weekdish.domain.model.normalizeIngredientName

/**
 * French and English words that give away the role of a line in a recipe written as free text.
 * Every entry is compared once normalized (lowercase, no accents), so they are written naturally here.
 */
internal object RecipeTextLexicon {

    enum class Section {
        INGREDIENTS,
        STEPS,
        NOTES,

        /** "Recipe:" announces the steps after a list of ingredients, the whole recipe otherwise. */
        RECIPE
    }

    private val sectionHeaders: List<Pair<String, Section>> = listOf(
        "ingrédients" to Section.INGREDIENTS,
        "ingrédient" to Section.INGREDIENTS,
        "ingredients" to Section.INGREDIENTS,
        "ingredient" to Section.INGREDIENTS,
        "liste des ingrédients" to Section.INGREDIENTS,
        "liste de courses" to Section.INGREDIENTS,
        "liste des courses" to Section.INGREDIENTS,
        "il vous faut" to Section.INGREDIENTS,
        "il te faut" to Section.INGREDIENTS,
        "il faut" to Section.INGREDIENTS,
        "what you need" to Section.INGREDIENTS,
        "what you'll need" to Section.INGREDIENTS,
        "you will need" to Section.INGREDIENTS,
        "you'll need" to Section.INGREDIENTS,
        "you need" to Section.INGREDIENTS,
        "shopping list" to Section.INGREDIENTS,

        "préparation" to Section.STEPS,
        "preparation" to Section.STEPS,
        "étapes" to Section.STEPS,
        "étape" to Section.STEPS,
        "instructions" to Section.STEPS,
        "instruction" to Section.STEPS,
        "méthode" to Section.STEPS,
        "method" to Section.STEPS,
        "directions" to Section.STEPS,
        "steps" to Section.STEPS,
        "réalisation" to Section.STEPS,
        "déroulement" to Section.STEPS,
        "procédure" to Section.STEPS,
        "procedure" to Section.STEPS,
        "how to make" to Section.STEPS,
        "comment faire" to Section.STEPS,

        "astuces" to Section.NOTES,
        "astuce" to Section.NOTES,
        "conseils" to Section.NOTES,
        "conseil" to Section.NOTES,
        "notes" to Section.NOTES,
        "note" to Section.NOTES,
        "tips" to Section.NOTES,
        "tip" to Section.NOTES,
        "variantes" to Section.NOTES,
        "variante" to Section.NOTES,
        "le petit plus" to Section.NOTES,
        "bon à savoir" to Section.NOTES,
        "conservation" to Section.NOTES,
        "storage" to Section.NOTES
    ).map { (word, section) -> normalize(word) to section }
        .sortedByDescending { it.first.length }

    /** Only a whole line: "Recette de la tarte" is a title, but "La recette :" is a heading. */
    private val recipeHeaders = setOf("recette", "la recette", "recipe", "the recipe").map(::normalize).toSet()

    /** Regular French -er verbs: the infinitive, the "vous" and the "tu" imperatives are all recognised. */
    private val frenchErVerbs = listOf(
        "ajouter", "rajouter", "mélanger", "remuer", "tourner", "retourner", "verser", "reverser", "préchauffer",
        "chauffer", "réchauffer", "émincer", "hacher", "couper", "découper", "éplucher", "peler", "laver", "rincer",
        "égoutter", "essorer", "râper", "presser", "zester", "mixer", "fouetter", "monter", "tamiser", "étaler",
        "façonner", "former", "rouler", "enrouler", "plier", "napper", "arroser", "assaisonner", "saler",
        "poivrer", "saupoudrer", "parsemer", "décorer", "dresser", "déguster", "réserver", "enfourner", "griller",
        "poêler", "mijoter", "porter", "déglacer", "mouiller", "filtrer", "passer", "transférer", "placer",
        "déposer", "poser", "disposer", "laisser", "refroidir", "réfrigérer", "congeler", "démouler", "trancher",
        "rectifier", "goûter", "vérifier", "allumer", "préparer", "commencer", "continuer", "terminer",
        "utiliser", "badigeonner", "huiler", "beurrer", "fariner", "chemiser", "tapisser", "émulsionner", "lier",
        "délayer", "diluer", "infuser", "colorer", "caraméliser", "flamber", "paner", "enrober", "tremper",
        "mariner", "réhydrater", "cuisiner", "ciseler", "concasser", "écraser", "broyer", "piler", "tailler",
        "détailler", "évider", "dénoyauter", "équeuter", "effeuiller", "épépiner", "écaler", "écosser",
        "décortiquer", "désosser", "ficeler", "fourrer", "souder", "glacer", "lustrer", "laquer", "piquer",
        "inciser", "aplatir", "incorporer", "retirer", "rabattre", "travailler", "sucrer", "doser", "peser",
        "humidifier", "imbiber", "chauffer", "cuire", "plonger", "égrener", "fermer", "renverser", "garder",
        "stocker", "conserver", "tester", "décoller", "détacher", "séparer", "clarifier", "blanchir", "rissoler",
        "sauter", "braiser", "pocher", "griller", "toaster", "dorer", "gratiner", "masser", "malaxer", "pétrir",
        "abaisser", "foncer", "piquer", "lisser", "creuser", "remplir", "garnir", "farcir"
    ).filter { it.endsWith("er") }

    /** The "tu" imperative of these verbs is also an ingredient ("poivre", "farine"): left out. */
    private val ambiguousImperatives = setOf(
        "poivre", "farine", "beurre", "huile", "sucre", "zeste", "glace", "sale", "presse", "rape", "dore",
        "laque", "pane", "masse", "garde", "tourne", "porte", "passe", "monte", "forme", "pose", "place", "sauce"
    )

    private val frenchOtherVerbForms = listOf(
        "cuire", "cuisez", "cuis", "faire", "faites", "fais", "mettre", "mettez", "mets", "remettre", "remettez",
        "remets", "battre", "battez", "bats", "remplir", "remplissez", "remplis", "servir", "servez", "sers",
        "répartir", "répartissez", "répartis", "couvrir", "couvrez", "couvre", "recouvrir", "recouvrez",
        "recouvre", "réduire", "réduisez", "réduis", "prendre", "prenez", "prends", "saisir", "saisissez",
        "saisis", "rôtir", "rôtissez", "rôtis", "frire", "garnir", "garnissez", "garnis", "rafraîchir",
        "rafraîchissez", "rafraîchis", "refroidir", "refroidissez", "refroidis", "attendre", "attendez",
        "attends", "fondre", "dissoudre", "dissolvez", "poursuivre", "poursuivez", "poursuis", "sortir", "sortez",
        "sors", "blanchir", "blanchissez", "blanchis", "farcir", "farcissez", "farcis", "pétrir", "pétrissez",
        "pétris", "bouillir", "ouvrir", "ouvrez", "ouvre", "aplatir", "aplatissez", "aplatis", "épaissir",
        "épaississez", "épaissis", "dorer", "dorez", "durcir", "raidir", "lier", "liez", "rissolez", "allez",
        "revenir", "revenez", "reviens", "tenir", "tenez", "retirez", "retire", "étalez", "étale"
    )

    /** Words that open a step without being its verb: "Dans un saladier, …", "Meanwhile, …". */
    private val frenchStepOpeners = listOf(
        "dans", "pendant", "puis", "ensuite", "enfin", "après", "avant", "lorsque", "quand", "une fois", "sur",
        "au bout", "bien", "délicatement", "doucement", "progressivement", "à feu", "à l'aide", "hors du feu",
        "pendant ce temps", "en même temps", "en fin", "pour finir", "pour servir", "laissez", "laisse"
    )

    private val englishVerbs = listOf(
        "preheat", "heat", "add", "mix", "stir", "whisk", "beat", "combine", "pour", "bake", "cook", "boil",
        "simmer", "fry", "saute", "sauté", "roast", "grill", "place", "put", "set", "let", "leave", "remove", "take",
        "transfer", "serve", "garnish", "sprinkle", "season", "cut", "chop", "slice", "dice", "mince", "peel",
        "wash", "rinse", "drain", "melt", "fold", "knead", "roll", "spread", "cover", "cool", "chill",
        "refrigerate", "freeze", "bring", "reduce", "blend", "process", "puree", "purée", "grate", "squeeze",
        "toss", "coat", "dip", "marinate", "arrange", "layer", "fill", "top", "finish", "repeat", "divide",
        "shape", "form", "flip", "turn", "brush", "grease", "line", "sift", "whip", "strain", "return", "continue",
        "check", "taste", "adjust", "allow", "start", "make", "prepare", "use", "keep", "store", "enjoy",
        "discard", "scrape", "mash", "crush", "toast", "brown", "sear", "broil", "steam", "poach", "microwave",
        "warm", "reheat", "soak", "rest", "lower", "increase", "insert", "press", "stuff", "wrap", "unmold",
        "drizzle", "pat", "trim", "halve", "quarter", "scoop", "spoon", "ladle", "invert", "cream", "beat"
    )

    private val englishStepOpeners = listOf(
        "in", "on", "meanwhile", "once", "when", "then", "finally", "after", "before", "while", "using", "next",
        "first", "now", "if", "to serve", "gently", "carefully", "slowly", "over"
    )

    private val stepStarters: Set<String> = buildSet {
        frenchErVerbs.forEach { verb ->
            add(normalize(verb))
            add(normalize(verb.dropLast(2) + "ez"))
            val imperative = normalize(verb.dropLast(1))
            if (imperative !in ambiguousImperatives) add(imperative)
        }
        frenchOtherVerbForms.forEach { add(normalize(it)) }
        englishVerbs.forEach { add(normalize(it)) }
    }

    private val stepOpenerPhrases: List<String> =
        (frenchStepOpeners + englishStepOpeners).map(::normalize).sortedByDescending { it.length }

    /** Ingredients common enough to be recognised without a quantity ("Sel", "Persil frais"). */
    private val commonIngredients: Set<String> = listOf(
        "œuf", "oeuf", "jaune d'œuf", "jaune d'oeuf", "blanc d'œuf", "blanc d'oeuf", "egg", "egg yolk",
        "oignon", "oignon rouge", "onion", "ail", "garlic", "échalote", "shallot", "tomate", "tomato", "carotte",
        "carrot", "pomme de terre", "potato", "patate douce", "sweet potato", "citron", "lemon", "citron vert",
        "lime", "pomme", "apple", "banane", "banana", "poivron", "bell pepper", "courgette", "zucchini",
        "aubergine", "eggplant", "champignon", "mushroom", "poireau", "leek", "avocat", "avocado", "concombre",
        "cucumber", "orange", "poire", "pear", "fraise", "strawberry", "framboise", "raspberry", "salade",
        "lettuce", "épinard", "spinach", "brocoli", "broccoli", "chou", "cabbage", "chou-fleur", "cauliflower",
        "céleri", "celery", "haricot vert", "green bean", "petit pois", "pea", "maïs", "corn", "radis", "radish",
        "sel", "salt", "poivre", "pepper", "sel et poivre", "salt and pepper", "persil", "parsley", "basilic",
        "basil", "coriandre", "cilantro", "coriander", "menthe", "mint", "thym", "thyme", "laurier", "bay leaf",
        "ciboulette", "chive", "romarin", "rosemary", "aneth", "dill", "cumin", "paprika", "curry", "cannelle",
        "cinnamon", "muscade", "nutmeg", "gingembre", "ginger", "piment", "chili", "vanille", "vanilla",
        "beurre", "butter", "huile", "oil", "huile d'olive", "olive oil", "farine", "flour", "sucre", "sugar",
        "sucre roux", "brown sugar", "sucre glace", "icing sugar", "lait", "milk", "crème", "crème fraîche",
        "cream", "eau", "water", "levure", "yeast", "levure chimique", "baking powder", "bicarbonate",
        "baking soda", "chocolat", "chocolate", "chocolat noir", "dark chocolate", "cacao", "cocoa", "miel",
        "honey", "vinaigre", "vinegar", "moutarde", "mustard", "sauce soja", "soy sauce", "riz", "rice", "pâte",
        "pasta", "spaghetti", "nouille", "noodle", "semoule", "couscous", "quinoa", "lentille", "lentil",
        "pois chiche", "chickpea", "poulet", "chicken", "blanc de poulet", "chicken breast", "bœuf", "boeuf",
        "beef", "steak", "porc", "pork", "lardon", "bacon", "jambon", "ham", "saucisse", "sausage", "chorizo",
        "saumon", "salmon", "thon", "tuna", "crevette", "shrimp", "cabillaud", "cod", "fromage", "cheese",
        "parmesan", "mozzarella", "gruyère", "emmental", "comté", "feta", "chèvre", "ricotta", "mascarpone",
        "yaourt", "yogurt", "yoghurt", "pain", "bread", "tortilla", "pâte feuilletée", "puff pastry",
        "pâte brisée", "shortcrust pastry", "bouillon", "stock", "vin blanc", "white wine", "vin rouge",
        "red wine", "amande", "almond", "noisette", "hazelnut", "noix", "walnut", "raisin", "flocon d'avoine",
        "oat", "maïzena", "cornstarch", "gélatine", "gelatin", "tofu", "lait de coco", "coconut milk"
    ).map(::ingredientMatchKey).toSet()

    /** Lines that start like an ingredient without a number: "Quelques feuilles de menthe", "A pinch of salt". */
    private val quantityWordStarts = listOf(
        "quelques", "un peu de", "un peu d'", "un filet de", "un filet d'", "une poignée de", "une poignée d'",
        "un morceau de", "un bol de", "un verre de", "une noix de", "une noisette de", "une pointe de", "du ",
        "de la ", "des ", "a few", "a handful", "a pinch", "a dash", "a drizzle", "a splash", "a knob", "some "
    ).map(::normalize)

    private val closingPhrases = listOf(
        "bon appétit", "bonne dégustation", "régalez-vous", "regalez vous", "à vos fourneaux", "à vos tabliers",
        "bon app", "bon'ap", "enjoy", "bon appetit", "happy cooking", "voilà", "et voilà", "c'est prêt"
    ).map(::normalize)

    private val socialPhrases = listOf(
        "lien en bio", "link in bio", "abonne", "abonnez", "follow me", "follow us", "follow my", "follow for", "commentaire", "comment below", "en story",
        "in my story", "instagram", "tiktok", "youtube", "facebook", "identifie", "tag a friend", "tag someone",
        "enregistre", "save this", "save it", "partage cette", "partagez cette", "share this", "dm me",
        "en message privé", "likez", "like si", "double tap", "merci pour votre confiance", "merci d'avoir regardé",
        "thanks for watching", "thank you for watching"
    ).map(::normalize)

    private val headerDeterminers = setOf("les", "la", "le", "mes", "ma", "nos", "vos", "the", "my", "your")

    fun normalize(text: String): String = normalizeIngredientName(text.replace('’', '\''))

    /** The section a line announces, with what follows the colon on the same line, if any. */
    fun sectionHeader(line: String): Pair<Section, String>? {
        val colon = line.indexOf(':')
        val head = if (colon >= 0) line.substring(0, colon) else line
        val inline = if (colon >= 0) line.substring(colon + 1).trim() else ""
        val normalizedHead = lettersOnly(head)
        if (normalizedHead.isEmpty()) return null
        if (normalizedHead in recipeHeaders) return Section.RECIPE to inline
        val allWords = normalizedHead.split(' ')
        val introduced = allWords.size > 1 && allWords.first() in headerDeterminers
        val words = if (introduced) allWords.drop(1) else allWords
        for ((keyword, section) in sectionHeaders) {
            val keywordWords = keyword.split(' ')
            if (words.size < keywordWords.size || words.subList(0, keywordWords.size) != keywordWords) continue
            val extraWords = words.size - keywordWords.size
            // "Les ingrédients :" is a heading, "La préparation doit reposer" is a step.
            if (introduced && extraWords > 0 && colon < 0) return null
            // "Il faut 200 g de farine" is an ingredient, not a heading.
            if (extraWords > 0 && colon < 0 && head.any { it.isDigit() }) return null
            if (extraWords == 0 || (colon >= 0 && extraWords <= 6) || extraWords <= 3) return section to inline
        }
        return null
    }

    fun startsLikeStep(line: String): Boolean {
        val normalized = normalize(line).trimStart()
        val firstWord = normalized.takeWhile { it.isLetter() || it == '-' || it == '\'' }.trimEnd('\'')
        // The English "Pour the batter" is a step, the French "Pour 4 personnes" is not.
        val frenchPourForServings = firstWord == "pour" && normalized.drop(firstWord.length).trimStart().firstOrNull()?.isDigit() == true
        if (firstWord in stepStarters && !frenchPourForServings) return true
        return stepOpenerPhrases.any { phrase ->
            normalized.startsWith(phrase) && normalized.getOrNull(phrase.length)?.isLetter() != true
        }
    }

    fun startsWithQuantityWord(line: String): Boolean {
        val normalized = normalize(line)
        return quantityWordStarts.any { normalized.startsWith(it) }
    }

    /** True when the name, or its first words ("persil frais" → "persil"), is a known ingredient. */
    fun isKnownIngredient(name: String, extraKnown: Set<String>): Boolean {
        val words = ingredientWords(name)
        return (1..minOf(words.size, 3)).any { count ->
            val key = words.take(count).joinToString(" ")
            key in commonIngredients || key in extraKnown
        }
    }

    /** True when the whole name is a known ingredient: "Sel" is one, "Poulet au curry" is a dish. */
    fun isExactlyKnownIngredient(name: String, extraKnown: Set<String>): Boolean {
        val key = ingredientWords(name).joinToString(" ")
        return key in commonIngredients || key in extraKnown
    }

    private fun ingredientWords(name: String): List<String> =
        ingredientMatchKey(name).split(Regex("[^\\p{L}'-]+")).filter { it.isNotEmpty() }

    fun isClosing(line: String): Boolean {
        val normalized = lettersOnly(line)
        return closingPhrases.any { normalized == it || (normalized.startsWith(it) && normalized.length <= it.length + 15) }
    }

    fun isSocial(line: String): Boolean {
        val normalized = normalize(line)
        return socialPhrases.any { it in normalized }
    }

    private fun lettersOnly(text: String): String =
        normalize(text).replace(Regex("[^\\p{L}' -]"), " ").replace(Regex("\\s+"), " ").trim()
}
