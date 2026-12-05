package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppLang
import kotlin.math.min

/**
 * Быстрое добавление (QuickAdd.swift): список покупок текстом («2 яйца, молоко, 3 banana») или текст чека.
 * Каждая строка → продукт базы (EN / RU / KK) + количество; ничего не добавляется, пока пользователь не нажмёт кнопку.
 */
object QuickAdd {
    data class Line(val id: Int, val source: String, val food: Food?, val qty: Int, val suggestions: List<Food>)

    /** Служебные строки чека: начало слова (длинные, однозначные основы). */
    private val junkPrefix = listOf(
        "итог", "сумм", "subtotal", "налич", "ндс", "сдач", "барлығы", "жиыны", "спасибо", "кассир",
        "скидк", "discount", "жеңілдік", "оплат", "payment", "төлем", "бонус", "bonus", "www", "http",
        "кассалық", "чек", "фискал", "дүкен",
    )
    /** Целое слово (короткие, чтобы «карта» не ловила «картошку», а «cash» — «cashews»). */
    private val junkWord = setOf(
        "total", "card", "карта", "картой", "cash", "vat", "ққс", "change", "касса", "tax",
        "thank", "thanks", "рахмет", "бин", "иин", "инн", "cashier", "тел", "tel", "адрес",
        "address", "смена", "фн", "фп", "рнм", "зно", "qr", "receipt", "store", "shop", "магазин",
        "тоо", "ип", "ооо", "llp", "ltd", "inc", "visa", "mastercard", "kaspi", "pos",
    )

    private val lineBreaks = Regex("[\n;•·]")
    private val listComma = Regex("(?<!\\d),|,(?!\\d)")

    /** Разбить текст на строки-позиции: переносы строк, запятые, «;», «•». Запятая в цене «520,00» не делит. */
    fun split(text: String): List<String> =
        text.split(lineBreaks).flatMap { it.split(listComma) }.map { it.trim() }.filter { it.isNotEmpty() }

    private const val UNIT = "(?!\\s*(kg|кг|g\\b|г\\b|гр|l\\b|л\\b|ml|мл|%|[.,]\\d))"
    private val quantityPatterns = listOf(
        Regex("\\d{1,2}(?=\\s*(шт|pcs|pc\\b|pieces|дана|штук))"), // 10 шт
        Regex("\\b\\d{1,2}(?=\\s*[x×х*]\\s*\\d+[.,]\\d{2})"),    // 2 x 520,00
        Regex("(?<=[x×х*])\\s*\\d{1,2}\\b(?![.,]\\d)"),            // ×3
        Regex("^\\d{1,2}\\b$UNIT"),                                // 2 eggs
    )

    /** Количество в строке; «1 кг», «200 г», «2,5%» — не штуки. */
    fun quantity(raw: String): Int {
        val t = raw.lowercase()
        val n = quantityPatterns.firstNotNullOfOrNull { re -> re.find(t)?.value?.filter { it.isDigit() }?.toIntOrNull() } ?: 1
        return n.coerceIn(1, 99)
    }

    private val wordPatterns = listOf(
        Regex("\\d+[.,]\\d+"), Regex("\\d+\\s*(%|kg|кг|гр|g\\b|г\\b|ml|мл|l\\b|л\\b|шт|pcs|дана)"), Regex("[x×*]\\s*\\d+"), Regex("\\d+"),
        Regex("[^\\p{L}\\s]"),
    )
    private val spaces = Regex("\\s+")

