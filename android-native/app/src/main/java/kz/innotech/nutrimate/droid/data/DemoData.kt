package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L

/** Те же демо-данные, что UIShot.demoData() в iOS — чтобы снимки «iOS | Android» сравнивались один к одному. */
object DemoData {
    data class Options(
        val onboarding: Boolean = false,
        val tutorial: Boolean = false,
        val lang: AppLang = AppLang.EN,
        val dark: Boolean = false,
        val empty: Boolean = false,
        val notifyAsk: Boolean = false,
    )

    fun make(o: Options): AppData {
        AppLang.current = o.lang
        val t = now()
        fun day(n: Int) = addDays(t, n)
        val profile = Profile(
            registered = !o.onboarding, tutorialDone = !o.tutorial, name = "Alex", isMan = true, age = 19, height = 176.0, weight = 52.0, activity = 1,
            joined = day(-34),
        )
        var d = AppData(profile = profile, language = o.lang, appearance = if (o.dark) AppAppearance.DARK else AppAppearance.LIGHT, notifyAsked = !o.notifyAsk)
        if (o.onboarding) return d
        val db = FoodDB.shared
        val items = listOf<Triple<String, Int, StorageKind?>>(
            Triple("Banana", 0, null), Triple("Milk", 1, null), Triple("Spinach", -1, null), Triple("Tomato", 2, null), Triple("Chicken Breast", 1, null),
            Triple("Eggs", 12, null), Triple("Cheddar Cheese", 9, null), Triple("Kefir", 3, null), Triple("Apple", 10, null), Triple("Carrot", 14, null),
            Triple("Potato", 20, null), Triple("Onion", 25, null), Triple("Rice", 300, null), Triple("Butter", 18, null), Triple("White Bread", 2, null),
            Triple("Strawberry", 1, null), Triple("Pelmeni", 120, StorageKind.FREEZER), Triple("Kurt", 60, null),
        )
        val pantry = mutableListOf<PantryItem>()
        for ((n, left, place) in items) {
            val f = db.byName[n] ?: continue
            val qty = when (n) { "Eggs" -> 10; "Banana" -> 3; "Apple" -> 4; else -> 1 }
            pantry.add(PantryItem(name = f.name, emoji = f.emoji, category = f.category, kcal = f.kcal, added = day(-maxOf(1, f.shelf - left)), expiry = day(left), storage = place ?: FoodDB.defaultStorage(f), qty = qty))
        }
        db.byName["Milk"]?.let { m -> pantry.add(PantryItem(name = m.name, emoji = m.emoji, category = m.category, kcal = m.kcal, added = t, expiry = day(7), storage = StorageKind.FRIDGE, qty = 2)) }
        db.byName["Tomato Paste"]?.let { m -> pantry.add(PantryItem(name = m.name, emoji = m.emoji, category = m.category, kcal = m.kcal, added = day(-2), expiry = day(5), storage = StorageKind.FRIDGE, opened = day(-2))) }
        var stats = Stats()
        db.recipeByName["Chicken Curry"]?.let { r ->
            pantry.add(PantryItem(name = r.name, emoji = r.emoji, category = "Ready Meals", kcal = r.kcalPer100, added = day(-1), expiry = day(2), storage = StorageKind.FRIDGE, qty = 2, leftover = true))
            stats = stats.copy(leftoversSaved = 2)
        }
        val log = mutableListOf(
            LogEntry(emoji = "🥣", name = "Oatmeal · 250 g", kcal = 220, date = t - 5 * 3_600_000L),
            LogEntry(emoji = "🍌", name = "Banana · 120 g", kcal = 107, date = t - 4 * 3_600_000L),
            LogEntry(emoji = "🍗", name = "Chicken Breast · 200 g", kcal = 330, date = t - 2 * 3_600_000L),
        )
        for (back in 1..13) log.add(LogEntry(emoji = "🍽️", name = "Meals", kcal = if (back < 7) 1500 + back * 90 else 1350 + back * 40, date = day(-back)))
        log.add(LogEntry(emoji = "🍌", name = "Banana · 120 g", kcal = 107, date = day(-1)))
        log.add(LogEntry(emoji = "🥚", name = "Eggs · 100 g", kcal = 155, date = day(-2)))
        log.add(LogEntry(emoji = "🍌", name = "Banana · 120 g", kcal = 107, date = day(-3)))
        log.add(LogEntry(emoji = "🍗", name = "Chicken Breast · 150 g", kcal = 248, date = day(-4)))
        d = d.copy(
            pantry = pantry, log = log,
            weights = listOf(WeightEntry(date = day(-28), kg = 51.2), WeightEntry(date = day(-21), kg = 51.5), WeightEntry(date = day(-14), kg = 51.6), WeightEntry(date = day(-7), kg = 51.9), WeightEntry(date = t, kg = 52.0)),
        )
        if (o.empty) return d.copy(pantry = emptyList())
        val memory = mutableListOf<MemoryEvent>()
        for ((n, q) in listOf("Eggs" to 10, "Milk" to 2, "Banana" to 4, "Greek Yogurt" to 2, "Oats" to 1, "Chicken Breast" to 1, "Tomato" to 4))
            for (back in listOf(3, 10, 17)) memory.add(MemoryEvent("add", n, q, StorageKind.FRIDGE, day(-back)))
        memory.add(MemoryEvent("cook", "Classic Omelette", date = day(-2)))
        val events = (0 until 30).map { back ->
            val kind = if (back % 9 == 4) EcoKind.WASTED else if (back % 3 == 0) EcoKind.RESCUED else if (back % 4 == 1) EcoKind.FROZEN else EcoKind.EATEN
            EcoEvent(kind, 2.0, day(-back))
        }
        return d.copy(
            memory = memory,
            shopping = listOf("Milk", "Yogurt", "Lettuce", "Oats", "Peanut Butter", "Bananas from the market"),
            stats = stats.copy(consumed = 24, rescued = 9, wasted = 2, cooked = 4, frozen = 3, shared = 1, bought = 2, rescuedMoney = 21.5, wastedMoney = 4.0, streakStart = day(-5)),
            events = events,
            acts = listOf(ActEvent("cook", 1, day(-1)), ActEvent("leftover", 2, day(-1)), ActEvent("buy", 1, day(0))),
            questsDone = listOf("2026-44:rescue", "2026-44:freeze", "2026-44:zeroWaste", "2026-44:all", "2026-45:share"),
            wasteLog = listOf(WasteEntry("Lettuce", "Vegetables", WasteReason.FORGOT, 1.2, day(-9)), WasteEntry("Yogurt", "Dairy", WasteReason.EXPIRED, 2.0, day(-18))),
            unlocked = listOf("first", "rescue", "chef", "fridge", "freezer", "share", "shop"),
            chat = listOf(
                ChatMessage(text = L("What can I cook?"), fromUser = true),
                ChatMessage(text = L("🍳 Rescue omelette — 310 kcal per serving, 10 min. ♻️ Zero-waste! You have everything! Say \"another\" for more ideas."), fromUser = false, recipe = db.recipes.firstOrNull()?.name),
                ChatMessage(text = L("My spinach looks sad. Ideas?"), fromUser = true),
                ChatMessage(text = L("Don't bin it yet! 🥬 Wilted spinach is perfect cooked: toss it into an omelette with your eggs and cheddar, or blend it into a smoothie with the banana that needs eating today 🍌"), fromUser = false, ai = true),
            ),
        )
    }
}
