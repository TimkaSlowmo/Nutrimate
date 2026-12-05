package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppCurrency
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * Данные пользователя. Хранятся в filesDir/nutrimate.json.
 * Миграции только мягкие: у КАЖДОГО поля есть значение по умолчанию, незнакомые поля игнорируются —
 * обновление APK ничего не стирает. Даты — миллисекунды с 1970.
 */

const val DAY_MS = 86_400_000L

fun newId(): String = UUID.randomUUID().toString()
fun now(): Long = System.currentTimeMillis()
fun localDate(t: Long): LocalDate = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).toLocalDate()
fun daysBetween(a: Long, b: Long): Int = ChronoUnit.DAYS.between(localDate(a), localDate(b)).toInt()
fun addDays(t: Long, days: Int): Long = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()).plusDays(days.toLong()).toInstant().toEpochMilli()
fun isToday(t: Long): Boolean = localDate(t) == LocalDate.now()

@Serializable
enum class StorageKind {
    @SerialName("fridge") FRIDGE,
    @SerialName("freezer") FREEZER,
    @SerialName("pantry") PANTRY;

    val key: String get() = when (this) { FRIDGE -> LK("Fridge"); FREEZER -> LK("Freezer"); PANTRY -> LK("Pantry") }
    val title: String get() = L(key)
    val emoji: String get() = when (this) { FRIDGE -> "🧊"; FREEZER -> "❄️"; PANTRY -> "🫙" }
}

@Serializable
enum class WasteReason {
    @SerialName("expired") EXPIRED,
    @SerialName("forgot") FORGOT,
    @SerialName("tooMuch") TOO_MUCH,
    @SerialName("spoiled") SPOILED,
    @SerialName("disliked") DISLIKED;

    val title: String get() = when (this) {
        EXPIRED -> L("⏰ It expired"); FORGOT -> L("🙈 Forgot about it"); TOO_MUCH -> L("🛒 Bought too much")
        SPOILED -> L("🦠 Went bad early"); DISLIKED -> L("😖 Did not like it")
    }
}

@Serializable
data class PantryItem(
    val id: String = newId(),
    val name: String = "",
    val emoji: String = "🍽️",
    val category: String = "Pantry",
    val kcal: Int = 0,
    val added: Long = now(),
    val expiry: Long = now(),
    val storage: StorageKind = StorageKind.FRIDGE,
    val qty: Int = 1,
    /** Остатки приготовленного блюда: name — рецепт, qty — порции. */
    val leftover: Boolean = false,
    /** Когда открыли упаковку: срок сокращён до «после вскрытия». */
    val opened: Long? = null,
    /** Выбранный размер упаковки, г или мл. null — обычный. */
    val pack: Int? = null,
) {
    val food: Food get() = FoodDB.shared.byName[name] ?: Food(emoji = emoji, name = name, kcal = kcal, category = category, shelf = 7)
    val daysLeft: Int get() = daysBetween(now(), expiry)
    val shelf: Int get() = max(1, daysBetween(added, expiry))
    val fresh: Double get() = min(1.0, max(0.0, daysLeft.toDouble() / shelf))
    val status: String
        get() {
            val d = daysLeft
            return when {
                d < 0 -> L("Expired {0} ago", Lp(-d, "day|days"))
                d == 0 -> L("Use today!")
                d == 1 -> L("Expires tomorrow")
                else -> L("{0} left", Lp(d, "day|days"))
            }
        }

    /** Ключ строки холодильника: одинаковый продукт в одном месте складывается; остатки и открытая упаковка — отдельно. */
    val groupKey: String get() = "$name|${storage.name.lowercase()}${if (leftover) "|leftover" else ""}${if (opened != null) "|opened" else ""}"
}

/** Одна строка холодильника: все партии одного продукта в одном месте, от старой (ближайший срок) к новой. */
data class PantryGroup(val batches: List<PantryItem>) {
    val first: PantryItem get() = batches[0]
    val id: String get() = first.groupKey
    val name get() = first.name
    val emoji get() = first.emoji
    val category get() = first.category
    val kcal get() = first.kcal
    val storage get() = first.storage
    val expiry get() = first.expiry
    val food get() = first.food
    val qty get() = batches.sumOf { it.qty }
    val daysLeft get() = first.daysLeft
    val fresh get() = first.fresh
    val status get() = first.status
    val isLeftover get() = first.leftover
    val opened get() = first.opened
    val title: String get() = if (qty > 1) "${N(name)} · $amountText" else N(name)
    val packInfo: PackInfo get() = first.packInfo
    val amountText: String get() = packInfo.amountText(qty)

