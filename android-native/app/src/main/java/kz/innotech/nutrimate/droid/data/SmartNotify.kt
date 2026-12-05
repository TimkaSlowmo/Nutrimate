package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.l10n.N
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/*
 * Умные уведомления (SmartNotify.swift). Здесь только расчёт «что и когда» — без системных вызовов,
 * поэтому его проверяют юнит-тесты. Отправкой занимается пакет notify.
 */

enum class NotifyKind { EXPIRING, MEAL, SHOPPING, WEEKLY }

data class PlannedNotification(
    val id: String,
    val day: String,
    val fire: Long,
    val kind: NotifyKind,
    val title: String,
    val body: String,
    val recipe: String? = null,
    val shopping: List<String> = emptyList(),
)

/** Планировщик системы: настоящий — в notify, в тестах и режиме снимков его нет. */
interface ReminderGateway {
    /** Планирует заново и возвращает, что запланировано. */
    fun reschedule(data: AppData): List<PlannedNotification>
    fun clear()
}

object SmartNotify {
    const val PER_DAY = 3
    const val HORIZON = 4
    /** Система может задержать задачу; позже этого срока повод уже неактуален. */
    const val MAX_LATE_MS = 3 * 3_600_000L

    fun dayKey(t: Long): String = localDate(t).toString()

