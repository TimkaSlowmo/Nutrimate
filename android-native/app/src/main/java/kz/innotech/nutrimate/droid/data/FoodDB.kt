package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Продукт базы (ios/NutriMate/Resources/foods.json — генерирует другой агент). */
@Serializable
data class Food(
    val emoji: String = "🍽️",
    val name: String,
    val kcal: Int = 0,
    val category: String = "Pantry",
    val shelf: Int = 7,
    val ru: String? = null,
    val kk: String? = null,
    val icon: String? = null,
)

@Serializable
data class Ing(val name: String, val g: Int = 0) {
    /** Сколько штук нужно (null — продукт не считают штуками). 0 — берём только часть одной штуки. */
    val pieces: Int? get() = pieceGrams[name]?.let { (g / it).roundToInt() }

    companion object {
        /** Вес одной штуки (г) для продуктов, которые в холодильнике считают штуками. */
        val pieceGrams: Map<String, Double> = mapOf(
            "Eggs" to 60.0, "Quail Eggs" to 11.0, "Banana" to 120.0, "Apple" to 180.0, "Pear" to 180.0, "Peach" to 150.0, "Nectarine" to 140.0,
            "Plum" to 65.0, "Apricot" to 40.0, "Fig" to 50.0, "Kiwi" to 75.0, "Mango" to 300.0, "Avocado" to 170.0, "Orange" to 150.0,
            "Tangerine" to 80.0, "Clementine" to 75.0, "Grapefruit" to 300.0, "Lemon" to 100.0, "Lime" to 65.0, "Pomegranate" to 280.0,
            "Persimmon" to 200.0, "Quince" to 250.0, "Plantain" to 250.0, "Tomato" to 120.0, "Cucumber" to 200.0, "Bell Pepper" to 150.0,
            "Zucchini" to 250.0, "Eggplant" to 300.0, "Onion" to 110.0, "Red Onion" to 110.0, "Shallot" to 30.0, "Garlic" to 45.0,
            "Leek" to 200.0, "Potato" to 170.0, "Sweet Potato" to 200.0, "Carrot" to 70.0, "Beetroot" to 150.0, "Corn" to 250.0,
            "Radish" to 15.0, "Fennel" to 250.0, "Artichoke" to 300.0, "Chicken Breast" to 200.0, "Chicken Thighs" to 120.0,
            "Sausages" to 60.0, "Tortilla" to 45.0, "Bagel" to 100.0, "Croissant" to 60.0, "Burger Bun" to 60.0, "English Muffin" to 60.0,
            "Naan" to 90.0, "Lavash" to 80.0,
        )
    }
}

@Serializable
data class Recipe(
    val name: String,
    val emoji: String = "🍽️",
    val time: String = "",
    val servings: Int = 1,
    val ingredients: List<Ing> = emptyList(),
    val steps: List<String> = emptyList(),
    val staples: String = "",
    val zeroWaste: Boolean = false,
    val ru: String? = null,
    val kk: String? = null,
    val stepsRu: List<String>? = null,
    val stepsKk: List<String>? = null,
) {
    val localizedSteps: List<String>
        get() {
            val t = when (AppLang.current) { AppLang.RU -> stepsRu; AppLang.KK -> stepsKk; AppLang.EN -> null }
            return if (t != null && t.size == steps.size) t else steps
        }

    /** ккал на порцию */
    val kcal: Int
        get() {
            val total = ingredients.sumOf { it.g * (FoodDB.shared.byName[it.name]?.kcal ?: 0) / 100.0 }
            return (total / max(1, servings)).roundToInt()
        }

    /** Примерный вес одной порции (г, до 10). */
    val portionGrams: Int
        get() {
            val g = ingredients.sumOf { it.g }.toDouble() / max(1, servings)
            return max(50, (g / 10).roundToInt() * 10)
        }

    val kcalPer100: Int get() = (kcal * 100.0 / portionGrams).roundToInt()

    fun missing(have: Set<String>): List<String> = ingredients.map { it.name }.filter { it !in have }

    /** Тот же рецепт на `n` порций: граммы пропорционально (до 5 г). */
    fun scaled(to: Int): Recipe {
        val n = max(1, to)
        if (n == servings) return this
        val f = n.toDouble() / max(1, servings)
        val ings = ingredients.map { i ->
            val g = i.g * f
            Ing(i.name, if (g < 20) max(1, g.roundToInt()) else (g / 5).roundToInt() * 5)
        }
        return copy(servings = n, ingredients = ings)
    }
}

@Serializable
private data class DBFile(
    val foods: List<Food> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val tips: Map<String, String> = emptyMap(),
)

