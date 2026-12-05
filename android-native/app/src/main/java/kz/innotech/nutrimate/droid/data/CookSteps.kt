package kz.innotech.nutrimate.droid.data

/** Разбор шагов рецепта для режима готовки (расширения Recipe из CookModeView.swift). */
object CookSteps {
    private val durationRe = Regex(
        """(\d+(?:[.,]\d+)?)(?:\s*(?:–|-|to)\s*\d+(?:[.,]\d+)?)?\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?|h)\b""",
        RegexOption.IGNORE_CASE,
    )

    /** Таймеры из английского текста шага: «cook 8–10 minutes» → 8 мин, «1 hour» → 60 мин, «30 seconds» → 30 с. */
    fun durations(step: String): List<Int> {
        val out = mutableListOf<Int>()
        for (m in durationRe.findAll(step)) {
            val num = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
            val unit = m.groupValues[2].lowercase()
            val secs = (if (unit.startsWith("s")) num else if (unit.startsWith("h")) num * 3600 else num * 60).toInt()
            if (secs in 10..6 * 3600 && secs !in out) out.add(secs)
        }
        return out.take(3)
    }

    private val stop = setOf(
        "fresh", "green", "white", "black", "red", "yellow", "sauce", "powder", "dried", "whole", "sweet",
        "baby", "leaves", "seeds", "juice", "with", "plain", "greek", "light", "dark", "frozen", "canned",
        "ground", "smoked", "sliced", "stale", "cooked", "boiled", "raw", "mixed", "small", "large",
    )
    private val notLetter = Regex("[^\\p{L}]+")

    /** Ингредиенты, которые упоминаются в шаге (по английскому тексту: «the eggs» → Eggs). */
    fun ingredients(r: Recipe, step: Int): List<Ing> {
        val text = r.steps.getOrNull(step) ?: return emptyList()
        val words = text.lowercase().split(notLetter).filter { it.isNotEmpty() }
        return r.ingredients.filter { ing ->
            ing.name.lowercase().split(notLetter).filter { it.isNotEmpty() }.any { part ->
                var w = part
                if (w in stop) return@any false
                if (w.endsWith("oes") && w.length > 5) w = w.dropLast(2)
                else if (w.endsWith("s") && w.length > 3) w = w.dropLast(1)
                if (w.length < 3) return@any false
                val stem = w.take(6)
                words.any { it.startsWith(stem) }
            }
        }
    }

    fun clock(s: Int): String =
        if (s >= 3600) "%d:%02d:%02d".format(java.util.Locale.US, s / 3600, s / 60 % 60, s % 60)
        else "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
}
