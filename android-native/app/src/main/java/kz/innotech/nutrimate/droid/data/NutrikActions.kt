package kz.innotech.nutrimate.droid.data

import kotlinx.serialization.Serializable
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kotlin.math.max
import kotlin.math.min

/** Ответ Нутрика в чате. `recipe` — рецепт, который можно открыть кнопкой под ответом. */
data class NutrikReply(val text: String, val mood: NutrikMood = NutrikMood.TALK, val recipe: String? = null)

/**
 * Честные команды-действия в чате (NutrikActions.swift, EN / RU / KK): «add 2 eggs to fridge», «добавь 2 яйца в
 * холодильник», «тоңазытқышқа 2 жұмыртқа қос», «съел банан», «выбросил кефир», «заморозь курицу».
 * Действие реально выполняется в AppStore, а подтверждение пишется по факту (с количеством).
 * Если продукт не найден — честно говорим и предлагаем похожие. ИИ-сервер такие сообщения не получает.
 * Поиск продуктов в тексте — FoodMatch.
 */
object NutrikActions {
    enum class Kind { ADD_FRIDGE, EAT, DISCARD, FREEZE }

    data class Parsed(val kind: Kind, val place: StorageKind?, val qty: Int, val foods: List<Food>, val lang: AppLang, val unknownWord: String?)

    private val numberWords: Map<String, Int> = linkedMapOf(
        "one" to 1, "two" to 2, "three" to 3, "four" to 4, "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10, "a dozen" to 12, "dozen" to 12,
        "один" to 1, "одну" to 1, "одна" to 1, "два" to 2, "две" to 2, "три" to 3, "четыре" to 4, "пять" to 5, "шесть" to 6, "десяток" to 10, "десять" to 10,
        "бір" to 1, "екі" to 2, "үш" to 3, "төрт" to 4, "бес" to 5, "алты" to 6,
    )

    private val kazakhLetters = Regex("[әғқңөұүһі]")
    private val russianLetters = Regex("[а-яё]")
    private val shortHello = Regex("""^\W*(hi|hello|hey|yo|ok|okay|thanks|thank you|thx|lol|yes|no)\W*$""")

    /**
     * Язык ответа: казахские буквы → kk; кириллица → ru (или kk, если приложение на казахском);
     * латиница → en, но короткое «hi / ok / thanks» или одни эмодзи → язык приложения.
     */
    fun replyLang(message: String): AppLang {
        val t = message.lowercase()
        if (kazakhLetters.containsMatchIn(t)) return AppLang.KK
        if (russianLetters.containsMatchIn(t)) return if (AppLang.current == AppLang.KK) AppLang.KK else AppLang.RU
        val letters = t.filter { it.isLetter() }
        if (letters.isEmpty()) return AppLang.current
        if (letters.length <= 12 && shortHello.containsMatchIn(t)) return AppLang.current
        return AppLang.EN
    }

    /** Название продукта на языке ответа (перевод из базы; нет — английское). */
    fun display(f: Food, lang: AppLang): String = when (lang) {
        AppLang.RU -> f.ru?.takeIf { it.isNotEmpty() } ?: f.name
        AppLang.KK -> f.kk?.takeIf { it.isNotEmpty() } ?: f.name
        AppLang.EN -> f.name
    }

    private fun pick(lang: AppLang, en: String, ru: String, kk: String): String = when (lang) {
        AppLang.RU -> ru
        AppLang.KK -> kk
        AppLang.EN -> en
    }

    // ── Разбор ──

    private val stop = setOf(
        "add", "put", "to", "my", "the", "in", "into", "fridge", "freezer", "pantry", "please", "i", "ate", "threw", "away",
        "freeze", "bought", "добавь", "в", "мой", "холодильник", "морозилку", "положи", "пожалуйста", "съел", "выбросил",
        "заморозь", "купил", "қос", "тоңазытқышқа", "мұздатқышқа", "жедім", "тастадым",
    )

