package kz.innotech.nutrimate.droid

import kz.innotech.nutrimate.droid.data.AppData
import kz.innotech.nutrimate.droid.data.EcoEvent
import kz.innotech.nutrimate.droid.data.EcoKind
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Habits
import kz.innotech.nutrimate.droid.data.MemoryEvent
import kz.innotech.nutrimate.droid.data.NotifyKind
import kz.innotech.nutrimate.droid.data.NotifySettings
import kz.innotech.nutrimate.droid.data.PantryItem
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.data.addDays
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** Выбор блюда и повода для уведомлений (как SmartTests.swift). */
class SmartNotifyTest {
    @Before fun setUp() = TestEnv.load()

    private fun at(day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(2026, 11, day, hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    /** Понедельник, 7:00 */
    private val now get() = at(30, 7)

    private fun item(name: String, days: Int): PantryItem {
        val f = FoodDB.shared.byName.getValue(name)
        return PantryItem(name = f.name, emoji = f.emoji, category = f.category, kcal = f.kcal, added = now, expiry = addDays(now, days), storage = StorageKind.FRIDGE)
    }

    private fun omeletteData(): AppData {
        val r = FoodDB.shared.recipeByName.getValue("Classic Omelette")
        return AppData(pantry = r.ingredients.mapIndexed { i, ing -> item(ing.name, if (i == 0) 1 else 30) })
    }

    @Test fun planRespectsLimitQuietHoursAndNamesADish() {
        val plan = SmartNotify.plan(omeletteData(), now)
        assertTrue(plan.isNotEmpty())
        assertTrue(plan.groupBy { it.day }.values.all { it.size <= SmartNotify.PER_DAY })
        val s = NotifySettings()
        for (n in plan) {
            assertFalse(s.isQuiet(SmartNotify.minuteOfDay(n.fire)))
            assertTrue(n.fire > now)
        }
        assertTrue(plan.any { it.kind == NotifyKind.EXPIRING && it.recipe != null })
        assertEquals("неповторимые идентификаторы", plan.size, plan.map { it.id }.toSet().size)
    }

    @Test fun sameDishNotTwoDaysInARow() {
        val byDay = SmartNotify.plan(omeletteData(), now).groupBy { it.day }.mapValues { e -> e.value.mapNotNull { it.recipe }.toSet() }
        val days = byDay.keys.sorted()
        for ((a, b) in days.zip(days.drop(1))) assertTrue(byDay.getValue(a).intersect(byDay.getValue(b)).isEmpty())
    }

    @Test fun silentWithNothingToSayAndSkipToday() {
        assertTrue(SmartNotify.plan(AppData(), now).isEmpty())
        val d = omeletteData().copy(notifySkipDay = SmartNotify.dayKey(now))
        assertFalse(SmartNotify.plan(d, now).any { it.day == d.notifySkipDay })
    }

    @Test fun quietHoursWrapOverMidnight() {
        val s = NotifySettings()
        assertTrue(s.isQuiet(23 * 60))
        assertTrue(s.isQuiet(7 * 60 + 59))
        assertFalse(s.isQuiet(8 * 60))
        assertFalse(s.copy(quietFrom = 600, quietTo = 600).isQuiet(600))
        val allDay = omeletteData().copy(notify = s.copy(quietFrom = 1, quietTo = 0))
        assertTrue(SmartNotify.plan(allDay, now).isEmpty())
    }

    @Test fun weeklyResultOnSundayOnly() {
        val d = AppData(events = listOf(EcoEvent(EcoKind.RESCUED, 3.0, at(27, 12))))
        val weekly = SmartNotify.plan(d, at(28, 12)).filter { it.kind == NotifyKind.WEEKLY }
        assertEquals("29 ноября 2026 — воскресенье", listOf("2026-11-29"), weekly.map { it.day }.distinct())
    }

    @Test fun mealTimeFollowsHabits() {
        val events = (20..25).map { MemoryEvent("eat", "Milk", date = at(it, 20, 7)) }
        assertEquals(20 * 60, Habits(events, now).mealMinutes(17 * 60, 22 * 60))
        assertEquals(null, Habits(events.take(4), now).mealMinutes(17 * 60, 22 * 60))
    }

    @Test fun deliveryRules() {
        val d = AppData(notifications = true)
        val fire = at(30, 13)
        fun ok(data: AppData = d, count: Int = 0, later: Boolean = false, time: Long = fire) =
            SmartNotify.mayDeliver(data, NotifyKind.MEAL, fire, count, later, time)
        assertTrue(ok())
        assertFalse("не больше трёх в день", ok(count = 3))
        assertTrue("повтор по просьбе", ok(count = 3, later = true))
        assertFalse("выключены", ok(d.copy(notifications = false)))
        assertFalse("вид выключен", ok(d.copy(notify = NotifySettings(meals = false))))
        assertFalse("не сегодня", ok(d.copy(notifySkipDay = SmartNotify.dayKey(fire))))
        assertFalse("сильно опоздало", ok(time = at(30, 17)))
        assertFalse("тихие часы", ok(d.copy(notify = NotifySettings(quietFrom = 12 * 60, quietTo = 14 * 60))))
    }

    @Test fun reschedulingKeepsDueWork() {
        val scheduled = mapOf("future" to now + 1000, "due" to now - 1000, "old" to now - SmartNotify.MAX_LATE_MS - 1)
        assertEquals(setOf("future"), SmartNotify.outdated(scheduled, emptySet(), now))
        assertEquals(setOf("due"), SmartNotify.scheduledAfter(scheduled, emptyList(), now).keys)
    }

    @Test fun plannedDishesAreRememberedAndStable() {
        val d = omeletteData()
        val first = SmartNotify.rememberDishes(mapOf("2026-11-01" to listOf("Old")), SmartNotify.plan(d, now), now)
        assertFalse(first.containsKey("2026-11-01"))
        assertEquals(first, SmartNotify.rememberDishes(first, SmartNotify.plan(d.copy(plannedDishes = first), now), now))
        assertEquals(first, Repository.decode(Repository.encode(d.copy(plannedDishes = first))).plannedDishes)
    }

    @Test fun permissionIsAskedAfterFirstProduct() {
        val d = AppData(profile = Profile(registered = true, tutorialDone = true))
        assertFalse(SmartNotify.shouldAsk(d))
        val withFood = d.copy(pantry = listOf(item("Milk", 5)))
        assertTrue(SmartNotify.shouldAsk(withFood))
        assertFalse(SmartNotify.shouldAsk(withFood.copy(notifyAsked = true)))
        assertFalse(SmartNotify.shouldAsk(withFood.copy(notifications = true)))
    }
}
