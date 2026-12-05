package kz.innotech.nutrimate.droid.data

/**
 * План «доедаем всё» (UseUpPlan.swift): что приготовить в ближайшие 3 дня, чтобы не выбросить то, что
 * скоро испортится, а что заморозить или просто съесть. Считается на лету, ничего не хранит.
 */
class UseUpPlan(store: AppStore) {
    /** id: 0 — сегодня, 1 — завтра… */
    data class Day(val id: Int, val recipe: Recipe, val rescues: List<PantryGroup>, val missing: List<String>)

    val atRisk: List<PantryGroup>
    val days: List<Day>
    val freeze: List<PantryGroup>
    val eatAsIs: List<PantryGroup>

    val isEmpty get() = atRisk.isEmpty()
    val allMissing: List<String> get() = days.flatMap { it.missing }.distinct()

    init {
        val risk = store.sortedPantry.filter { it.storage != StorageKind.FREEZER && it.daysLeft >= 0 && it.daysLeft <= WINDOW }
        atRisk = risk
        val left = LinkedHashMap<String, PantryGroup>()
        for (g in risk) if (!g.isLeftover && g.name !in left) left[g.name] = g
        val have = store.pantryNames
        val ranked = store.rankedRecipes()

        // жадно: каждый день — рецепт, который спасает больше всего (и самое срочное), докупать ≤ 2 продуктов
        val picked = mutableListOf<Triple<Recipe, List<PantryGroup>, List<String>>>()
        val used = HashSet<String>()
        var i = 0
        while (i < MAX_DAYS && left.isNotEmpty()) {
            var best: Triple<Recipe, List<PantryGroup>, List<String>>? = null
            var bestScore = Int.MIN_VALUE
            for (r in ranked) {
                if (r.name in used) continue
                val saves = r.ingredients.mapNotNull { left[it.name] }
                if (saves.isEmpty()) continue
                val miss = r.missing(have)
                if (miss.size > 2) continue
                val score = saves.sumOf { (WINDOW + 2 - it.daysLeft) * 10 } - miss.size * 12
                if (score > bestScore) { bestScore = score; best = Triple(r, saves, miss) }
            }
            val b = best ?: break
            used.add(b.first.name)
            for (s in b.second) left.remove(s.name)
            picked.add(Triple(b.first, b.second.sortedBy { it.daysLeft }, b.third))
            i++
        }
        // самое срочное — раньше
        days = picked.sortedBy { it.second.firstOrNull()?.daysLeft ?: 99 }
            .mapIndexed { n, p -> Day(n, p.first, p.second, p.third) }

        // что не вошло в рецепты: можно заморозить → в морозилку, иначе — съесть как есть (остатки — тоже)
        val rest = risk.filter { it.isLeftover || left[it.name] != null }
        freeze = rest.filter { !it.isLeftover && FoodDB.canFreeze(it.first.food) && it.daysLeft <= 2 }
        val frozen = freeze.map { it.id }.toSet()
        eatAsIs = rest.filter { it.id !in frozen }
    }

    companion object {
        /** Окно «скоро испортится» (дней) */
        const val WINDOW = 4
        const val MAX_DAYS = 3
    }
}