    /** Строка без цен, процентов, единиц и количеств — только слова для поиска продукта. */
    fun words(raw: String): String {
        var t = raw.lowercase().replace('ё', 'е')
        for (p in wordPatterns) t = p.replace(t, " ")
        return t.split(spaces).filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun isJunk(raw: String): Boolean {
        val t = raw.lowercase()
        if (t.count { it.isLetter() } < 3) return true // одни цены / номера
        return FoodMatch.words(t).any { w ->
            w in junkWord || w.contains("market") || w.contains("маркет") || junkPrefix.any { w.startsWith(it) }
        }
    }

    private val generic = listOf(
        "bread" to "White Bread", "cheese" to "Cheddar Cheese", "chicken" to "Chicken Breast", "juice" to "Orange Juice",
        "oil" to "Vegetable Oil", "pepper" to "Bell Pepper", "peppers" to "Bell Pepper", "sausage" to "Sausages",
        "mince" to "Ground Beef", "coffee" to "Ground Coffee", "tea" to "Black Tea", "nuts" to "Mixed Nuts", "mushroom" to "Mushrooms",
    )

    private var namesFor: FoodDB? = null
    private var names: List<List<String>> = emptyList()

    /** Лучший продукт для строки: самое длинное целое название (с начала слова), иначе — разбор как в чате. */
    @Synchronized
    fun match(t: String, db: FoodDB): List<Food> {
        if (t.isEmpty()) return emptyList()
        val padded = " $t"
        if (namesFor !== db) {
            names = db.foods.map { f -> listOfNotNull(f.name, f.ru, f.kk).map { it.lowercase().replace('ё', 'е') } }
            namesFor = db
        }
        val best = mutableListOf<Pair<Food, Int>>()
        db.foods.forEachIndexed { i, f ->
            var hit = 0
            for (n in names[i]) if (n.length >= 3 && n.length > hit && padded.contains(" $n")) hit = n.length
            if (hit > 0) best.add(f to hit)
        }
        val out = best.sortedByDescending { it.second }.map { it.first }.toMutableList()
        // общее слово из списка покупок («bread», «cheese») — самый обычный продукт, а не первый похожий
        if (out.isEmpty()) {
            val ws = FoodMatch.words(t)
            for ((w, name) in generic) if (w in ws) db.byName[name]?.let { if (it !in out) out.add(it) }
        }
        for (f in FoodMatch.foodsIn(t, db)) if (f !in out) out.add(f)
        return out.take(4)
    }

    private val countOnly = Regex("^\\s*\\d{1,2}\\s*[x×х*]\\s*\\d+([.,]\\d{2})?\\s*$")

    /** Разобрать весь текст. Один и тот же продукт в нескольких строках складывается (как в холодильнике). */
    fun parse(text: String, db: FoodDB): List<Line> {
        val out = mutableListOf<Line>()
        split(text).take(80).forEachIndexed { i, raw ->
            // «2 x 520,00» отдельной строкой под названием — это количество для предыдущей позиции
            if (countOnly.containsMatchIn(raw) && out.isNotEmpty()) {
                out[out.lastIndex] = out.last().copy(qty = quantity(raw))
                return@forEachIndexed
            }
            if (isJunk(raw)) return@forEachIndexed
            val t = words(raw)
            if (t.count { it.isLetter() } < 2) return@forEachIndexed
            val found = match(t, db)
            val qty = quantity(raw)
            val f = found.firstOrNull()
            if (f != null) {
                val j = out.indexOfFirst { it.food == f }
                if (j >= 0) out[j] = out[j].copy(qty = min(99, out[j].qty + qty))
                else out.add(Line(i, raw, f, qty, found.drop(1).take(3)))
            } else {
                val longest = t.split(" ").filter { it.length >= 3 }.maxByOrNull { it.length } ?: t
                var sugg = db.search(longest, null).take(3)
                if (sugg.isEmpty() && longest.length > 4) sugg = db.search(longest.take(4), null).take(3)
                out.add(Line(i, raw, null, qty, sugg))
            }
        }
        return out
    }

    /** Демо-список для снимков экрана (QuickAddDemo.list). */
    fun demoList(lang: AppLang = AppLang.current): String = when (lang) {
        AppLang.RU -> "яйца 10 шт\nмолоко ×2\nбананы, хлеб\nкуриная грудка 500 г\nпомидоры\nчипсы со вкусом краба"
        AppLang.KK -> "жұмыртқа 10 дана\nсүт ×2\nбанан, нан\nтауық төсі 500 г\nқызанақ\nбір нәрсе"
        AppLang.EN -> "2 eggs\nmilk x2\n3 bananas, bread\nchicken breast 500 g\ntomatoes\nyogurt\nmystery snack"
    }
}
