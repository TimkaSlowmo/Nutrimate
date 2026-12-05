package kz.innotech.nutrimate.droid.l10n

import kz.innotech.nutrimate.droid.data.FoodDB
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/** Язык интерфейса: English / Русский / Қазақша (как AppLang в iOS). */
@Serializable
enum class AppLang {
    @SerialName("en") EN,
    @SerialName("ru") RU,
    @SerialName("kk") KK;

    val code: String get() = name.lowercase()
    val flag: String get() = when (this) { EN -> "🇬🇧"; RU -> "🇷🇺"; KK -> "🇰🇿" }
    val native: String get() = when (this) { EN -> "English"; RU -> "Русский"; KK -> "Қазақша" }
    /** Приветствие Нутрика на этом языке (первый шаг регистрации). */
    val hello: String get() = when (this) {
        EN -> "Hi! I'm Nutrik 🐾 Let's pick your language."
        RU -> "Привет! Я Нутрик 🐾 Давай выберем язык."
        KK -> "Сәлем! Мен Нутрикпін 🐾 Тілді таңдайық."
    }
    val locale: Locale get() = when (this) { EN -> Locale.US; RU -> Locale("ru", "RU"); KK -> Locale("kk", "KZ") }

    companion object {
        /** Язык системы, если он русский или казахский, иначе английский. */
        fun system(preferred: List<String> = listOf(Locale.getDefault().language)): AppLang {
            for (c in preferred) {
                when (c.take(2).lowercase()) {
                    "ru" -> return RU
                    "kk" -> return KK
                    "en" -> return EN
                }
            }
            return EN
        }

        /** Текущий язык (выставляет AppStore при загрузке и при смене в профиле). */
        @Volatile var current: AppLang = EN
    }
}

/**
 * Таблица переводов: тот же strings.json, что у iOS ({ "English key": { "ru": "…", "kk": "…" } }),
 * плюс небольшая Android-таблица замен (androidOverrides), где в тексте iOS упоминается iPhone.
 */
object L10n {
    @Volatile private var table: Map<String, Map<String, String>> = emptyMap()

    fun load(json: String) {
        table = Json.decodeFromString<Map<String, Map<String, String>>>(json)
    }

    val keys: Set<String> get() = table.keys + androidOverrides.keys

    fun raw(key: String, lang: AppLang = AppLang.current): String {
        androidOverrides[key]?.let { return it[lang.code] ?: it["en"] ?: key }
        if (lang == AppLang.EN) return key
        val s = table[key]?.get(lang.code)
        return if (s.isNullOrEmpty()) key else s
    }

    /** Форма множественного числа: "one|few|many" (ru), "one|other" (en), одна форма (kk). */
    fun plural(n: Int, forms: String): String {
        val f = forms.split("|")
        if (f.size <= 1) return f.firstOrNull() ?: ""
        val a = abs(n)
        if (f.size >= 3) {
            val m10 = a % 10
            val m100 = a % 100
            if (m10 == 1 && m100 != 11) return f[0]
            if (m10 in 2..4 && m100 !in 12..14) return f[1]
            return f[2]
        }
        return if (a == 1) f[0] else f[1]
    }

    val androidOverrides: Map<String, Map<String, String>> = mapOf(
        "Your data stays on this iPhone." to mapOf(
            "en" to "Your data stays on this phone.",
            "ru" to "Все данные остаются на этом телефоне.",
            "kk" to "Деректеріңіз осы телефонда қалады.",
        ),
        "Notifications are off in iPhone Settings" to mapOf(
            "en" to "Notifications are off in Android settings",
            "ru" to "Уведомления выключены в настройках Android",
            "kk" to "Хабарландырулар Android баптауларында өшірулі",
        ),
        "Cook mode timers" to mapOf(
            "en" to "Cook mode timers",
            "ru" to "Таймеры готовки",
            "kk" to "Дайындау таймерлері",
        ),
        "Type or paste your shopping list — I'll find every product!" to mapOf(
            "en" to "Type or paste your shopping list — I'll find every product!",
            "ru" to "Напиши или вставь список покупок — я найду каждый продукт!",
            "kk" to "Сатып алу тізімін жаз немесе қой — әр өнімді табамын!",
        ),
        "Back from the shop? Add everything as a list" to mapOf(
            "en" to "Back from the shop? Add everything as a list",
            "ru" to "Вернулся из магазина? Добавь всё списком",
            "kk" to "Дүкеннен келдің бе? Бәрін тізіммен қос",
        ),
        "Type \"2 eggs, milk, bread\" — everything goes in at once" to mapOf(
            "en" to "Type \"2 eggs, milk, bread\" — everything goes in at once",
            "ru" to "Напиши «2 яйца, молоко, хлеб» — всё добавится сразу",
            "kk" to "«2 жұмыртқа, сүт, нан» деп жаз — бәрі бірден қосылады",
        ),
        "Nothing here. When you throw food away because you didn't like it, recipes with it go to the end of the list." to mapOf(
            "en" to "Nothing here. When you throw food away because you didn't like it, recipes with it go to the end of the list.",
            "ru" to "Здесь пусто. Если выбросить продукт с причиной «Не понравилось», рецепты с ним уйдут в конец списка.",
            "kk" to "Мұнда бос. Тағамды «ұнамады» деген себеппен тастасаң, онымен жасалатын рецепттер тізімнің соңына кетеді.",
        ),
        "Everything is saved on this iPhone automatically. Reinstalling the app on top keeps your data." to mapOf(
            "en" to "Everything is saved on this phone automatically. Reinstalling the app on top keeps your data.",
            "ru" to "Всё сохраняется на этом телефоне автоматически. Переустановка приложения поверх сохраняет данные.",
            "kk" to "Барлығы осы телефонда автоматты түрде сақталады. Қолданбаны үстінен қайта орнатсаң, деректер сақталады.",
        ),
        "I learn what you add, eat, cook and throw away — to put your usual things first and suggest better amounts and dishes. It stays on this iPhone." to mapOf(
            "en" to "I learn what you add, eat, cook and throw away — to put your usual things first and suggest better amounts and dishes. It stays on this phone.",
            "ru" to "Я запоминаю, что ты добавляешь, ешь, готовишь и выбрасываешь, — чтобы привычное было сверху, а количество и блюда подсказывались точнее. Всё остаётся на этом телефоне.",
            "kk" to "Не қосқаныңызды, жегеніңізді, пісіргеніңізді және тастағаныңызды есте сақтаймын — үйреншікті нәрселер жоғарыда тұрып, мөлшер мен тағам дәлірек ұсынылсын. Бәрі осы телефонда қалады.",
        ),
    )
}

