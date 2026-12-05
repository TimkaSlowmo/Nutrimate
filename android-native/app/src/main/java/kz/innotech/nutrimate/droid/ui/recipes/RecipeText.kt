package kz.innotech.nutrimate.droid.ui.recipes

import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L

/** Время приготовления из данных («15 min») с переведённой единицей. */
val Recipe.localTime: String
    get() {
        if (AppLang.current == AppLang.EN) return time
        return time.split(" ").filter { it.isNotEmpty() }.joinToString(" ") { w ->
            when (w) {
                "min" -> L("min")
                "h" -> L("h")
                "night" -> L("night")
                "chill" -> L("chill")
                else -> w
            }
        }
    }

/** «salt, pepper, oil» → «соль, перец, масло» (незнакомые слова остаются как есть). */
val Recipe.localStaples: String
    get() {
        if (AppLang.current == AppLang.EN) return staples
        val i = if (AppLang.current == AppLang.RU) 0 else 1
        return staples.split(",").filter { it.isNotEmpty() }.joinToString(", ") { part ->
            var core = part.trim()
            var prefix = ""
            if (core.lowercase().startsWith("optional: ")) {
                core = core.drop(10)
                prefix = if (i == 0) "по желанию: " else "қаласаңыз: "
            }
            prefix + (stapleNames[core.lowercase()]?.get(i) ?: core)
        }
    }

private val stapleNames: Map<String, List<String>> = mapOf(
    "salt" to listOf("соль", "тұз"), "pepper" to listOf("перец", "бұрыш"), "black pepper" to listOf("чёрный перец", "қара бұрыш"),
    "oil" to listOf("масло", "май"), "bay leaf" to listOf("лавровый лист", "лавр жапырағы"), "cumin" to listOf("зира", "зире"),
    "paprika" to listOf("паприка", "паприка"), "cinnamon" to listOf("корица", "даршын"), "water" to listOf("вода", "су"),
    "oregano" to listOf("орегано", "орегано"), "lemon" to listOf("лимон", "лимон"), "chili" to listOf("чили", "чили"),
    "chili flakes" to listOf("хлопья чили", "чили үгіндісі"), "vanilla" to listOf("ваниль", "ваниль"), "baking soda" to listOf("сода", "сода"),
    "sesame seeds" to listOf("кунжут", "күнжіт"), "dill" to listOf("укроп", "аскөк"), "thyme" to listOf("тимьян", "тимьян"),
    "nutmeg" to listOf("мускатный орех", "мускат жаңғағы"), "vinegar" to listOf("уксус", "сірке суы"),
    "pinch of salt" to listOf("щепотка соли", "бір шымшым тұз"), "herbs" to listOf("зелень", "көк шөп"),
    "dried herbs" to listOf("сушёные травы", "кептірілген шөптер"), "mustard" to listOf("горчица", "қыша"), "stock" to listOf("бульон", "сорпа"),
    "baking powder" to listOf("разрыхлитель", "қопсытқыш"), "garlic" to listOf("чеснок", "сарымсақ"), "sugar" to listOf("сахар", "қант"),
    "soy sauce" to listOf("соевый соус", "соя соусы"), "oil for frying" to listOf("масло для жарки", "қуыруға май"),
    "ice" to listOf("лёд", "мұз"), "nothing else" to listOf("больше ничего", "басқа ештеңе"),
)