    /** «Съел» по умолчанию: порция остатков, либо меньше для плотной еды. */
    val defaultGrams: Int
        get() {
            if (isLeftover) return FoodDB.shared.recipeByName[name]?.portionGrams ?: 100
            val k = FoodDB.shared.byName[name]?.kcal ?: kcal
            return if (k >= 500) 30 else if (k >= 300) 60 else 150
        }

    companion object {
        fun make(items: List<PantryItem>): List<PantryGroup> {
            val map = LinkedHashMap<String, MutableList<PantryItem>>()
            for (p in items) map.getOrPut(p.groupKey) { mutableListOf() }.add(p)
            return map.values.map { l -> PantryGroup(l.sortedBy { it.expiry }) }
        }
    }
}

@Serializable
data class LogEntry(val id: String = newId(), val emoji: String = "🍽️", val name: String = "", val kcal: Int = 0, val date: Long = now())

@Serializable
data class ChatMessage(val id: String = newId(), val text: String = "", val fromUser: Boolean = false, val recipe: String? = null, val date: Long = now(), val ai: Boolean? = null)

@Serializable
data class WeightEntry(val id: String = newId(), val date: Long = now(), val kg: Double = 0.0)

@Serializable
enum class EcoKind {
    @SerialName("eaten") EATEN, @SerialName("rescued") RESCUED, @SerialName("frozen") FROZEN,
    @SerialName("shared") SHARED, @SerialName("wasted") WASTED
}

/** Действие для недельных заданий: kind — «cook», «buy», «leftover». */
@Serializable
data class ActEvent(val kind: String = "", val n: Int = 1, val date: Long = now())

@Serializable
data class EcoEvent(val kind: EcoKind = EcoKind.EATEN, val money: Double = 0.0, val date: Long = now())

@Serializable
data class WasteEntry(val name: String = "", val category: String = "Pantry", val reason: WasteReason = WasteReason.EXPIRED, val money: Double = 0.0, val date: Long = now())

@Serializable
data class MemoryEvent(val kind: String = "add", val name: String = "", val qty: Int = 1, val storage: StorageKind? = null, val date: Long = now())

@Serializable
data class NotifySettings(
    val expiring: Boolean = true, val meals: Boolean = true, val shopping: Boolean = true, val weekly: Boolean = true,
    val breakfast: Int = 8 * 60 + 30, val lunch: Int = 13 * 60, val dinner: Int = 19 * 60,
    val mealsCustom: Boolean = false, val quietFrom: Int = 22 * 60, val quietTo: Int = 8 * 60,
) {
    /** Тихие часы (могут переходить через полночь). */
    fun isQuiet(minute: Int): Boolean = when {
        quietFrom == quietTo -> false
        quietFrom < quietTo -> minute >= quietFrom && minute < quietTo
        else -> minute >= quietFrom || minute < quietTo
    }
}

enum class BMICategory(val key: String, val emoji: String) {
    UNDER(LK("Underweight"), "🪶"), NORMAL(LK("Healthy weight"), "💚"), OVER(LK("Overweight"), "🟠"), OBESE(LK("Obesity"), "❤️‍🩹");

    val title: String get() = L(key)

    companion object {
        fun of(bmi: Double) = if (bmi < 18.5) UNDER else if (bmi < 25) NORMAL else if (bmi < 30) OVER else OBESE
    }
}

@Serializable
data class Profile(
    val registered: Boolean = false,
    val tutorialDone: Boolean = false,
    val name: String = "Friend",
    val email: String = "",
    val isMan: Boolean = true,
    val age: Int = 20,
    val weight: Double = 70.0,
    val height: Double = 175.0,
    /** Уровень активности 0…4 */
    val activity: Int = 1,
    /** -1 похудеть, 0 держать, 1 набрать */
    val goal: Int = 0,
    val joined: Long? = null,
    /** Аватар: "" — Нутрик, "initials" — инициалы, иначе эмодзи */
    val avatar: String = "",
) {
    /** Обмен веществ в покое — формула Миффлина — Сан-Жеора */
    val bmr: Int get() = (10 * weight + 6.25 * height - 5 * age + (if (isMan) 5 else -161)).roundToInt()
    val maintenance: Int get() = (bmr * activityFactor[activity.coerceIn(0, 4)]).roundToInt()
    val goalAdjust: Int get() = if (goal < 0) -400 else if (goal > 0) 300 else 0
    /** Цель на день: не ниже BMR при похудении; при недовесе «похудеть» не применяется. */
    val targetCalories: Int
        get() = when {
            goal < 0 && bmiCategory == BMICategory.UNDER -> maintenance
            goal < 0 -> max(bmr, maintenance + goalAdjust)
            else -> maintenance + goalAdjust
        }
    val bmi: Double get() = if (height > 0) weight / (height / 100).pow(2) else 0.0
    val bmiCategory: BMICategory get() = BMICategory.of(bmi)
    val healthyRange: ClosedFloatingPointRange<Double>
        get() { val h2 = (height / 100).pow(2); return (18.5 * h2)..(24.9 * h2) }

    companion object {
        val activityTitles = listOf(LK("🛋️ Sitting most of the day"), LK("🚶 Light (walks, 1–2 workouts/week)"), LK("🏃 Moderate (3–5 workouts/week)"), LK("🏋️ Active (6–7 workouts/week)"), LK("⚡ Very active (sport + physical job)"))
        val activityShort = listOf(LK("Sitting"), LK("Light"), LK("Moderate"), LK("Active"), LK("Very active"))
        val activityFactor = listOf(1.2, 1.375, 1.55, 1.725, 1.9)
        val goalTitles = mapOf(-1 to LK("Lose"), 0 to LK("Keep"), 1 to LK("Gain"))
    }
}