    fun parse(message: String, db: FoodDB): Parsed? {
        val t = message.lowercase()
        val ws = FoodMatch.words(t)
        // "=слово" — только целое слово, "a b" — подстрока, иначе — начало любого слова
        fun has(vararg keys: String) = keys.any { k ->
            when {
                k.startsWith("=") -> k.drop(1) in ws
                k.contains(" ") -> t.contains(k)
                else -> ws.any { it.startsWith(k) }
            }
        }
        val question = t.contains("?") || has("=can", "=how", "=should", "=what", "=why", "можно", "=как", "=что", "=почему", "стоит", "=бола", "қалай", "=не", "неге")

        val place: StorageKind? = when {
            has("freezer", "морозилк", "морозильник", "мұздатқыш") -> StorageKind.FREEZER
            has("fridge", "холодильник", "тоңазытқыш") -> StorageKind.FRIDGE
            has("pantry", "cupboard", "шкаф", "кладов") -> StorageKind.PANTRY
            else -> null
        }

        val shopping = has("shopping", "=list", "список", "покуп", "тізім")
        val kind: Kind = when {
            question -> null
            has("=threw", "throw away", "thrown", "=binned", "=trashed", "выбросил", "выкинул", "выброси", "тастадым", "тастап") -> Kind.DISCARD
            has("i ate", "=ate", "=eaten", "i had", "съел", "скушал", "=поел", "=поела", "жедім", "жеп қойдым") -> Kind.EAT
            has("=freeze", "=froze", "заморозь", "заморозил", "заморозить", "мұздат") && place != StorageKind.FRIDGE -> Kind.FREEZE
            !shopping && has("=add", "=put", "=bought", "добавь", "добавить", "добавил", "положи", "положил", "=купил", "=купила", "=қос", "=қосу", "=сал", "=салдым", "=салып", "сатып алдым") -> Kind.ADD_FRIDGE
            else -> null
        } ?: return null

        // количество: первое число 1…99 или слово-число
        val number = ws.mapNotNull { it.toIntOrNull() }.firstOrNull { it in 1..99 }
        val qty = number ?: numberWords.entries.firstOrNull { (k, _) -> if (k.contains(" ")) t.contains(k) else k in ws }?.value ?: 1

        val found = FoodMatch.foodsIn(t, db)
        // без продукта: только явное «добавь …» отвечаем честно «не нашёл»; «съел что-то» отдаём обычному чату
        if (found.isEmpty() && kind != Kind.ADD_FRIDGE) return null

        val unknown = ws.filter { it !in stop && it.toIntOrNull() == null && it !in numberWords && it.length > 2 }.maxByOrNull { it.length }
        return Parsed(kind, place, qty, found, replyLang(t), unknown)
    }

    fun isAction(message: String, db: FoodDB): Boolean = parse(message, db) != null

    // ── Выполнение (по факту, с честным текстом) ──

    fun handle(message: String, store: AppStore): NutrikReply? {
        val p = parse(message, store.db) ?: return null
        val lang = p.lang
        fun tr(en: String, ru: String, kk: String) = pick(lang, en, ru, kk)

        if (p.foods.isEmpty()) {
            val sugg = p.unknownWord?.let { w -> store.db.search(w, null).take(3).map { "${it.emoji} ${display(it, lang)}" } } ?: emptyList()
            val tail = if (sugg.isEmpty()) tr("Try: \"add 2 eggs to fridge\".", "Попробуй так: «добавь 2 яйца в холодильник».", "Былай жазып көр: «тоңазытқышқа 2 жұмыртқа қос».")
            else tr("Did you mean: ", "Может, ты имел в виду: ", "Мүмкін, мынау: ") + sugg.joinToString(", ") + "?"
            return NutrikReply(
                tr(
                    "🙈 I couldn't find that product in my food base, so I didn't change anything. ",
                    "🙈 Не нашёл такой продукт в базе, поэтому ничего не менял. ",
                    "🙈 Бұл өнімді базадан таппадым, сондықтан ештеңе өзгертпедім. ",
                ) + tail,
                NutrikMood.SAD,
            )
        }

        val lines = p.foods.map { execute(p.kind, p.place, p.qty, it, lang, store) }
        val mood = if (p.kind == Kind.DISCARD) NutrikMood.SAD else if (p.kind == Kind.EAT) NutrikMood.EATING else NutrikMood.CHEER
        return NutrikReply(lines.joinToString("\n"), mood)
    }

