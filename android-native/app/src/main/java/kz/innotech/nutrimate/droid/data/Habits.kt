package kz.innotech.nutrimate.droid.data

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/* Личная память (Habits.swift): приложение подстраивается под человека. Всё только на телефоне. */

data class MemorySummary(val name: String, val added: Int = 0, val eaten: Int = 0, val wasted: Int = 0, val cooked: Int = 0, val last: Long = 0) {
    val total get() = added + eaten + wasted + cooked
}

class Habits(private val events: List<MemoryEvent>, private val now: Long = now()) {
    private fun weight(e: MemoryEvent): Double {
        val days = max(0.0, (now - e.date) / DAY_MS.toDouble())
        return 0.5.pow(days / 30)
    }

    fun scores(): Map<String, Double> {
        val out = HashMap<String, Double>()
        for (e in events) if (e.kind == "add" || e.kind == "eat") out[e.name] = (out[e.name] ?: 0.0) + weight(e) * (if (e.kind == "add") 1.0 else 0.7)
        return out
    }

    fun frequent(count: Int): List<String> =
        scores().entries.sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key }).take(count).map { it.key }

    /** Обычное количество: медиана последних пяти добавлений. */
    fun usualQty(name: String): Int? {
        val q = events.filter { it.kind == "add" && it.name == name }.takeLast(5).map { it.qty }.sorted()
        return if (q.isEmpty()) null else q[q.size / 2]
    }

    fun usualStorage(name: String): StorageKind? =
        events.filter { it.kind == "add" && it.name == name }.takeLast(5).mapNotNull { it.storage }
            .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key

    /** Обычное время приёма пищи (минуты от полуночи) по записям «съел»; null — пока мало данных. */
    fun mealMinutes(from: Int, to: Int): Int? {
        val times = events.filter { it.kind == "eat" || it.kind == "cook" }
            .map { SmartNotify.minuteOfDay(it.date) }
            .filter { it >= from && it < to }.sorted()
        if (times.size < 5) return null
        return times[times.size / 2] / 15 * 15
    }

    /** Прибавка к рейтингу рецепта: уже готовил — выше. */
    fun cookedBonus(): Map<String, Int> =
        events.filter { it.kind == "cook" }.groupingBy { it.name }.eachCount().mapValues { min(3, it.value) * 8 }

    fun shoppingSuggestions(atHome: Set<String>, inList: List<String>, count: Int = 8): List<String> {
        val times = events.filter { it.kind == "add" }.groupingBy { it.name }.eachCount()
        return frequent(60).filter { (times[it] ?: 0) >= 2 && it !in atHome && it !in inList }.take(count)
    }

    fun summaries(): List<MemorySummary> {
        val map = LinkedHashMap<String, MemorySummary>()
        for (e in events) {
            var s = map[e.name] ?: MemorySummary(e.name)
            s = when (e.kind) {
                "add" -> s.copy(added = s.added + 1)
                "eat" -> s.copy(eaten = s.eaten + 1)
                "waste" -> s.copy(wasted = s.wasted + 1)
                else -> s.copy(cooked = s.cooked + 1)
            }
            map[e.name] = s.copy(last = max(s.last, e.date))
        }
        return map.values.sortedWith(compareByDescending<MemorySummary> { it.total }.thenByDescending { it.last })
    }

    companion object { const val LIMIT = 800 }
}