class FoodDB(val foods: List<Food>, val recipes: List<Recipe>, val tips: Map<String, String>) {
    val byName: Map<String, Food> = HashMap<String, Food>().apply { foods.forEach { putIfAbsent(it.name, it) } }
    val recipeByName: Map<String, Recipe> = HashMap<String, Recipe>().apply { recipes.forEach { putIfAbsent(it.name, it) } }
    val categories: List<String> = foods.map { it.category }.distinct()
    val countByCategory: Map<String, Int> = foods.groupingBy { it.category }.eachCount()

    /** Поиск: сначала с начала названия, потом с начала слова, потом где угодно; мало совпадений → нечёткий. */
    fun search(query: String, category: String?): List<Food> {
        val q = query.trim().lowercase()
        val pool = if (category == null) foods else foods.filter { it.category == category }
        if (q.isEmpty()) return pool
        val a = mutableListOf<Food>()
        val b = mutableListOf<Food>()
        val c = mutableListOf<Food>()
        for (f in pool) {
            val names = listOfNotNull(f.name, f.ru, f.kk).filter { it.isNotEmpty() }.map { it.lowercase() }
            when {
                names.any { it.startsWith(q) } -> a.add(f)
                names.any { it.contains(" $q") } -> b.add(f)
                names.any { it.contains(q) } || f.category.lowercase().startsWith(q) -> c.add(f)
            }
        }
        val exact = a.sortedBy { it.name.length } + b + c
        if (exact.size >= 6 || q.length < 2) return exact
        val have = exact.map { it.name }.toSet()
        return exact + fuzzySearch(q, pool).filter { it.name !in have }
    }

    private val normCache = HashMap<String, List<CharArray>>()

    @Synchronized
    private fun normWords(n: String): List<CharArray> =
        normCache.getOrPut(n) { fuzzyNorm(n).split(" ").filter { it.isNotEmpty() }.map { it.toCharArray() } }

    private fun fuzzySearch(q: String, pool: List<Food>): List<Food> {
        val variants = mutableListOf(fuzzyNorm(q))
        swapLayout(q)?.let { variants.add(fuzzyNorm(it)) }
        val qWords = variants.map { v -> v.split(" ").filter { it.isNotEmpty() }.map { it.toCharArray() } }
        val scored = mutableListOf<Pair<Food, Int>>()
        for (f in pool) {
            var best = Int.MAX_VALUE
            for (n in listOfNotNull(f.name, f.ru, f.kk)) {
                if (n.isEmpty()) continue
                val words = normWords(n)
                for (qw in qWords) {
                    var total = 0
                    var ok = qw.isNotEmpty()
                    for (w in qw) {
                        val allow = if (w.size <= 3) 0 else if (w.size <= 5) 1 else 2
                        var wBest = Int.MAX_VALUE
                        for (nw in words) {
                            val d1 = editDistance(w, nw, allow)
                            val d2 = if (nw.size > w.size) editDistance(w, nw.copyOf(w.size), allow) else d1
                            wBest = min(wBest, min(d1, d2 + 1))
                            if (wBest == 0) break
                        }
                        if (wBest > allow) { ok = false; break }
                        total += wBest
                    }
                    if (ok) best = min(best, total * 10 + n.length / 4)
                }
            }
            if (best != Int.MAX_VALUE) scored.add(f to best)
        }
        return scored.sortedWith(compareBy<Pair<Food, Int>> { it.second }.thenBy { it.first.name.length })
            .take(40).map { it.first }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true; isLenient = true }

        @Volatile var shared: FoodDB = FoodDB(emptyList(), emptyList(), emptyMap())
            private set

        fun parse(text: String): FoodDB {
            val file = json.decodeFromString<DBFile>(text)
            return FoodDB(file.foods, file.recipes, file.tips)
        }

        fun load(text: String) { shared = parse(text) }

        val catEmoji: Map<String, String> = mapOf(
            LK("Vegetables") to "🥕", LK("Fruits") to "🍎", LK("Berries") to "🍓", LK("Dairy") to "🧀", LK("Meat") to "🥩", LK("Seafood") to "🐟",
            LK("Grains") to "🌾", LK("Bakery") to "🍞", LK("Nuts & Legumes") to "🥜", LK("Pantry") to "🫙", LK("Sweets") to "🍫", LK("Drinks") to "🥤",
            LK("Frozen") to "🧊", LK("Spices") to "🧂", LK("Canned") to "🥫", LK("Ready Meals") to "🍱", LK("Snacks") to "🍿", LK("Plant-Based") to "🌱",
            LK("World Foods") to "🌏", LK("Baby Food") to "🍼",
        )

        val price: Map<String, Double> = mapOf(
            "Meat" to 4.5, "Seafood" to 5.0, "Dairy" to 2.0, "Vegetables" to 1.2, "Fruits" to 1.5, "Berries" to 3.0, "Bakery" to 1.5,
            "Grains" to 1.2, "Nuts & Legumes" to 3.0, "Pantry" to 2.5, "Sweets" to 2.5, "Drinks" to 1.8, "Frozen" to 3.5, "Spices" to 2.0,
            "Canned" to 1.8, "Ready Meals" to 4.0, "Snacks" to 2.5, "Plant-Based" to 3.0, "World Foods" to 3.0, "Baby Food" to 2.5,
        )