    /** Одно действие с одним продуктом — выполняется по-настоящему, текст пишется по факту. */
    fun execute(kind: Kind, place: StorageKind?, qty: Int, f: Food, lang: AppLang, store: AppStore): String {
        fun tr(en: String, ru: String, kk: String) = pick(lang, en, ru, kk)
        val nm = display(f, lang)
        if (kind == Kind.ADD_FRIDGE) {
            val to = place ?: FoodDB.defaultStorage(f)
            store.add(f, storage = to, count = qty, quiet = true)
            val total = store.data.pantry.filter { it.name == f.name && it.storage == to }.sumOf { it.qty }
            val where = tr(
                to.key.lowercase(),
                when (to) { StorageKind.FRIDGE -> "холодильник"; StorageKind.FREEZER -> "морозилку"; StorageKind.PANTRY -> "шкаф" },
                when (to) { StorageKind.FRIDGE -> "тоңазытқышқа"; StorageKind.FREEZER -> "мұздатқышқа"; StorageKind.PANTRY -> "шкафқа" },
            )
            return tr("✅ Added ${f.emoji} $nm ×$qty to your $where", "✅ Добавил ${f.emoji} $nm ×$qty в $where", "✅ ${f.emoji} $nm ×$qty $where қосылды") +
                (if (total > qty) tr(" — now ×$total.", " — теперь ×$total.", " — енді ×$total.") else ".")
        }
        val rows = store.sortedPantry.filter { it.name == f.name && (kind != Kind.FREEZE || it.storage != StorageKind.FREEZER) }
        val g = rows.firstOrNull() ?: return tr(
            "❌ There's no ${f.emoji} $nm in your fridge — I didn't change anything.",
            "❌ ${f.emoji} $nm нет в холодильнике — я ничего не менял.",
            "❌ Тоңазытқышта ${f.emoji} $nm жоқ — ештеңе өзгертпедім.",
        )
        val have = rows.sumOf { it.qty }
        return when (kind) {
            Kind.EAT -> {
                val n = min(qty, have)
                repeat(n) { store.sortedPantry.firstOrNull { it.name == f.name }?.let { store.eat(it.first.id, 100, finished = true) } }
                tr(
                    "🍽️ Logged: you ate ${f.emoji} $nm ×$n (≈${f.kcal * n} kcal, 100 g each). ",
                    "🍽️ Записал: ты съел ${f.emoji} $nm ×$n (≈${f.kcal * n} ккал, по 100 г). ",
                    "🍽️ Жазып қойдым: ${f.emoji} $nm ×$n жедің (≈${f.kcal * n} ккал, әрқайсысы 100 г). ",
                ) + left(f, store, lang)
            }
            Kind.DISCARD -> {
                val n = min(qty, have)
                repeat(n) {
                    store.sortedPantry.firstOrNull { it.name == f.name }?.let { r ->
                        store.throwAway(r.first.id, if (r.daysLeft < 0) WasteReason.EXPIRED else WasteReason.SPOILED)
                    }
                }
                tr(
                    "🗑️ Marked ${f.emoji} $nm ×$n as thrown away (oldest first). ",
                    "🗑️ Отметил: ${f.emoji} $nm ×$n выброшено (сначала старое). ",
                    "🗑️ Белгіледім: ${f.emoji} $nm ×$n тасталды (алдымен ескісі). ",
                ) + left(f, store, lang)
            }
            else -> {
                val units = rows.filter { it.storage == g.storage }.sumOf { it.qty }
                store.freeze(g.first.id)
                tr(
                    "❄️ Moved ${f.emoji} $nm ×$units to the freezer — good for ~3 months.",
                    "❄️ Переложил ${f.emoji} $nm ×$units в морозилку — хватит примерно на 3 месяца.",
                    "❄️ ${f.emoji} $nm ×$units мұздатқышқа салынды — шамамен 3 айға жетеді.",
                )
            }
        }
    }