    fun minuteOfDay(t: Long): Int {
        val time = Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault())
        return time.hour * 60 + time.minute
    }

    private fun millis(day: LocalDate, minute: Int): Long =
        day.atTime(minute / 60, minute % 60).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private class Ranked(val rank: Int, val n: PlannedNotification)

    /** Все уведомления на ближайшие дни. Уже прошедшие сегодняшние тоже считаются (в лимит), но не возвращаются. */
    fun plan(data: AppData, now: Long = now(), recipes: List<Recipe> = FoodDB.shared.recipes): List<PlannedNotification> {
        val today = localDate(now)
        val st = data.notify
        val habits = Habits(data.memory, now)
        var previous: Set<String> = data.plannedDishes[today.minusDays(1).toString()].orEmpty().toSet()
        val out = mutableListOf<PlannedNotification>()
        var shoppingPlanned = false

        for (offset in 0 until HORIZON) {
            val day = today.plusDays(offset.toLong())
            val tomorrow = day.plusDays(1)
            val key = day.toString()
            // что к этому дню ещё не испортилось
            val alive = data.pantry.filter { it.storage == StorageKind.FREEZER || !localDate(it.expiry).isBefore(day) }
            val have = alive.map { it.name }.toSet()
            val risk = alive.filter { it.storage != StorageKind.FREEZER }
            val todayItems = risk.filter { localDate(it.expiry) == day }
            val tomorrowItems = risk.filter { localDate(it.expiry) == tomorrow }
            val used = HashSet<String>()
            val items = mutableListOf<Ranked>()

            fun dish(rescuing: List<PantryItem>, breakfast: Boolean): Recipe? {
                val r = bestDish(recipes, have, rescuing.map { it.name }.toSet(), previous + used, data.dislikes, habits.cookedBonus(), breakfast)
                if (r != null) used.add(r.name)
                return r
            }
            fun add(rank: Int, minute: Int, kind: NotifyKind, tag: String, title: String, body: String, recipe: String? = null, shopping: List<String> = emptyList()) {
                if (minute !in 0 until 24 * 60 || st.isQuiet(minute)) return
                items.add(Ranked(rank, PlannedNotification("nutrimate.smart.$key.$tag", key, millis(day, minute), kind, title, body, recipe, shopping)))
            }

            // 1) портится сегодня — утром, портится завтра — вечером накануне
            if (st.expiring) {
                if (todayItems.isNotEmpty()) {
                    val minute = max(9 * 60, if (st.isQuiet(9 * 60)) st.quietTo else 9 * 60)
                    val (t, b, r) = expiringText(todayItems, false, dish(todayItems, true))
                    add(0, minute, NotifyKind.EXPIRING, "today", t, b, r)
                }
                if (tomorrowItems.isNotEmpty()) {
                    val minute = min(17 * 60 + 30, st.dinner - 60)
                    val (t, b, r) = expiringText(tomorrowItems, true, dish(tomorrowItems, false))
                    add(1, minute, NotifyKind.EXPIRING, "tomorrow", t, b, r)
                }
            }
            // 2) время еды — только если есть из чего готовить
            if (st.meals) {
                class Meal(val tag: String, val heading: String, val minute: Int, val rank: Int)
                val meals = listOf(
                    Meal("dinner", LK("Dinner idea"), if (st.mealsCustom) st.dinner else habits.mealMinutes(17 * 60, 22 * 60) ?: st.dinner, 2),
                    Meal("lunch", LK("Lunch idea"), if (st.mealsCustom) st.lunch else habits.mealMinutes(11 * 60, 16 * 60) ?: st.lunch, 3),
                    Meal("breakfast", LK("Breakfast idea"), if (st.mealsCustom) st.breakfast else habits.mealMinutes(6 * 60, 11 * 60) ?: st.breakfast, 5),
                )
                for (m in meals) {
                    if (m.minute !in 0 until 24 * 60 || st.isQuiet(m.minute)) continue
                    // рядом уже есть напоминание о продуктах — второе за час не нужно
                    val fire = millis(day, m.minute)
                    if (items.any { abs(it.n.fire - fire) < 100 * 60_000L } || items.size >= PER_DAY) continue
                    val r = dish(todayItems + tomorrowItems, m.tag == "breakfast") ?: continue
                    add(m.rank, m.minute, NotifyKind.MEAL, m.tag, "${r.emoji} ${L(m.heading)}: ${N(r.name)}",
                        L("{0} — everything is at home. Cook it?", r.time), r.name)
                }
            }
            // 3) пора докупить — не чаще одного раза за весь план
            if (st.shopping && !shoppingPlanned && offset <= 1) {
                val missing = habits.shoppingSuggestions(have, data.shopping, 3)
                if ((risk.size < 3 || missing.size >= 2) && missing.isNotEmpty()) {
                    val before = items.size
                    add(4, 17 * 60, NotifyKind.SHOPPING, "shop", L("🛒 Time to restock"),
                        L("You usually buy: {0}. Add to the list?", missing.joinToString(", ") { N(it) }), shopping = missing)
                    shoppingPlanned = items.size > before
                }
            }
            // 4) итог недели — воскресенье вечером, только если есть чем гордиться
            if (st.weekly && day.dayOfWeek == DayOfWeek.SUNDAY) {
                val since = day.minusDays(6)
                val saved = data.events.filter { it.kind == EcoKind.RESCUED && !localDate(it.date).isBefore(since) }
                if (saved.isNotEmpty()) {
                    add(2, 18 * 60 + 15, NotifyKind.WEEKLY, "week", L("🌱 Your week"),
                        L("You rescued {0} and saved about {1}. Nice work!", Lp(saved.size, "product|products"), Money(saved.sumOf { it.money })))
                }
            }

            val chosen = items.sortedBy { it.rank }.take(PER_DAY).map { it.n }.sortedBy { it.fire }
            previous = chosen.mapNotNull { it.recipe }.toSet()
            if (key != data.notifySkipDay) out.addAll(chosen.filter { it.fire > now })
        }
        return out
    }

    /** Блюдо, которое можно приготовить прямо сейчас: всё есть дома, лучше то, что спасает скоропорт. */
    fun bestDish(
        recipes: List<Recipe>, have: Set<String>, rescue: Set<String>, avoid: Set<String>,
        dislikes: List<String>, cooked: Map<String, Int>, breakfast: Boolean,
    ): Recipe? {
        val morning = setOf("Eggs", "Oats", "Yogurt", "White Bread", "Banana", "Milk")
        var best: Recipe? = null
        var bestScore = 0
        for (r in recipes) {
            if (r.name in avoid || r.missing(have).isNotEmpty()) continue
            if (r.ingredients.any { i -> dislikes.any { i.name.lowercase().contains(it) } }) continue
            var score = r.ingredients.count { it.name in rescue } * 100 + (cooked[r.name] ?: 0) + r.ingredients.size
            if (breakfast) score += r.ingredients.count { it.name in morning } * 15
            if (best == null || score > bestScore) { best = r; bestScore = score }
        }
        return best
    }

    private fun expiringText(items: List<PantryItem>, tomorrow: Boolean, dish: Recipe?): Triple<String, String, String?> {
        val what = list(items)
        val title = if (tomorrow) L("Expires tomorrow: {0}", what) else L("Eat today: {0}", what)
        // блюдо называем, только если оно действительно спасает эти продукты
        if (dish != null && dish.ingredients.any { i -> items.any { it.name == i.name } }) {
            return Triple(title, L("{0} {1}, {2} — Nutrik says: shall we cook it?", dish.emoji, N(dish.name), dish.time), dish.name)
        }
        val body = if (tomorrow) L("Plan it for dinner or freeze it tonight ❄️ — Nutrik") else L("A quick snack saves it — or freeze it ❄️ — Nutrik")
        return Triple(title, body, null)
    }

    private fun list(items: List<PantryItem>): String {
        val names = items.map { "${it.emoji} ${N(it.name)}" }.distinct()
        return if (names.size <= 2) names.joinToString(", ") else names.take(2).joinToString(", ") + " +${names.size - 2}"
    }

    /** Какие блюда предложены по дням (чтобы не повторять два дня подряд). Старше вчерашнего забываем. */
    fun rememberDishes(old: Map<String, List<String>>, plan: List<PlannedNotification>, now: Long = now()): Map<String, List<String>> {
        val today = dayKey(now)
        val yesterday = localDate(now).minusDays(1).toString()
        val dishes = LinkedHashMap(old.filterKeys { it >= yesterday })
        for ((day, list) in plan.filter { it.recipe != null }.groupBy { it.day }) {
            val names = list.mapNotNull { it.recipe }
            // сегодняшние уже показанные блюда не теряем
            dishes[day] = if (day == today) (dishes[day].orEmpty() + names).distinct().sorted() else names.sorted()
        }
        return dishes
    }

    /** Спокойное предложение включить уведомления — после первого добавленного продукта, а не на старте. */
    fun shouldAsk(d: AppData): Boolean = !d.notifyAsked && !d.notifications && d.pantry.isNotEmpty() && d.profile.tutorialDone

    /**
     * Последняя проверка в момент показа: Android может задержать задачу, а данные — измениться.
     * `later` — повтор «через час», который человек попросил сам: в дневной лимит он не входит.
     */
    fun mayDeliver(data: AppData, kind: NotifyKind, fire: Long, deliveredToday: Int, later: Boolean, now: Long = now()): Boolean {
        val st = data.notify
        val enabled = when (kind) {
            NotifyKind.EXPIRING -> st.expiring
            NotifyKind.MEAL -> st.meals
            NotifyKind.SHOPPING -> st.shopping
            NotifyKind.WEEKLY -> st.weekly
        }
        return data.notifications && enabled && data.notifySkipDay != dayKey(now) && !st.isQuiet(minuteOfDay(now)) &&
            now - fire <= MAX_LATE_MS && dayKey(fire) == dayKey(now) && (later || deliveredToday < PER_DAY)
    }

    /** Задачи прошлого плана, которые надо отменить. Наступившие, но задержанные системой, не трогаем. */
    fun outdated(scheduled: Map<String, Long>, planned: Set<String>, now: Long = now()): Set<String> =
        scheduled.filter { it.key !in planned && it.value > now }.keys

    /** Что считать запланированным после перепланирования: новый план плюс ещё ждущие своей очереди задержанные. */
    fun scheduledAfter(scheduled: Map<String, Long>, plan: List<PlannedNotification>, now: Long = now()): Map<String, Long> =
        scheduled.filter { it.value <= now && now - it.value <= MAX_LATE_MS } + plan.associate { it.id to it.fire }
}