        private val shelfStable = setOf("Grains", "Pantry", "Spices", "Canned", "Nuts & Legumes", "Snacks", "Sweets", "Drinks", "World Foods", "Plant-Based", "Baby Food")
        private val freezable = setOf("Meat", "Seafood", "Bakery", "Fruits", "Berries", "Vegetables", "Ready Meals", "Dairy", "Plant-Based")
        private val noFreeze = setOf("Eggs", "Lettuce", "Cucumber", "Salad Mix", "Yogurt", "Sour Cream", "Mayonnaise")

        fun defaultStorage(f: Food): StorageKind = when {
            f.category == "Frozen" -> StorageKind.FREEZER
            f.category in shelfStable && f.shelf > 14 -> StorageKind.PANTRY
            else -> StorageKind.FRIDGE
        }

        fun canFreeze(f: Food): Boolean = f.category in freezable && f.name !in noFreeze

        /** Срок после вскрытия, если он короче обычного срока продукта или даты на упаковке. */
        fun openedDays(f: Food, daysLeft: Int): Int? {
            val d = openedRule(f) ?: return null
            return if (d < max(f.shelf, daysLeft + 1)) d else null
        }

        fun openedRule(f: Food): Int? {
            val n = f.name.lowercased()
            val c = f.category
            fun has(vararg k: String) = k.any { n.contains(it) }
            val words = n.split(" ").toSet()
            val drink = c == "Drinks"
            var d: Int? = null
            if (c == "Baby Food") d = if (has("formula", "cereal", "biscuit")) 30 else 2
            else if (c == "Canned") d = if (has("olive", "pickled", "caperberr", "giardiniera", "jalape")) 30 else 3
            else if (has("ice cream", "gelato", "sorbet", "popsicle", "egg white")) d = if (has("egg white")) 3 else null
            else if (has("egg", "ghee", "margarine", "lard", "kurt", "irimshik", "sary mai") || (has("butter") && !has("buttermilk"))) d = null
            else if (has("cream cheese", "mascarpone", "sour cream", "creme fraiche", "crème")) d = 7
            else if (has("condensed milk")) d = 10
            else if (has("coconut milk", "coconut cream", "evaporated milk")) d = 4
            else if (has("cream") && (c == "Dairy" || c == "Plant-Based")) d = 4
            else if (has("burrata", "stracciatella", "mozzarella", "ricotta", "cottage", "quark", "paneer", "tvorog",
                    "queso fresco", "labneh", "cheese curds", "adyghe")) d = 4
            else if (has("parmesan", "pecorino", "manchego", "comt", "gruyere", "asiago", "mimolette")) d = 30
            else if (has("cheese", "cheddar", "gouda", "edam", "emmental", "provolone", "havarti", "jarlsberg", "halloumi",
                    "fontina", "feta", "brie", "camembert", "gorgonzola", "roquefort", "stilton", "taleggio", "raclette",
                    "scamorza", "suluguni", "sulguni", "brynza", "bryndza", "cotija")) d = 14
            else if (c != "Sweets" && c != "Frozen" && has("milk", "kefir", "yogurt", "ayran", "skyr", "buttermilk", "ryazhenka", "matsoni", "katyk",
                    "prostokvasha", "varenets", "lassi", "kumys", "shubat", "yakult", "snezhok")) {
                d = if (has("oat", "soy", "almond", "rice", "pea ", "cashew", "hemp", "hazelnut", "lactose")) 7 else 5
            }
            else if (has("juice", "nectar")) d = 7
            else if (drink && has("champagne", "sparkling", "cola", "soda", "lemonade", "tonic", "ginger ale", "root beer",
                    "flavored water", "energy drink", "sports drink", "iced tea")) d = 3
            else if (drink && has("beer")) d = 1
            else if (drink && has("wine", "sangria", "cider", "sake")) d = 4
            else if (has("kombucha", "cold brew", "chai concentrate", "water kefir", "coconut water")) d = 5
            else if (c == "Meat" && has("salami", "chorizo", "pepperoni", "prosciutto", "soppressata", "bresaola", "basturma", "iberico",
                    "cervelat", "lap cheong", "pancetta", "guanciale", "lardo", "nduja", "kazy", "shuzhuk", "sur et",
                    "chuchuk", "smoked sausage")) d = 14
            else if ((c == "Meat" || c == "Plant-Based") && ("ham" in words || "bacon" in words || has("sausage", "frankfurter", "hot dog", "bratwurst", "kielbasa", "mortadella",
                    "pastrami", "roast beef", "corned beef", "smoked chicken", "pate", "doktorskaya"))) d = 4
            else if (has("smoked salmon", "salted salmon", "kippers", "smoked mackerel", "caviar", "roe", "tobiko",
                    "mentaiko", "crab sticks", "salted herring", "pickled herring")) d = 3
            else if (has("anchov")) d = 14
            else if (has("tofu", "tempeh", "seitan", "yuba")) d = 4
            else if (has("hummus", "guacamole", "tzatziki", "pesto", "apple sauce", "broth", "red bean paste", "queso dip",
                    "fresh tortellini", "pasta sauce", "tomato sauce", "enchilada sauce", "sea moss")) d = 4
            else if (has("tomato paste", "tomato puree", "tahini sauce")) d = 7
            else if (has("mayo", "dressing", "tartar", "garlic sauce", "salsa", "horseradish", "ketchup", "bbq sauce",
                    "sweet chili", "adjika", "tkemali", "cranberry sauce", "chipotle")) d = 30
            else if (c == "Pantry" && has("jam", "marmalade", "jelly", "curd", "dulce de leche", "spread", "pistachio cream")) d = 30
            else if (has("jerky", "biltong")) d = 7
            else if (c == "Snacks" && f.shelf > 30 && !has("bar", "pastr", "microwave", "fruit snacks", "fruit leather", "cookies")) d = 14
            else if (has("tortilla", "wrappers", "bao bun", "puff pastry", "phyllo", "pizza dough", "kataifi", "tteok")) d = 4
            else if (c == "Plant-Based" && f.shelf <= 60) d = 5
            else if (c == "Dairy" && f.shelf <= 30) d = 5
            return d
        }

