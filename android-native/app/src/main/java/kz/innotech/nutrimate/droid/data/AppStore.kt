package kz.innotech.nutrimate.droid.data

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kz.innotech.nutrimate.droid.l10n.AppCurrency
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Виды вибро — аналоги UIImpactFeedbackGenerator / UISelectionFeedbackGenerator iOS. */
enum class Haptic { SOFT, LIGHT, MEDIUM, RIGID, HEAVY, SELECTION, SUCCESS }

/** «Отменить» после действия (плашка над таб-баром). `icon` — имя значка из ui/theme/Icons. */
data class UndoInfo(val icon: String, val text: String, val id: String = newId())

/** Сценка Нутрика (выбегает снизу слева, ест / грустит / радуется). */
data class NutrikReaction(val kind: Kind, val text: String, val emoji: String? = null, val id: String = newId()) {
    enum class Kind { EAT, SAD, CHEER }
}

data class ShopHint(val homeQty: Int = 0, val homeDays: Int? = null, val wasted: Int = 0) {
    val isEmpty get() = homeQty == 0 && wasted == 0
}

data class DayValue(val day: Long, val value: Int)
data class WeekEco(val week: Long, val saved: Int, val wasted: Int)
data class NamedCount(val name: String, val count: Int)
data class Level(val n: Int, val title: String, val progress: Double, val toNext: Int)
data class BatchItem(val food: Food, val qty: Int, val storage: StorageKind)

/**
 * Всё состояние приложения (как AppStore.swift). `data` неизменяемая; каждое изменение сохраняется
 * на диск с задержкой 0.4 с, поэтому обновление и перезапуск ничего не стирают.
 */