@Serializable
data class Stats(
    val consumed: Int = 0, val rescued: Int = 0, val wasted: Int = 0, val cooked: Int = 0, val bought: Int = 0, val frozen: Int = 0, val shared: Int = 0,
    val leftoversSaved: Int = 0,
    val rescuedMoney: Double = 0.0, val wastedMoney: Double = 0.0,
    val streakStart: Long = now(),
)

@Serializable
enum class AppAppearance {
    @SerialName("light") LIGHT, @SerialName("dark") DARK, @SerialName("system") SYSTEM;

    val title: String get() = when (this) { LIGHT -> L("Day"); DARK -> L("Night"); SYSTEM -> L("Auto") }
}

@Serializable
data class AppData(
    val schema: Int = 1,
    val profile: Profile = Profile(),
    val pantry: List<PantryItem> = emptyList(),
    val log: List<LogEntry> = emptyList(),
    val shopping: List<String> = emptyList(),
    val weights: List<WeightEntry> = emptyList(),
    val unlocked: List<String> = emptyList(),
    val dislikes: List<String> = emptyList(),
    val wasteLog: List<WasteEntry> = emptyList(),
    val stats: Stats = Stats(),
    val events: List<EcoEvent> = emptyList(),
    val notifications: Boolean = false,
    val nutrikBuddy: Boolean = true,
    val chat: List<ChatMessage> = emptyList(),
    val suggestIndex: Int = 0,
    val smartNutrik: Boolean = true,
    val deviceId: String = newId(),
    val language: AppLang = AppLang.system(),
    val appearance: AppAppearance = AppAppearance.LIGHT,
    val currency: AppCurrency? = null,
    val acts: List<ActEvent> = emptyList(),
    val questsDone: List<String> = emptyList(),
    val scanInfoSeen: Boolean = false,
    val notify: NotifySettings = NotifySettings(),
    val notifyAsked: Boolean = false,
    val plannedDishes: Map<String, List<String>> = emptyMap(),
    val notifySkipDay: String = "",
    /** Личная память: что человек добавляет, ест, готовит, выбрасывает. Только на телефоне. */
    val memory: List<MemoryEvent> = emptyList(),
) {
    val effectiveCurrency: AppCurrency get() = currency ?: AppCurrency.auto(language)
}

data class Medal(val id: String, val emoji: String, val title: String, val desc: String) {
    companion object {
        val all = listOf(
            Medal("first", "🍽️", LK("First Bite"), LK("Eat or cook your first product")),
            Medal("rescue", "🦸", LK("Rescuer"), LK("Save 3 products that were about to expire")),
            Medal("chef", "👨‍🍳", LK("Home Chef"), LK("Cook 3 recipes")),
            Medal("fridge", "🧊", LK("Fridge Master"), LK("Have 10 products in your fridge")),
            Medal("streak", "🌱", LK("Zero Waste Week"), LK("7 days without throwing food away")),
            Medal("shop", "🛒", LK("Smart Shopper"), LK("Buy a product from your shopping list")),
            Medal("weight", "⚖️", LK("Weigh-in"), LK("Log your weight 3 times")),
            Medal("planet", "🌍", LK("Planet Hero"), LK("Avoid 2 kg of CO₂ by rescuing food")),
            Medal("freezer", "❄️", LK("Ice Saver"), LK("Freeze 3 products before they spoil")),
            Medal("share", "🤝", LK("Good Neighbor"), LK("Share food with someone instead of binning it")),
            Medal("cleanfridge", "✨", LK("Clean Fridge"), LK("5+ products and nothing expired")),
            Medal("chatty", "💬", LK("Chatterbox"), LK("Ask Nutrik 5 questions")),
            Medal("champion", "🏆", LK("Weekly Champion"), LK("Complete all 3 challenges of a week")),
            Medal("leftovers", "🥡", LK("Leftover Hero"), LK("Save 3 leftover portions for later instead of binning them")),
        )
    }
}
