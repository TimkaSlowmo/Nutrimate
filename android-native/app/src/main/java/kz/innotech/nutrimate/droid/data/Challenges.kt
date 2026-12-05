package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import kotlin.math.max
import kotlin.math.min

/* Недельные задания (Challenges.swift): три задания на неделю (пн–вс), меняются каждую неделю. */

data class Challenge(val kind: Kind, val target: Int, val progress: Int, val missed: Boolean = false) {
    enum class Kind(val raw: String) {
        RESCUE("rescue"), COOK("cook"), EAT_UP("eatUp"), FREEZE("freeze"), BUY_LIST("buyList"), LEFTOVERS("leftovers"), SHARE("share"), ZERO_WASTE("zeroWaste")
    }

    val id get() = kind.raw
    val done get() = progress >= target
    val fraction get() = min(1.0, progress.toDouble() / max(1, target))
    val emoji
        get() = when (kind) {
            Kind.RESCUE -> "🦸"; Kind.COOK -> "👩‍🍳"; Kind.EAT_UP -> "🍎"; Kind.FREEZE -> "❄️"
            Kind.BUY_LIST -> "🛒"; Kind.LEFTOVERS -> "🥡"; Kind.SHARE -> "🤝"; Kind.ZERO_WASTE -> "🌱"
        }
    val title: String
        get() = when (kind) {
            Kind.RESCUE -> L("Rescue {0} that are about to expire", Lp(target, "product|products"))
            Kind.COOK -> L("Cook {0} from your fridge", Lp(target, "recipe|recipes"))
            Kind.EAT_UP -> L("Eat {0} from your fridge", Lp(target, "product|products"))
            Kind.FREEZE -> L("Freeze {0} before they spoil", Lp(target, "product|products"))
            Kind.BUY_LIST -> L("Buy {0} from your shopping list", Lp(target, "item|items"))
            Kind.LEFTOVERS -> L("Save {0} of leftovers for later", Lp(target, "portion|portions"))
            Kind.SHARE -> L("Share food with someone instead of binning it")
            Kind.ZERO_WASTE -> L("{0} without throwing food away", Lp(target, "day|days"))
        }
    val hint: String
        get() = when (kind) {
            Kind.RESCUE -> L("Eat or cook something from “Use these first” on Home — items with 0–2 days left count.")
            Kind.COOK -> L("Open Recipes → “Cook now” and tap “I cooked it!” in a recipe.")
            Kind.EAT_UP -> L("Tap a product in your fridge → “Ate it”.")
            Kind.FREEZE -> L("Bread, meat, berries and bananas freeze well — product card → “Freeze”.")
            Kind.BUY_LIST -> L("Tick items in the shopping list when you buy them, or scan your receipt.")
            Kind.LEFTOVERS -> L("Cooked too much? Keep the leftovers in the fridge when you tap “I cooked it!”.")
            Kind.SHARE -> L("Product card → “Share” — a neighbour, friend or food-sharing fridge.")
            Kind.ZERO_WASTE -> L("Every day without “Throw away” counts. Check “Use these first” each morning.")
        }
}

class Challenges(data: AppData, now: Long = now()) {
    val weekStart: LocalDate
    val weekNumber: Int
    val year: Int
    val items: List<Challenge>

    init {
        val today = localDate(now)
        weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
        weekNumber = today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
        year = today.get(IsoFields.WEEK_BASED_YEAR)
        val start = weekStart.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val ev = data.events.filter { it.date in start..now }
        val acts = data.acts.filter { it.date in start..now }
        fun events(vararg k: EcoKind) = ev.count { it.kind in k }
        fun actCount(k: String) = acts.filter { it.kind == k }.sumOf { it.n }
        val elapsed = ChronoUnit.DAYS.between(weekStart, today).toInt() + 1
        val wasteDays = ev.filter { it.kind == EcoKind.WASTED }.map { localDate(it.date) }.toSet().size
        val clean = max(0, elapsed - wasteDays)
        fun make(k: Challenge.Kind) = when (k) {
            Challenge.Kind.RESCUE -> Challenge(k, 3, events(EcoKind.RESCUED))
            Challenge.Kind.COOK -> Challenge(k, 2, actCount("cook"))
            Challenge.Kind.EAT_UP -> Challenge(k, 6, events(EcoKind.EATEN, EcoKind.RESCUED))
            Challenge.Kind.FREEZE -> Challenge(k, 2, events(EcoKind.FROZEN))
            Challenge.Kind.BUY_LIST -> Challenge(k, 3, actCount("buy"))
            Challenge.Kind.LEFTOVERS -> Challenge(k, 2, actCount("leftover"))
            Challenge.Kind.SHARE -> Challenge(k, 1, events(EcoKind.SHARED))
            Challenge.Kind.ZERO_WASTE -> Challenge(k, 5, clean, missed = 7 - wasteDays < 5)
        }
        val a = listOf(Challenge.Kind.RESCUE, Challenge.Kind.COOK, Challenge.Kind.EAT_UP)
        val b = listOf(Challenge.Kind.FREEZE, Challenge.Kind.BUY_LIST, Challenge.Kind.LEFTOVERS, Challenge.Kind.SHARE)
        items = listOf(make(a[weekNumber % a.size]), make(b[weekNumber % b.size]), make(Challenge.Kind.ZERO_WASTE))
    }

    val doneCount get() = items.count { it.done }
    val allDone get() = doneCount == items.size
    val weekKey get() = "$year-$weekNumber"
    fun key(c: Challenge) = "$weekKey:${c.kind.raw}"
    val allKey get() = "$weekKey:all"
    val daysLeft get() = max(1, ChronoUnit.DAYS.between(LocalDate.now(), weekStart.plusDays(7)).toInt())

    companion object {
        const val XP_PER_QUEST = 40
        const val XP_BONUS_ALL = 60
        fun xp(done: List<String>) = done.sumOf { if (it.endsWith(":all")) XP_BONUS_ALL else XP_PER_QUEST }
        fun history(done: List<String>) = done.count { !it.endsWith(":all") } to done.count { it.endsWith(":all") }
    }
}