@Stable
class AppStore(
    private val repo: Repository,
    private val scope: CoroutineScope,
    initial: AppData? = null,
    /** Режим скриншотов: демо-данные, задания не отмечаются. */
    val demoMode: Boolean = false,
) {
    private var _data by mutableStateOf(AppData())
    private var saveJob: Job? = null

    var data: AppData
        get() = _data
        private set(value) {
            applyGlobals(value)
            _data = value
            groupsCache = null
            rankCache = null
            scheduleSave()
        }

    var toast by mutableStateOf<String?>(null)
    var newMedal by mutableStateOf<Medal?>(null)
    var reaction by mutableStateOf<NutrikReaction?>(null)
    var undo by mutableStateOf<UndoInfo?>(null)
    private var undoSnapshot: AppData? = null

    var feedback: (Haptic) -> Unit = {}

    /** Системный планировщик уведомлений; в режиме снимков и тестах — null. */
    var reminders: ReminderGateway? = null
    private var reminderJob: Job? = null
    /** Рецепт, который надо открыть в режиме готовки (кнопка «Готовить» в уведомлении). */
    var cookRequest by mutableStateOf<Recipe?>(null)

    val db: FoodDB get() = FoodDB.shared

    init {
        var d = initial ?: repo.load()
        applyGlobals(d)
        // одинаковые продукты складываются в одну строку; ккал продукта — только из базы
        val merged = normalized(d.pantry)
        d = d.copy(pantry = merged.map { p ->
            val f = if (p.leftover) null else FoodDB.shared.byName[p.name]
            if (f != null && f.kcal != p.kcal) p.copy(kcal = f.kcal) else p
        })
        if (d.profile.registered && d.profile.joined == null) d = d.copy(profile = d.profile.copy(joined = joinedDate(d)))
        _data = d
    }

    private fun applyGlobals(d: AppData) {
        AppLang.current = d.language
        AppCurrency.current = d.effectiveCurrency
    }

    /** Любое изменение данных (экраны используют это для настроек и профиля). */
    fun update(block: (AppData) -> AppData) { data = block(data) }
    fun updateProfile(block: (Profile) -> Profile) = update { it.copy(profile = block(it.profile)) }

    private fun scheduleSave() {
        if (reminders != null) {
            reminderJob?.cancel()
            reminderJob = scope.launch { delay(2000); refreshReminders() }
        }
        saveJob?.cancel()
        saveJob = scope.launch { delay(400); val d = _data; withContext(Dispatchers.IO) { repo.save(d) } }
    }

    fun saveNow() {
        saveJob?.cancel()
        repo.save(_data)
    }

    // ── Вычисляемое ──
    private var groupsCache: List<PantryGroup>? = null
    private var rankCache: List<Recipe>? = null

    val pantryNames: Set<String> get() = data.pantry.map { it.name }.toSet()
    fun count(name: String) = data.pantry.sumOf { if (it.name == name) it.qty else 0 }

    /** Строки холодильника, от ближайшего срока к дальнему. */
    val sortedPantry: List<PantryGroup>
        get() {
            val d = data // подписка Compose
            return groupsCache ?: PantryGroup.make(d.pantry).sortedBy { it.expiry }.also { groupsCache = it }
        }
    val unitCount get() = data.pantry.sumOf { it.qty }
    val expiringSoon get() = sortedPantry.filter { it.daysLeft <= 2 }
    val toRescue get() = expiringSoon.filter { it.daysLeft >= 0 }
    val planRiskCount get() = sortedPantry.count { it.storage != StorageKind.FREEZER && it.daysLeft in 0..PLAN_WINDOW }
    val expired get() = sortedPantry.filter { it.daysLeft < 0 }
    fun group(key: String) = sortedPantry.firstOrNull { it.id == key }
    val todayLog get() = data.log.filter { isToday(it.date) }
    val eatenToday get() = todayLog.sumOf { it.kcal }
    val targetCalories get() = data.profile.targetCalories
    val co2 get() = data.stats.rescued * 0.3 * 2.5
    val ecoScore: Int
        get() { val s = data.stats; return if (s.consumed + s.wasted == 0) 100 else (100.0 * s.consumed / (s.consumed + s.wasted)).roundToInt() }
    val streakDays get() = daysBetween(data.stats.streakStart, now())
    val moneyAtRisk: Double get() = toRescue.sumOf { g -> g.batches.filter { it.daysLeft <= 2 }.sumOf { price(it.category) * it.qty } }
    fun price(category: String) = FoodDB.price[category] ?: 2.0
    val habits get() = Habits(data.memory)
    val rescuedKg get() = data.stats.rescued * 0.3
    val wastedKg get() = data.stats.wasted * 0.3
    fun item(id: String) = data.pantry.firstOrNull { it.id == id }

    fun shopHint(name: String): ShopHint {
        var qty = 0
        var days: Int? = null
        for (g in sortedPantry) if (g.name == name && !g.isLeftover) for (b in g.batches) if (b.daysLeft >= 0) {
            qty += b.qty
            days = min(days ?: b.daysLeft, b.daysLeft)
        }
        val since = addDays(now(), -60)
        return ShopHint(qty, days, data.wasteLog.count { it.name == name && it.date >= since })
    }

    fun removeShoppingAtHome(): Int {
        val home = data.shopping.filter { shopHint(it).homeQty > 0 }
        if (home.isEmpty()) return 0
        update { it.copy(shopping = it.shopping.filter { n -> n !in home }) }
        say(L("🏠 {0} removed — you already have them", Lp(home.size, "product|products")))
        return home.size
    }

    fun rankedRecipes(): List<Recipe> {
        val d = data
        rankCache?.let { return it }
        val have = pantryNames
        val urgent = toRescue.map { it.name }.toSet()
        val cooked = Habits(d.memory).cookedBonus()
        fun score(r: Recipe): Int {
            val miss = r.missing(have).size
            return (if (miss == 0) 1000 else 0) +
                r.ingredients.count { it.name in urgent } * 50 +
                r.ingredients.count { it.name in have } * 10 - miss +
                (cooked[r.name] ?: 0)
        }
        return db.recipes
            .filter { r -> r.ingredients.none { i -> d.dislikes.any { i.name.lowercase().contains(it) } } }
            .map { it to score(it) }
            .sortedByDescending { it.second }
            .map { it.first }
            .also { rankCache = it }
    }

    // ── Действия ──

    private var toastJob: Job? = null
    fun say(text: String) {
        toast = text
        toastJob?.cancel()
        toastJob = scope.launch { delay(2200); if (toast == text) toast = null }
    }

    /** Реакция Нутрика вместо обычного тоста (если сценки включены и туториал пройден). */
    fun react(kind: NutrikReaction.Kind, text: String, emoji: String? = null) {
        if (data.nutrikBuddy && data.profile.tutorialDone) reaction = NutrikReaction(kind, text, emoji) else say(text)
    }

    private var undoJob: Job? = null
    private fun remember(icon: String, text: String) {
        undoSnapshot = data
        val u = UndoInfo(icon, text)
        undo = u
        undoJob?.cancel()
        undoJob = scope.launch { delay(6000); if (undo?.id == u.id) { undo = null; undoSnapshot = null } }
    }

    fun performUndo() {
        val s = undoSnapshot ?: return
        val cur = data
        undoSnapshot = null
        data = s.copy(chat = cur.chat, language = cur.language, appearance = cur.appearance, notifications = cur.notifications, nutrikBuddy = cur.nutrikBuddy)
        undo = null
        reaction = null
        feedback(Haptic.SOFT)
        say(L("↩️ Undone — everything is back"))
    }

    fun dismissUndo() { undo = null; undoSnapshot = null }

    fun memorize(kind: String, name: String, qty: Int = 1, storage: StorageKind? = null) =
        update { it.copy(memory = (it.memory + MemoryEvent(kind, name, qty, storage)).takeLast(Habits.LIMIT)) }

    fun forget(name: String) = update { it.copy(memory = it.memory.filter { m -> m.name != name }) }
    fun forgetAll() = update { it.copy(memory = emptyList()) }

    fun add(f: Food, days: Int? = null, storage: StorageKind? = null, count: Int = 1, quiet: Boolean = false) {
        val t = now()
        val place = storage ?: FoodDB.defaultStorage(f)
        val exp = addDays(t, days ?: f.shelf)
        val n = max(1, count)
        memorize("add", f.name, n, place)
        update { it.copy(pantry = addToPantry(it.pantry, f, t, exp, place, n)) }
        if (!quiet) {
            feedback(Haptic.LIGHT)
            val total = data.pantry.filter { it.name == f.name && !it.leftover && it.storage == place }.sumOf { it.qty }
            val what = if (n > 1) "$n× ${N(f.name)}" else N(f.name)
            val msg = L("{0} {1} added to your {2}", f.emoji, what, place.title.lowercase())
            say(if (total > n) msg + L(" · now ×{0}", total) else msg)
        }
        checkMedals()
    }

    private fun takeOne(id: String) = update { d ->
        d.copy(pantry = d.pantry.mapNotNull { p -> if (p.id != id) p else if (p.qty > 1) p.copy(qty = p.qty - 1) else null })
    }

    /** Самая старая партия того же продукта в том же месте: «съел»/«выбросил» списывают сначала её. */
    private fun oldest(id: String): PantryItem? {
        val p = item(id) ?: return null
        return data.pantry.filter { it.groupKey == p.groupKey }.minByOrNull { it.expiry }
    }

    fun increment(key: String) {
        val newest = group(key)?.batches?.lastOrNull() ?: return
        update { d -> d.copy(pantry = d.pantry.map { if (it.id == newest.id) it.copy(qty = it.qty + 1) else it }) }
        feedback(Haptic.LIGHT)
    }

    fun decrement(key: String) {
        val newest = group(key)?.batches?.lastOrNull() ?: return
        takeOne(newest.id)
        feedback(Haptic.LIGHT)
    }

    fun decrementAny(name: String) {
        val g = sortedPantry.lastOrNull { it.name == name } ?: return
        decrement(g.id)
    }

    private fun use(p: PantryItem) {
        val rescued = p.daysLeft in 0..2
        update { d ->
            val s = d.stats.copy(consumed = d.stats.consumed + 1)
            if (rescued) d.copy(
                stats = s.copy(rescued = s.rescued + 1, rescuedMoney = s.rescuedMoney + price(p.category)),
                events = d.events + EcoEvent(EcoKind.RESCUED, price(p.category)),
            ) else d.copy(stats = s, events = d.events + EcoEvent(EcoKind.EATEN, 0.0))
        }
    }

    fun eat(id: String, grams: Int, finished: Boolean) {
        val p = oldest(id) ?: return
        remember("fork.knife", L("Eaten: {0}", "${p.emoji} ${N(p.name)}"))
        memorize("eat", p.name)
        if (finished) {
            use(p)
            takeOne(p.id)
        }
        val per100 = if (p.leftover) p.kcal else (db.byName[p.name]?.kcal ?: p.kcal)
        update { it.copy(log = it.log + LogEntry(emoji = p.emoji, name = "${N(p.name)} · $grams ${L("g")}", kcal = (per100 * grams / 100.0).roundToInt())) }
        feedback(Haptic.MEDIUM)
        react(NutrikReaction.Kind.EAT, if (finished && p.daysLeft in 0..2) L("Rescued & yummy! {0} logged 🦸", N(p.name)) else L("Yum! {0} logged", N(p.name)), p.emoji)
        checkMedals()
    }

    fun logFood(f: Food, grams: Int) {
        val kcal = (f.kcal * grams / 100.0).roundToInt()
        update { it.copy(log = it.log + LogEntry(emoji = f.emoji, name = "${N(f.name)} · $grams ${L("g")}", kcal = kcal)) }
        feedback(Haptic.LIGHT)
        say(L("{0} +{1} kcal", f.emoji, kcal))
        checkMedals()
    }

    fun removeLog(id: String) = update { it.copy(log = it.log.filter { e -> e.id != id }) }

    fun throwAway(id: String, reason: WasteReason) {
        val p = oldest(id) ?: return
        remember("trash", L("Thrown away: {0}", "${p.emoji} ${N(p.name)}"))
        takeOne(p.id)
        memorize("waste", p.name)
        update { d ->
            val money = price(p.category)
            val dislikes = if (reason == WasteReason.DISLIKED && p.name.lowercase() !in d.dislikes) d.dislikes + p.name.lowercase() else d.dislikes
            d.copy(
                stats = d.stats.copy(wasted = d.stats.wasted + 1, wastedMoney = d.stats.wastedMoney + money, streakStart = now()),
                wasteLog = d.wasteLog + WasteEntry(p.name, p.category, reason, money),
                events = d.events + EcoEvent(EcoKind.WASTED, money),
                dislikes = dislikes,
            )
        }
        feedback(Haptic.RIGID)
        react(NutrikReaction.Kind.SAD, L("Oops… {0} went to the bin 😿 Next time we'll save it!", p.emoji))
    }

    /** Заморозить всю строку; статистика — по штукам. */
    fun freeze(id: String) {
        val p = item(id) ?: return
        remember("snowflake", L("Frozen: {0}", "${p.emoji} ${N(p.name)}"))
        val batch = data.pantry.filter { it.groupKey == p.groupKey }
        var units = 0
        var rescued = 0
        var money = 0.0
        val events = mutableListOf<EcoEvent>()
        for (b in batch) repeat(b.qty) {
            if (b.daysLeft in 0..2) { rescued++; money += price(b.category) }
            events.add(EcoEvent(EcoKind.FROZEN, price(b.category)))
            units++
        }
        val exp = addDays(now(), 90)
        update { d ->
            d.copy(
                stats = d.stats.copy(rescued = d.stats.rescued + rescued, rescuedMoney = d.stats.rescuedMoney + money, frozen = d.stats.frozen + units),
                events = d.events + events,
                pantry = normalized(d.pantry.map { if (it.groupKey == p.groupKey) it.copy(storage = StorageKind.FREEZER, expiry = exp, opened = null) else it }),
            )
        }
        feedback(Haptic.LIGHT)
        react(NutrikReaction.Kind.CHEER, if (units > 1) L("❄️ {0}× {1} frozen — good for 3 more months!", units, N(p.name)) else L("❄️ Frozen — good for 3 more months!"))
        checkMedals()
    }

    fun share(id: String) {
        val p = oldest(id) ?: return
        remember("hand.raised", L("Shared: {0}", "${p.emoji} ${N(p.name)}"))
        takeOne(p.id)
        update { d ->
            val money = price(p.category)
            d.copy(
                stats = d.stats.copy(shared = d.stats.shared + 1, rescued = d.stats.rescued + 1, consumed = d.stats.consumed + 1, rescuedMoney = d.stats.rescuedMoney + money),
                events = d.events + EcoEvent(EcoKind.SHARED, money),
            )
        }
        feedback(Haptic.MEDIUM)
        react(NutrikReaction.Kind.CHEER, L("🤝 Shared! That's real zero waste"))
        checkMedals()
    }

    /** «Открыл(а)»: одна штука из самой старой партии становится открытой со сроком «после вскрытия». */
    fun open(id: String): Int? {
        val p = oldest(id) ?: return null
        if (p.opened != null || p.storage == StorageKind.FREEZER || p.leftover) return null
        val days = FoodDB.openedDays(p.food, p.daysLeft) ?: return null
        remember("lock.open", L("Opened: {0}", "${p.emoji} ${N(p.name)}"))
        takeOne(p.id)
        val t = now()
        val moved = p.storage == StorageKind.PANTRY && FoodDB.fridgeWhenOpened(p.food)
        val o = p.copy(id = newId(), qty = 1, opened = t, added = t, expiry = min(p.expiry, addDays(t, days)), storage = if (moved) StorageKind.FRIDGE else p.storage)
        update { it.copy(pantry = it.pantry + o) }
        feedback(Haptic.LIGHT)
        val left = max(1, o.daysLeft)
        val what = "${p.emoji} ${N(p.name)}"
        say(if (moved) L("🔓 {0} opened and moved to the fridge — use within {1}", what, Lp(left, "day|days")) else L("🔓 {0} opened — use within {1}", what, Lp(left, "day|days")))
        return days
    }

    /** Убрать строку целиком без статистики. */
    fun delete(id: String) {
        val p = item(id) ?: return
        remember("xmark.bin", L("Removed: {0}", "${p.emoji} ${N(p.name)}"))
        update { d -> d.copy(pantry = d.pantry.filter { it.groupKey != p.groupKey }) }
    }

    fun setExpiry(id: String, t: Long) = update { d -> d.copy(pantry = d.pantry.map { if (it.id == id) it.copy(expiry = t) else it }) }

    fun setPack(id: String, size: Int) {
        val p = item(id) ?: return
        update { d -> d.copy(pantry = d.pantry.map { if (it.groupKey == p.groupKey) it.copy(pack = size) else it }) }
    }

    fun move(id: String, to: StorageKind) {
        val p = item(id) ?: return
        if (p.storage == to) return
        update { d -> d.copy(pantry = normalized(d.pantry.map { if (it.groupKey == p.groupKey) it.copy(storage = to) else it })) }
    }

    fun cook(r: Recipe, portions: Int, leftovers: Int = 0) {
        remember("frying.pan", L("Cooked: {0}", "${r.emoji} ${N(r.name)}"))
        for (ing in r.ingredients) {
            var need = ing.pieces ?: 1
            var first = true
            while (need > 0) {
                val p = data.pantry.filter { it.name == ing.name && !it.leftover }.minByOrNull { it.expiry } ?: break
                if (first) { use(p); first = false }
                takeOne(p.id)
                need--
            }
        }
        update { it.copy(log = it.log + LogEntry(emoji = r.emoji, name = "${N(r.name)} ×$portions", kcal = r.kcal * portions), stats = it.stats.copy(cooked = it.stats.cooked + 1)) }
        memorize("cook", r.name)
        act("cook")
        feedback(Haptic.MEDIUM)
        if (leftovers > 0) {
            val t = now()
            val exp = addDays(t, LEFTOVER_DAYS)
            update { d ->
                val i = d.pantry.indexOfFirst { it.leftover && it.name == r.name && it.storage == StorageKind.FRIDGE && abs(daysBetween(it.expiry, exp)) <= 1 }
                val pantry = if (i >= 0) d.pantry.mapIndexed { j, p -> if (j == i) p.copy(qty = p.qty + leftovers) else p }
                else d.pantry + PantryItem(name = r.name, emoji = r.emoji, category = "Ready Meals", kcal = r.kcalPer100, added = t, expiry = exp, storage = StorageKind.FRIDGE, qty = leftovers, leftover = true)
                d.copy(pantry = pantry, stats = d.stats.copy(leftoversSaved = d.stats.leftoversSaved + leftovers))
            }
            act("leftover", leftovers)
            react(NutrikReaction.Kind.CHEER, L("Bon appétit! 🥡 {0} saved in the fridge — eat within 3 days", Lp(leftovers, "portion|portions")), r.emoji)
        } else {
            react(NutrikReaction.Kind.EAT, L("Bon appétit! {0} cooked 👩‍🍳", N(r.name)), r.emoji)
        }
        checkMedals()
    }

    /** Быстрое добавление списком / по чеку: всё одним действием, с «Отменить». */
    fun addBatch(items: List<BatchItem>) {
        if (items.isEmpty()) return
        val units = items.sumOf { it.qty }
        remember("cart.badge.plus", L("Added: {0}", Lp(units, "product|products")))
        for (it in items) {
            add(it.food, storage = it.storage, count = it.qty, quiet = true)
            if (it.food.name in data.shopping) {
                update { d -> d.copy(shopping = d.shopping.filter { n -> n != it.food.name }, stats = d.stats.copy(bought = d.stats.bought + 1)) }
                act("buy")
            }
        }
        feedback(Haptic.MEDIUM)
        react(NutrikReaction.Kind.CHEER, L("{0} put away — I'll watch the dates 👀", Lp(units, "product|products")), items.first().food.emoji)
        checkMedals()
    }

    fun addShopping(names: List<String>) {
        val fresh = names.filter { it !in data.shopping }.distinct()
        if (fresh.isEmpty()) return
        update { it.copy(shopping = it.shopping + fresh) }
        val home = if (fresh.size == 1 && names.size == 1) shopHint(names[0]).homeQty else 0
        if (home > 0) say(L("🛒 Added. Heads up: you already have {0} ×{1} at home", N(names[0]), home))
        else say(L("🛒 {0} added to shopping list", fresh.size))
    }

    fun removeShopping(n: String) = update { it.copy(shopping = it.shopping.filter { s -> s != n }) }

    fun buy(n: String) {
        removeShopping(n)
        db.byName[n]?.let {
            update { d -> d.copy(stats = d.stats.copy(bought = d.stats.bought + 1)) }
            act("buy")
            add(it)
        }
    }

    fun addWeight(kg: Double) {
        update { it.copy(weights = it.weights + WeightEntry(kg = kg), profile = it.profile.copy(weight = kg)) }
        checkMedals()
    }

    fun register(name: String, email: String, isMan: Boolean, age: Int, weight: Double, height: Double, activity: Int = 1, goal: Int = 0, demo: Boolean) {
        update { d ->
            d.copy(
                profile = d.profile.copy(
                    name = name.ifEmpty { "Friend" }, email = email, isMan = isMan, age = age, weight = weight, height = height,
                    activity = activity.coerceIn(0, 4), goal = goal.coerceIn(-1, 1), joined = now(),
                ),
                weights = listOf(WeightEntry(kg = weight)),
                stats = d.stats.copy(streakStart = now()),
            )
        }
        if (demo) loadDemo()
        update { it.copy(profile = it.profile.copy(registered = true)) }
        saveNow()
    }

    fun loadDemo() {
        val demo = listOf(
            "Banana" to 1, "Milk" to 0, "Kefir" to 2, "Tomato" to 1, "Bell Pepper" to 3, "Eggs" to 12,
            "Chicken Breast" to 1, "White Bread" to 0, "Apple" to 9, "Potato" to 20, "Carrot" to 14,
            "Onion" to 25, "Cheddar Cheese" to 10, "Spinach" to -1, "Rice" to 300, "Flour" to 200,
            "Sugar" to 300, "Butter" to 20, "Vegetable Oil" to 300, "Strawberry" to 2, "Kurt" to 60,
        )
        for ((n, d) in demo) db.byName[n]?.let { add(it, days = d, quiet = true) }
        say(L("🧺 Demo products added"))
    }

    val daysWithUs get() = max(1, daysBetween(joinedDate(data), now()) + 1)

    /** Очки опыта — за полезные действия, не за отходы. */
    val xp: Int
        get() {
            val s = data.stats
            return s.consumed * 2 + s.rescued * 10 + s.cooked * 15 + s.frozen * 5 + s.shared * 10 + s.bought * 3 + data.unlocked.size * 25 + Challenges.xp(data.questsDone)
        }
    val level: Level
        get() {
            val x = xp
            var n = 1
            while (50 * n * n <= x) n++
            val lo = 50 * (n - 1) * (n - 1)
            val hi = 50 * n * n
            val titles = listOf(LK("Sprout"), LK("Saver"), LK("Rescuer"), LK("Eco Hero"), LK("Zero-Waste Pro"), LK("Planet Keeper"), LK("Legend"))
            return Level(n, L(titles[min(n - 1, titles.size - 1)]), (x - lo).toDouble() / (hi - lo), hi - x)
        }

    // ── Eco и статистика ──
    fun caloriesByDay(days: Int = 7): List<DayValue> = (days - 1 downTo 0).map { back ->
        val d = addDays(now(), -back)
        DayValue(d, data.log.filter { localDate(it.date) == localDate(d) }.sumOf { it.kcal })
    }

    fun ecoByWeek(weeks: Int = 6): List<WeekEco> {
        val today = java.time.LocalDate.now()
        val thisWeek = today.minusDays((today.dayOfWeek.value - 1).toLong())
        return (weeks - 1 downTo 0).map { back ->
            val start = thisWeek.minusWeeks(back.toLong())
            val end = start.plusWeeks(1)
            val inWeek = data.events.filter { val d = localDate(it.date); !d.isBefore(start) && d.isBefore(end) }
            WeekEco(
                start.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli(),
                inWeek.count { it.kind == EcoKind.RESCUED || it.kind == EcoKind.FROZEN || it.kind == EcoKind.SHARED },
                inWeek.count { it.kind == EcoKind.WASTED },
            )
        }
    }

    val wasteReasons: List<NamedCount>
        get() = WasteReason.entries.mapNotNull { r -> data.wasteLog.count { it.reason == r }.takeIf { it > 0 }?.let { NamedCount(r.title, it) } }
    val wasteCategories: List<NamedCount>
        get() = data.wasteLog.groupingBy { it.category }.eachCount().map { NamedCount(it.key, it.value) }.sortedByDescending { it.count }

    fun eraseAll() {
        val lang = data.language
        data = AppData(language = lang)
        saveNow()
        reminders?.clear()
    }

    // ── Уведомления ──

    /** Перепланировать уведомления и запомнить, какие блюда в них предложены. */
    fun refreshReminders() {
        val gateway = reminders ?: return
        if (demoMode || !data.notifications) return
        val dishes = SmartNotify.rememberDishes(data.plannedDishes, gateway.reschedule(data))
        // без этой проверки сохранение зациклилось бы: изменение data снова планирует уведомления
        if (dishes != data.plannedDishes) update { it.copy(plannedDishes = dishes) }
    }

    fun turnNotificationsOff() {
        update { it.copy(notifications = false, notifyAsked = true) }
        reminders?.clear()
    }

    /** Ответ на запрос разрешения при включении уведомлений. */
    fun answerNotifications(granted: Boolean) {
        update { it.copy(notifications = granted, notifyAsked = true) }
        if (granted) {
            refreshReminders()
            say(L("🔔 Nutrik will suggest what to cook at the right time"))
        } else {
            reminders?.clear()
            say(L("Notifications are off in iPhone Settings"))
        }
    }

    fun skipNotificationsToday() {
        update { it.copy(notifySkipDay = SmartNotify.dayKey(now())) }
        saveNow()
        refreshReminders()
    }

    fun finishTutorial() = updateProfile { it.copy(tutorialDone = true) }
    fun replayTutorial() = updateProfile { it.copy(tutorialDone = false) }

    // ── Чат с Нутриком ──
    /** Нутрик «печатает». */
    var chatTyping by mutableStateOf(false)
        private set

    /**
     * Сообщение в чат. Команды (покупки, «не люблю», действия) — локально; остальное — онлайн-ИИ, при любой
     * проблеме — офлайн-Нутрик. Идёт в области приложения: ответ допишется, даже если лист чата закрыли.
     */
    fun sendChat(raw: String, onReply: (NutrikReply) -> Unit = {}) {
        val text = raw.trim()
        if (text.isEmpty() || chatTyping) return
        feedback(Haptic.SOFT)
        update { it.copy(chat = it.chat + ChatMessage(text = text, fromUser = true)) }
        chatTyping = true
        val started = now()
        scope.launch {
            try {
                val ai = if (NutrikBrain.isLocalCommand(text, db)) null else NutrikAI.ask(this@AppStore)
                val wait = 550 + (0..400).random() - (now() - started)
                if (wait > 0) delay(wait)
                val reply = ai ?: NutrikBrain.reply(text, this@AppStore)
                chatTyping = false
                onReply(reply)
                update { it.copy(chat = (it.chat + ChatMessage(text = reply.text, fromUser = false, recipe = reply.recipe, ai = if (ai != null) true else null)).takeLast(CHAT_LIMIT)) }
                feedback(Haptic.LIGHT)
                checkMedals()
            } finally {
                chatTyping = false
            }
        }
    }

    fun clearChat() = update { it.copy(chat = emptyList()) }

    // ── Задания и достижения ──
    fun act(kind: String, n: Int = 1) = update { it.copy(acts = (it.acts + ActEvent(kind, n)).takeLast(300)) }
    val challenges get() = Challenges(data)

    private fun checkQuests() {
        if (demoMode) return
        val w = challenges
        val finished = w.items.filter { it.done && w.key(it) !in data.questsDone }
        if (finished.isNotEmpty()) update { d -> d.copy(questsDone = d.questsDone + finished.map { w.key(it) }) }
        if (w.allDone && w.allKey !in data.questsDone) {
            update { it.copy(questsDone = it.questsDone + w.allKey) }
            react(NutrikReaction.Kind.CHEER, L("🏆 All 3 challenges of the week done! +{0} XP", Challenges.XP_PER_QUEST * 3 + Challenges.XP_BONUS_ALL), "🏆")
        } else finished.lastOrNull()?.let { react(NutrikReaction.Kind.CHEER, L("🎯 Challenge done: {0} · +{1} XP", it.title, Challenges.XP_PER_QUEST), it.emoji) }
    }

    private fun done(id: String): Boolean {
        val s = data.stats
        return when (id) {
            "first" -> s.consumed >= 1 || s.cooked >= 1
            "rescue" -> s.rescued >= 3
            "chef" -> s.cooked >= 3
            "fridge" -> unitCount >= 10
            "streak" -> streakDays >= 7
            "shop" -> s.bought >= 1
            "weight" -> data.weights.size >= 3
            "freezer" -> s.frozen >= 3
            "share" -> s.shared >= 1
            "cleanfridge" -> unitCount >= 5 && expired.isEmpty()
            "chatty" -> data.chat.count { it.fromUser } >= 5
            "leftovers" -> s.leftoversSaved >= 3
            "champion" -> data.questsDone.any { it.endsWith(":all") }
            else -> co2 >= 2
        }
    }

    fun checkMedals() {
        checkQuests()
        for (m in Medal.all) if (m.id !in data.unlocked && done(m.id)) {
            update { it.copy(unlocked = it.unlocked + m.id) }
            if (!demoMode) {
                newMedal = m
                feedback(Haptic.SUCCESS)
            }
        }
    }

    companion object {
        const val LEFTOVER_DAYS = 3
        const val PLAN_WINDOW = 4
        const val CHAT_LIMIT = 80

        fun joinedDate(d: AppData): Long = d.profile.joined
            ?: (d.weights.map { it.date } + d.log.map { it.date } + d.events.map { it.date } + d.pantry.map { it.added } + d.stats.streakStart).minOrNull()
            ?: now()

        /** Та же партия (продукт, место, срок ±1 день) → +n; иначе новая партия в той же строке. */
        fun addToPantry(pantry: List<PantryItem>, f: Food, t: Long, exp: Long, place: StorageKind, n: Int): List<PantryItem> {
            val i = pantry.indexOfFirst { it.name == f.name && !it.leftover && it.opened == null && it.storage == place && abs(daysBetween(it.expiry, exp)) <= 1 }
            if (i >= 0) return pantry.mapIndexed { j, p -> if (j == i) p.copy(qty = p.qty + n) else p }
            val pack = pantry.lastOrNull { it.name == f.name && !it.leftover }?.pack
            return pantry + PantryItem(name = f.name, emoji = f.emoji, category = f.category, kcal = f.kcal, added = t, expiry = exp, storage = place, qty = n, pack = pack)
        }

        /** Объединяет партии одного продукта в одном месте с одинаковым сроком (±1 день) — ничего не теряя. */
        fun normalized(items: List<PantryItem>): List<PantryItem> {
            val out = mutableListOf<PantryItem>()
            for (p in items) {
                val i = out.indexOfFirst { it.groupKey == p.groupKey && abs(daysBetween(it.expiry, p.expiry)) <= 1 }
                if (i >= 0) {
                    val o = out[i]
                    out[i] = o.copy(qty = o.qty + p.qty, expiry = min(o.expiry, p.expiry), added = min(o.added, p.added))
                } else out.add(p)
            }
            return out
        }
    }
}