    private fun left(f: Food, store: AppStore, lang: AppLang): String {
        val n = store.data.pantry.filter { it.name == f.name }.sumOf { it.qty }
        return if (n > 0) pick(lang, "×$n left.", "Осталось ×$n.", "×$n қалды.")
        else pick(lang, "None left.", "Больше не осталось.", "Енді қалмады.")
    }

    // ── Действия, предложенные ИИ-сервером ({type, name, qty}); имя проверяем по базе ──

    @Serializable
    data class ServerAction(val type: String, val name: String, val qty: Int? = null)

    private val serverTypes = setOf("add_fridge", "add_freezer", "eat", "discard", "freeze", "add_shopping")

    fun resolve(name: String, db: FoodDB): Food? {
        val n = name.trim()
        db.byName[n]?.let { return it }
        val low = n.lowercase()
        db.foods.firstOrNull { it.name.lowercase() == low }?.let { return it }
        // множественное / единственное число: "egg" → "Eggs", "tomatoes" → "Tomato"
        for (v in listOf(low + "s", low + "es", low.dropLast(1), low.dropLast(2))) {
            if (v.length <= 2) continue
            db.foods.firstOrNull { it.name.lowercase() == v }?.let { return it }
        }
        return FoodMatch.aliasFoods(low, db).firstOrNull() ?: FoodMatch.mentioned(low, db).firstOrNull()
    }

    /**
     * Выполнить действия ИИ: не больше 5, количество 1…99, продукт обязан найтись в базе, незнакомые типы
     * пропускаются. Возвращает честное подтверждение (что реально сделано / что нет).
     */
    fun perform(actions: List<ServerAction>, userText: String, store: AppStore): NutrikReply? {
        val lang = replyLang(userText.lowercase())
        fun tr(en: String, ru: String, kk: String) = pick(lang, en, ru, kk)
        val lines = mutableListOf<String>()
        val kinds = mutableListOf<Kind>()
        for (a in actions.take(5)) {
            val qty = min(99, max(1, a.qty ?: 1))
            val f = resolve(a.name, store.db)
            if (f == null) {
                val sugg = store.db.search(a.name, null).take(3).map { "${it.emoji} ${display(it, lang)}" }
                lines.add(
                    tr(
                        "🙈 I couldn't find \"${a.name}\" in my food base, so I didn't change anything.",
                        "🙈 Не нашёл «${a.name}» в базе продуктов, поэтому ничего не менял.",
                        "🙈 «${a.name}» өнімін базадан таппадым, сондықтан ештеңе өзгертпедім.",
                    ) + (if (sugg.isEmpty()) "" else tr(" Did you mean: ", " Может, это: ", " Мүмкін, мынау: ") + sugg.joinToString(", ") + "?"),
                )
                continue
            }
            if (a.type !in serverTypes) continue
            if (a.type == "add_shopping") {
                val had = f.name in store.data.shopping
                if (!had) store.addShopping(listOf(f.name))
                val d = display(f, lang)
                lines.add(
                    if (had) tr("🛒 ${f.emoji} $d is already on your shopping list.", "🛒 ${f.emoji} $d уже есть в списке покупок.", "🛒 ${f.emoji} $d сатып алу тізімінде бар.")
                    else tr("🛒 Added ${f.emoji} $d to your shopping list.", "🛒 Добавил ${f.emoji} $d в список покупок.", "🛒 ${f.emoji} $d сатып алу тізіміне қосылды."),
                )
                continue
            }
            val kind = when (a.type) {
                "eat" -> Kind.EAT
                "discard" -> Kind.DISCARD
                "freeze" -> Kind.FREEZE
                else -> Kind.ADD_FRIDGE
            }
            val place = when (a.type) { "add_fridge" -> StorageKind.FRIDGE; "add_freezer" -> StorageKind.FREEZER; else -> null }
            lines.add(execute(kind, place, qty, f, lang, store))
            kinds.add(kind)
        }
        if (lines.isEmpty()) return null
        val mood = if (Kind.DISCARD in kinds) NutrikMood.SAD else if (Kind.EAT in kinds) NutrikMood.EATING else NutrikMood.CHEER
        return NutrikReply(lines.joinToString("\n"), mood)
    }
}