        /** Открытое из шкафа переезжает в холодильник; чипсы и хлеб остаются на месте. */
        fun fridgeWhenOpened(f: Food): Boolean = f.category !in listOf("Snacks", "Bakery", "Sweets")

        // ── Нечёткий поиск ──
        private const val EN_KEYS = "qwertyuiop[]asdfghjkl;'zxcvbnm,."
        private const val RU_KEYS = "йцукенгшщзхъфывапролджэячсмитьбю"
        private val normMap = mapOf('ё' to 'е', 'ә' to 'а', 'ғ' to 'г', 'қ' to 'к', 'ң' to 'н', 'ө' to 'о', 'ұ' to 'у', 'ү' to 'у', 'һ' to 'х', 'і' to 'и', 'ъ' to 'ь')
        private val marks = Regex("\\p{Mn}+")

        /** Нижний регистр, без диакритики, ё=е, казахские буквы ≈ русские. */
        fun fuzzyNorm(s: String): String {
            // й и ё раскладываются при NFD — сохраняем й, остальную диакритику убираем
            val lower = s.lowercase().replace('й', '\u0001').replace('ё', 'е')
            val t = Normalizer.normalize(lower, Normalizer.Form.NFD).replace(marks, "").replace('\u0001', 'й')
            return t.map { normMap[it] ?: it }.joinToString("").replace('-', ' ')
        }

        /** Набрали «vjkjrj» вместо «молоко» (или наоборот) — переводим раскладку. */
        fun swapLayout(s: String): String? {
            val chars = s.lowercase()
            val latin = chars.any { it.code < 128 && it.isLetter() }
            val cyr = chars.any { it.code >= 128 && it.isLetter() }
            if (latin == cyr) return null
            return chars.map { ch ->
                if (latin) EN_KEYS.indexOf(ch).let { if (it >= 0) RU_KEYS[it] else ch }
                else RU_KEYS.indexOf(ch).let { if (it >= 0) EN_KEYS[it] else ch }
            }.joinToString("")
        }

        /** Расстояние Дамерау — Левенштейна с ранним выходом. */
        fun editDistance(a: CharArray, b: CharArray, limit: Int): Int {
            if (abs(a.size - b.size) > limit) return limit + 1
            if (a.isEmpty()) return b.size
            if (b.isEmpty()) return a.size
            var prev2 = IntArray(b.size + 1)
            var prev = IntArray(b.size + 1) { it }
            var cur = IntArray(b.size + 1)
            for (i in 1..a.size) {
                cur[0] = i
                var rowMin = cur[0]
                for (j in 1..b.size) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = min(v, prev2[j - 2] + 1)
                    cur[j] = v
                    rowMin = min(rowMin, v)
                }
                if (rowMin > limit) return limit + 1
                val t = prev2
                prev2 = prev
                prev = cur
                cur = t
            }
            return prev[b.size]
        }

        fun shelfText(d: Int): String = when {
            d >= 365 -> L("{0} yr", d / 365)
            d >= 60 -> L("{0} mo", d / 30)
            d >= 14 -> L("{0} wk", d / 7)
            else -> L("{0} d", d)
        }
    }
}