/** Перевод строки интерфейса. Ключ — английский текст; `{0}`, `{1}`… — подстановки. */
fun L(key: String, vararg args: Any?): String {
    var s = L10n.raw(key).replace("⏱ ", "⏱\uFE0F ") // иначе Android рисует часы чёрным значком, а не эмодзи
    args.forEachIndexed { i, a -> s = s.replace("{$i}", a.toString()) }
    return s
}

/** Метка «это ключ перевода» для строк, которые хранятся в массивах и переводятся при показе через L(x). */
fun LK(key: String): String = key

/** Слово с числом в правильной форме: Lp(3, "product|products") → «3 продукта». */
fun Lp(n: Int, forms: String, withNumber: Boolean = true): String {
    val word = L10n.plural(n, L10n.raw(forms))
    return if (withNumber) "$n $word" else word
}

/** Название продукта, рецепта или категории на языке приложения (в данных всегда английское). */
fun N(englishName: String): String {
    val lang = AppLang.current
    if (lang == AppLang.EN) return englishName
    val db = FoodDB.shared
    db.byName[englishName]?.let { f ->
        val t = if (lang == AppLang.RU) f.ru else f.kk
        return if (t.isNullOrEmpty()) englishName else t
    }
    db.recipeByName[englishName]?.let { r ->
        val t = if (lang == AppLang.RU) r.ru else r.kk
        return if (t.isNullOrEmpty()) englishName else t
    }
    return L10n.raw(englishName, lang)
}

/** Валюта для денег в приложении. Внутри всё в долларах, показ — в выбранной валюте по примерному курсу. */
@Serializable
enum class AppCurrency(val symbol: String, val perUSD: Double) {
    @SerialName("kzt") KZT("₸", 520.0),
    @SerialName("usd") USD("$", 1.0),
    @SerialName("eur") EUR("€", 0.86),
    @SerialName("rub") RUB("₽", 80.0);

    val title: String get() = when (this) { KZT -> L("Tenge"); USD -> L("US dollar"); EUR -> L("Euro"); RUB -> L("Ruble") }

    /** Сумма в долларах → «$4.50», «2 340 ₸», «€3.90», «360 ₽». */
    fun format(usd: Double, decimals: Int = 0): String {
        val v = usd * perUSD
        val whole = this == KZT || this == RUB
        val d = if (whole) 0 else decimals
        val value = if (this == KZT && v >= 1000) round(v / 10) * 10 else v
        val plain = java.math.BigDecimal(value).setScale(d, java.math.RoundingMode.HALF_EVEN).toPlainString()
        val intPart = plain.substringBefore('.')
        val frac = if ('.' in plain) "." + plain.substringAfter('.') else ""
        val neg = intPart.startsWith("-")
        val digits = intPart.removePrefix("-").reversed().chunked(3).joinToString(" ").reversed()
        val n = (if (neg) "-" else "") + digits + frac
        return if (this == USD || this == EUR) symbol + n else "$n $symbol"
    }

    companion object {
        fun auto(lang: AppLang, region: String = Locale.getDefault().country): AppCurrency =
            if (region == "KZ" || lang == AppLang.KK || lang == AppLang.RU) KZT else USD

        @Volatile var current: AppCurrency = USD
    }
}

/** Деньги в выбранной валюте. `usd` — сумма в долларах. */
fun Money(usd: Double, decimals: Int = 0): String = AppCurrency.current.format(usd, decimals)
