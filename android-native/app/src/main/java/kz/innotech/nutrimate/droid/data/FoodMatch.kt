package kz.innotech.nutrimate.droid.data

/** Поиск продуктов в свободном тексте на EN / RU / KK (NutrikBrain.mentioned + NutrikActions.foods). */
object FoodMatch {
    private val notWord = Regex("[^\\p{L}\\p{N}]+")
    private val notLetter = Regex("[^\\p{L}]+")
    private val cyrillic = Regex("[а-яёәғқңөұүһі]")

    fun words(t: String): List<String> = t.split(notWord).filter { it.isNotEmpty() }

    private var sortedFor: FoodDB? = null
    private var sorted: List<Pair<Food, String>> = emptyList()

    @Synchronized
    private fun byLength(db: FoodDB): List<Pair<Food, String>> {
        if (sortedFor !== db) {
            sorted = db.foods.sortedByDescending { it.name.length }.map { it to it.name.lowercase() }
            sortedFor = db
        }
        return sorted
    }

    /** Продукты из базы, упомянутые в сообщении: сначала самые длинные совпадения названий. */
    fun mentioned(t: String, db: FoodDB): List<Food> {
        val exact = mutableListOf<Food>()
        for ((f, n) in byLength(db)) {
            if (t.contains(n) && exact.none { it.name.lowercase().contains(n) }) {
                exact.add(f)
                if (exact.size == 3) break
            }
        }
        if (exact.isNotEmpty()) return exact
        // мягкое совпадение: «tomatoes» → Tomato, «eggs» → Eggs
        val stems = t.split(notLetter).filter { it.length > 3 }.map { w ->
            when {
                w.endsWith("oes") -> w.dropLast(2)
                w.endsWith("ies") -> w.dropLast(3) + "y"
                w.endsWith("s") -> w.dropLast(1)
                else -> w
            }
        }
        val soft = mutableListOf<Food>()
        for (stem in stems) {
            val found = db.foods.firstOrNull { it.name.lowercase() == stem }
                ?: db.foods.filter { f -> f.name.lowercase().split(" ").any { it.startsWith(stem) } }.minByOrNull { it.name.length }
            if (found != null && found !in soft) soft.add(found)
            if (soft.size == 3) break
        }
        return soft
    }

    /** Основы слов на русском и казахском → продукт базы (совпадение по началу слова). */
    val aliases: List<Pair<String, String>> = listOf(
        "яйц" to "Eggs", "яичк" to "Eggs", "молок" to "Milk", "хлеб" to "White Bread", "батон" to "White Bread",
        "яблок" to "Apple", "картош" to "Potato", "картоф" to "Potato", "лук" to "Onion", "морков" to "Carrot",
        "помидор" to "Tomato", "томат" to "Tomato", "огур" to "Cucumber", "куриц" to "Chicken Breast", "курин" to "Chicken Breast",
        "рис" to "Rice", "сыр" to "Cheddar Cheese", "сливочн" to "Butter", "масл" to "Butter", "сахар" to "Sugar",
        "банан" to "Banana", "кефир" to "Kefir", "йогурт" to "Yogurt", "мук" to "Flour", "чай" to "Black Tea",
        "греч" to "Buckwheat", "макарон" to "Pasta", "творог" to "Cottage Cheese", "сметан" to "Sour Cream",
        "апельсин" to "Orange", "лимон" to "Lemon", "чеснок" to "Garlic", "капуст" to "Cabbage", "говядин" to "Beef",
        "свинин" to "Pork", "фарш" to "Ground Beef", "гриб" to "Mushrooms", "клубник" to "Strawberry", "авокадо" to "Avocado",
        "шпинат" to "Spinach", "перец" to "Bell Pepper", "перц" to "Bell Pepper", "пельмен" to "Pelmeni", "айран" to "Ayran",
        "лосос" to "Salmon", "семг" to "Salmon", "овсян" to "Oats", "мёд" to "Honey", "мед" to "Honey", "арбуз" to "Watermelon",
        "виноград" to "Grapes", "груш" to "Pear", "салат" to "Lettuce", "кукуруз" to "Corn", "свекл" to "Beetroot",
        "свёкл" to "Beetroot", "майонез" to "Mayonnaise", "соль" to "Salt", "курт" to "Kurt",
        // қазақша
        "жұмыртқа" to "Eggs", "сүт" to "Milk", "нан" to "White Bread", "алма" to "Apple", "картоп" to "Potato",
        "пияз" to "Onion", "сәбіз" to "Carrot", "қызанақ" to "Tomato", "қияр" to "Cucumber", "тауық" to "Chicken Breast",
        "күріш" to "Rice", "ірімшік" to "Cheddar Cheese", "қант" to "Sugar", "ұн" to "Flour", "шай" to "Black Tea",
        "қарақұмық" to "Buckwheat", "сүзбе" to "Cottage Cheese", "қаймақ" to "Sour Cream", "сарымсақ" to "Garlic",
        "қырыққабат" to "Cabbage", "сиыр" to "Beef", "саңырауқұлақ" to "Mushrooms", "құлпынай" to "Strawberry",
        "қарбыз" to "Watermelon", "жүзім" to "Grapes", "алмұрт" to "Pear", "жүгері" to "Corn", "қызылша" to "Beetroot",
        "тұз" to "Salt", "құрт" to "Kurt",
    )

    /** Продукты, названные по-русски или по-казахски («яйца» → Eggs). */
    fun aliasFoods(t: String, db: FoodDB): List<Food> {
        val out = mutableListOf<Food>()
        for (w in words(t)) {
            val hit = aliases.filter { w.startsWith(it.first) }.maxByOrNull { it.first.length } ?: continue
            val f = db.byName[hit.second] ?: continue
            if (f in out) continue
            // «лук» не должен ловить «лукошко»: короткие основы — только почти целое слово
            if (hit.first.length <= 3 && w.length > hit.first.length + 3) continue
            out.add(f)
        }
        return out
    }

    /** Продукты по переводам названий из базы (ru/kk): целиком или по основе слова. */
    fun translatedFoods(t: String, db: FoodDB): List<Food> {
        val ws = words(t)
        val hits = mutableListOf<Pair<Food, Int>>()
        for (f in db.foods) {
            for (raw in listOfNotNull(f.ru, f.kk)) {
                val tr = raw.lowercase()
                if (tr.length < 3) continue
                if (t.contains(tr)) { hits.add(f to tr.length + 10); break }
                // одно слово: «помидоры» ↔ «помидор» — общая основа (без 1–2 последних букв)
                if (tr.length >= 5 && words(tr).size == 1) {
                    val stem = tr.dropLast(2)
                    if (ws.any { it.startsWith(stem) && it.length <= tr.length + 3 }) { hits.add(f to stem.length); break }
                }
            }
        }
        return hits.sortedByDescending { it.second }.map { it.first }.distinct().take(3)
    }

    /** Все продукты в сообщении: английские названия базы + русские/казахские. `t` — в нижнем регистре. */
    fun foodsIn(t: String, db: FoodDB): List<Food> {
        val list = mentioned(t, db).toMutableList()
        for (f in aliasFoods(t, db)) if (f !in list) list.add(f)
        if (list.isEmpty() || cyrillic.containsMatchIn(t)) for (f in translatedFoods(t, db)) if (f !in list) list.add(f)
        return list.take(3)
    }
}
