package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L10n
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** «AI-чат» Нутрика (NutrikBrain.swift): работает без интернета и ключей — правила + данные холодильника. */
object NutrikBrain {
    /** Подсказки в чате (ключи переводов; показывать и отправлять через перевод — Нутрик понимает все три языка). */
    val suggestions = listOf(
        LK("What can I cook?"), LK("Plan my next 3 days"), LK("My weekly challenges"), LK("What expires soon?"), LK("What's in my fridge?"), LK("How to store tomatoes?"),
        LK("Add 2 eggs to fridge"), LK("Can I freeze bread?"), LK("Calories today"), LK("My eco impact"), LK("Add milk to shopping list"),
        LK("I don't like onion"), LK("Tell me a joke"),
    )

    private val jokes = listOf(
        LK("Why did the tomato blush? It saw the salad dressing! 🍅"),
        LK("I tried to run to the fridge, but my legs are only 2 cm long. I'm still on my way. 🐾"),
        LK("What do you call cheese that isn't yours? Nacho cheese! 🧀"),
        LK("Bread told me a secret. I can't share it — it's a little crumby. 🍞"),
        LK("Kurt is my favourite snack: it lasts for months, just like my naps. 😴"),
        LK("Why don't eggs tell jokes? They'd crack each other up! 🥚"),
    )

    private val dislikePattern = Regex("""(don't like|dont like|do not like|hate|allergic to|не люблю|без)\s+([^\s,.!?]+)""")
    private val likeAgainPattern = Regex("""(i (like|love) ([^\s,.!?]+) again|снова люблю|опять люблю|қайта ұнайды)""")
    private val helloPattern = Regex("""\b(hi|hello|hey|yo|hiya|sup)\b""")
    private val ecoPattern = Regex("""\beco\b""")

    /** Команды, которые меняют данные или читают список покупок, — всегда локально (не тратят лимит ИИ). */
    fun isLocalCommand(message: String, db: FoodDB = FoodDB.shared): Boolean {
        val t = message.lowercase()
        if (dislikePattern.containsMatchIn(t) || t.contains("ұнамайды")) return true
        if (likeAgainPattern.containsMatchIn(t)) return true
        if (isShopping(t)) return true
        if (isChallenges(t)) return true // задания недели знает только приложение — ИИ бы выдумал
        return NutrikActions.isAction(message, db)
    }

    /** «my weekly challenges», «мои задания недели», «апталық тапсырмаларым» */
    fun isChallenges(t: String): Boolean = listOf("challenge", "задани", "челлендж", "тапсырма").any { t.contains(it) }

    /** «add milk to shopping list», «добавь молоко в список покупок», «сүтті сатып алу тізіміне қос», «что в списке покупок?» */
    fun isShopping(t: String): Boolean {
        val a = listOf("shopping", "to buy", "need to buy", "купить", "add ", "добав", "покуп", "сатып", "қос")
        val b = listOf("shopping list", "list", "buy", "купить", "список", "покуп", "тізім")
        return a.any { t.contains(it) } && b.any { t.contains(it) }
    }

    fun reply(message: String, store: AppStore): NutrikReply {
        val t = message.lowercase()
        val db = store.db
        val name = store.data.profile.name
        fun has(vararg words: String) = words.any { t.contains(it) }
        // Язык ответа: язык сообщения (ru/kk/en), для коротких «hi»/эмодзи — язык приложения
        val rl = NutrikActions.replyLang(message)

        // Локальные L / Lp: те же ключи strings.json, но на языке ответа
        fun L(key: String, vararg args: Any?): String {
            var out = L10n.raw(key, rl)
            args.forEachIndexed { i, a -> out = out.replace("{$i}", a.toString()) }
            return out
        }
        fun Lp(n: Int, forms: String): String = "$n ${L10n.plural(n, L10n.raw(forms, rl))}"
        fun nm(f: Food) = NutrikActions.display(f, rl)
        fun nmS(englishName: String): String {
            db.byName[englishName]?.let { return nm(it) }
            if (rl != AppLang.EN) {
                val r = db.recipeByName[englishName]
                val tr = if (rl == AppLang.RU) r?.ru else r?.kk
                if (!tr.isNullOrEmpty()) return tr
            }
            return englishName
        }
        fun tip(f: Food): String? = (db.tips[f.name] ?: db.tips[f.category])?.let { L10n.raw(it, rl) }
        fun f1(v: Double) = String.format(Locale.US, "%.1f", v)

        // Действия (добавить / съел / выбросил / заморозить) — выполняются по-настоящему, ответ по факту
        NutrikActions.handle(message, store)?.let { return it }
        val foods = FoodMatch.foodsIn(t, db)

        // «I don't like onion» / «не люблю лук» / «маған пияз ұнамайды» → больше не предлагать рецепты с этим продуктом
        val dislikeHit = dislikePattern.find(t)
        if (dislikeHit != null || t.contains("ұнамайды")) {
            var w = ""
            val first = foods.firstOrNull()
            if (first != null) {
                w = first.name.lowercase()
            } else if (dislikeHit != null) {
                w = dislikeHit.value.split(" ").lastOrNull { it.isNotEmpty() } ?: ""
                if (w.endsWith("oes")) w = w.dropLast(2) else if (w.endsWith("s") && w.length > 3) w = w.dropLast(1)
            }
            if (w.isEmpty()) return NutrikReply(L("Which product don't you like? Try: \"I don't like onion\"."), NutrikMood.HAPPY)
            val word = w
            if (word !in store.data.dislikes) store.update { it.copy(dislikes = it.dislikes + word) }
            val shown = first?.let { nm(it) } ?: word
            return NutrikReply(L("Got it, {0}! I'll skip recipes with \"{1}\" from now on. 👍\nChanged your mind? Say \"I like {1} again\".", name, shown), NutrikMood.HAPPY)
        }
        val likeHit = likeAgainPattern.find(t)
        if (likeHit != null) {
            var w = foods.firstOrNull()?.name?.lowercase() ?: ""
            if (w.isEmpty()) {
                val words = likeHit.value.split(" ").filter { it.isNotEmpty() }
                w = if (words.size >= 3) words[2] else ""
            }
            if (w.isEmpty()) return NutrikReply(L("Which product? Try: \"I like onion again\"."), NutrikMood.HAPPY)
            val word = w
            store.update { d -> d.copy(dislikes = d.dislikes.filterNot { it == word || it.startsWith(word) || word.startsWith(it) }) }
            val shown = foods.firstOrNull()?.let { nm(it) } ?: word.replaceFirstChar { it.uppercase() }
            return NutrikReply(L("Yay! {0} is back on the menu 🎉", shown), NutrikMood.CHEER)
        }

        // Список покупок
        if (isShopping(t)) {
            if (foods.isNotEmpty() && has("add", "buy", "купить", "need", "добав", "қос", "сатып ал")) {
                store.addShopping(foods.map { it.name })
                return NutrikReply(
                    L("🛒 Added to your shopping list: {0}. I'll put them in the fridge when you tap them in the list!", foods.joinToString(", ") { "${it.emoji} ${nm(it)}" }),
                    NutrikMood.CHEER,
                )
            }
            val list = store.data.shopping
            return NutrikReply(
                if (list.isEmpty()) L("Your shopping list is empty. Try: \"add eggs to shopping list\" 📝")
                else L("🛒 On your list ({0}): {1}", list.size, list.take(12).joinToString(", ") { nmS(it) } + (if (list.size > 12) "…" else ".")),
                NutrikMood.HAPPY,
            )
        }

        if (helloPattern.containsMatchIn(t) || has("привет", "здравств", "салем", "сәлем", "салам", "қалайсың")) {
            val n = store.unitCount
            val rescue = if (store.toRescue.isEmpty()) "" else L(" and {0} need rescuing soon", store.toRescue.size)
            return NutrikReply(L("Hi, {0}! 👋 You have {1} at home{2}. Ask me what to cook!", name, Lp(n, "product|products"), rescue), NutrikMood.WAVE)
        }
        if (has("thank", "thx", "спасибо", "благодар", "рахмет", "рақмет")) {
            return NutrikReply(L("Anytime! Happy cooking 🍳 (I'll be here, probably tripping over a carrot)"), NutrikMood.CHEER)
        }
        if (has("joke", "funny", "шутк", "анекдот", "laugh", "әзіл", "күлдір")) {
            return NutrikReply(L(jokes.random()), NutrikMood.CHEER)
        }
        if (has("who are you", "your name", "what are you", "кто ты", "как тебя зовут", "сен кімсің", "атың кім")) {
            return NutrikReply(L("I'm Nutrik! A small, slightly messy food buddy with very short legs 🐾 I watch your fridge, cook ideas from leftovers and cheer every time you save food from the bin."), NutrikMood.WAVE)
        }
        if (has("help", "what can you do", "помощь", "помоги", "что ты умеешь", "көмек", "не істей аласың")) {
            return NutrikReply(L("I can:\n• suggest recipes from your fridge (\"what can I cook?\", \"another\")\n• tell what expires soon\n• explain how to store or freeze food\n• count calories (\"calories in banana\")\n• check your fridge (\"do I have milk?\")\n• really add, eat, bin or freeze food: \"add 2 eggs to fridge\", \"I ate a banana\"\n• add to the shopping list\n• show your eco impact and weight\n• remember what you don't like"), NutrikMood.HAPPY)
        }

        if (has("calorie", "kcal", "калор", "ккал")) {
            if (foods.isNotEmpty()) {
                return NutrikReply(foods.joinToString("\n") { L("{0} {1}: {2} kcal per 100 g", it.emoji, nm(it), it.kcal) }, NutrikMood.EATING)
            }
            val eaten = store.eatenToday
            val target = store.targetCalories
            val rest = target - eaten
            val hint = if (rest > 600) L("time for a proper meal! 🍲") else L("a light snack fits 🍎")
            val tail = if (rest > 0) L("{0} kcal left — {1}", rest, hint) else L("Goal reached! 🎯")
            return NutrikReply(L("Today: {0} of {1} kcal. {2}", eaten, target, tail), NutrikMood.HAPPY)
        }

        if (has("weight", "weigh", "bmi", "вес", "имт", "салмақ", "дене массасы")) {
            val w = store.data.weights.sortedBy { it.date }
            val last = w.lastOrNull() ?: return NutrikReply(L("No weigh-ins yet. Add one in Profile → Edit profile → Weight ⚖️"), NutrikMood.HAPPY)
            val diff = last.kg - w.first().kg
            val sign = if (diff > 0) "+" else ""
            val trend = if (abs(diff) < 0.05) L("stable since your first weigh-in") else L("{0} kg since your first weigh-in", sign + f1(diff))
            val pr = store.data.profile
            val r = pr.healthyRange
            val range = "${r.start.roundToInt()}–${r.endInclusive.roundToInt()}"
            return NutrikReply(
                L("⚖️ Latest: {0} kg, {1}. BMI {2} — {3} (healthy for your height: {4} kg). Open Profile → Body dashboard for the full gauge 📟",
                    f1(last.kg), trend, f1(pr.bmi), L(pr.bmiCategory.key).lowercase(), range),
                NutrikMood.HAPPY,
            )
        }

        if (has("co2", "co₂", "impact", "saved", "planet", "money", "экол", "эко", "вклад", "үлес", "планет") || ecoPattern.containsMatchIn(t)) {
            val s = store.data.stats
            val days = store.streakDays
            val streak = if (days > 0) L("{0} without waste! 🌱", Lp(days, "day|days")) else L("Let's start a zero-waste streak today! 🌱")
            val text = L("🌍 You rescued {0} (≈ {1} kg of food), saved {2} and avoided {3} kg of CO₂. Eco score: {4}%. {5}",
                Lp(s.rescued, "product|products"), f1(store.rescuedKg), Money(s.rescuedMoney), f1(store.co2), store.ecoScore, streak)
            return NutrikReply(text, NutrikMood.CHEER)
        }

        if (has("do i have", "have i got", "is there", "есть ли", "у меня есть", "got any", "бар ма") && foods.isNotEmpty()) {
            return NutrikReply(
                foods.joinToString("\n") { f ->
                    val m = store.data.pantry.filter { it.name == f.name }.sortedBy { it.daysLeft }
                    val pcs = m.sumOf { it.qty }
                    val first = m.firstOrNull()
                    if (first == null) L("{0} No {1} at home.", f.emoji, nm(f))
                    else L("{0} {1}: ×{2} in the {3}, soonest — {4}.", f.emoji, nm(f), pcs, L(first.storage.key).lowercase(), status(first, rl).lowercase())
                },
                NutrikMood.HAPPY,
            )
        }

        if (has("in my fridge", "what do i have", "my fridge", "what's in", "whats in", "в холодильнике", "что у меня есть", "тоңазытқышымда", "тоңазытқышта не")) {
            val p = store.sortedPantry
            if (p.isEmpty()) return NutrikReply(L("Your fridge is empty 😿 Add products in the Search tab!"), NutrikMood.SAD)
            val shown = p.take(15).joinToString(", ") { g -> "${g.emoji} ${nmS(g.name)}" + (if (g.qty > 1) " ×${g.qty}" else "") }
            return NutrikReply(L("You have {0}: {1}. Freshest go last, soonest first!", Lp(p.size, "product|products"), shown + (if (p.size > 15) "…" else "")), NutrikMood.HAPPY)
        }

        if (has("freeze", "freezer", "замороз", "морозил", "мұздат") && foods.isNotEmpty()) {
            val (yes, no) = foods.partition { FoodDB.canFreeze(it) || it.category == "Frozen" }
            val lines = mutableListOf<String>()
            if (yes.isNotEmpty()) lines.add(L("❄️ {0}: yes! Frozen it keeps about 3 months. Tip: portion it first, so you thaw only what you need.", yes.joinToString(", ") { nm(it) }))
            if (no.isNotEmpty()) lines.add(L("🚫 {0}: better not — the texture gets watery or it simply keeps fine without freezing. Use it fresh.", no.joinToString(", ") { nm(it) }))
            return NutrikReply(lines.joinToString("\n"), NutrikMood.HAPPY)
        }

        if (has("store", "keep", "хран", "last longer", "storage", "сақта") && foods.isNotEmpty()) {
            return NutrikReply(
                foods.joinToString("\n") { f -> L("{0} {1}: {2}. Usually lasts about {3}.", f.emoji, nm(f), tip(f) ?: L("keep it cool and dry"), Lp(f.shelf, "day|days")) },
                NutrikMood.HAPPY,
            )
        }

        if (has("still good", "still ok", "safe to eat", "can i eat", "gone bad", "можно ли есть", "можно есть", "не испортил", "жеуге бола")) {
            return NutrikReply(L("Trust your senses for \"best before\" products: look, smell, taste a little. ⚠️ But never risk it with meat, fish or dairy past the \"use by\" date. When in doubt — throw it out (and tell me, I'll learn the reason)."), NutrikMood.HAPPY)
        }

        if (isChallenges(t)) {
            val w = store.challenges
            val lines = mutableListOf(if (w.allDone) L("All 3 challenges of the week done! 🏆") else L("Challenges of the week — {0} of {1} done:", w.doneCount, w.items.size))
            for (c in w.items) lines.add("${if (c.done) "✅" else c.emoji} ${c.title} — ${if (c.done) L("done") else "${c.progress}/${c.target}"}")
            w.items.firstOrNull { !it.done && !it.missed }?.let { lines.add("💡 " + it.hint) }
            return NutrikReply(lines.joinToString("\n"), if (w.allDone) NutrikMood.CHEER else NutrikMood.HAPPY)
        }

        if (has("plan my", "meal plan", "use-it-up", "next 3 days", "next days", "план", "на неделю", "ближайшие дни", "жоспар", "3 күн")) {
            val plan = UseUpPlan(store)
            if (plan.isEmpty) return NutrikReply(L("Nothing is expiring soon. Great job! 🎉"), NutrikMood.CHEER)
            val dayNames = listOf(L("Today"), L("Tomorrow"), L("Day after tomorrow"))
            val lines = plan.days.map { d ->
                L("{0}: {1} {2} — rescues {3}", dayNames[min(d.id, 2)], d.recipe.emoji, nmS(d.recipe.name),
                    d.rescues.joinToString(", ") { "${it.emoji} ${nmS(it.name)}" })
            }.toMutableList()
            if (plan.freeze.isNotEmpty()) lines.add(L("❄️ Freeze: {0}", plan.freeze.joinToString(", ") { "${it.emoji} ${nmS(it.name)}" }))
            if (plan.eatAsIs.isNotEmpty()) lines.add(L("🍎 Just eat: {0}", plan.eatAsIs.joinToString(", ") { "${it.emoji} ${nmS(it.name)}" }))
            lines.add(L("The full plan is in Recipes → 🗓️ Use-it-up plan."))
            return NutrikReply(lines.joinToString("\n"), NutrikMood.EATING, plan.days.firstOrNull()?.recipe?.name)
        }

        if (has("expire", "waste", "spoil", "soon", "rescue", "go bad", "срок", "испорт", "скоро", "пропад", "бұзыл", "мерзім", "жақында")) {
            val exp = store.expiringSoon
            if (exp.isEmpty()) return NutrikReply(L("Nothing is expiring soon. Great job! 🎉"), NutrikMood.CHEER)
            val best = store.rankedRecipes().firstOrNull { r -> r.ingredients.any { i -> exp.any { it.name == i.name } } }
            val items = exp.take(8).joinToString(", ") { p -> "${p.emoji} ${nmS(p.name)} (${status(p.first, rl).lowercase()})" }
            var text = L("Use these first: {0}.", items)
            if (best != null) text += "\n" + L("Idea: {0} {1} rescues some of them!", best.emoji, nmS(best.name))
            return NutrikReply(text, NutrikMood.EATING, best?.name)
        }

        val more = has("more", "another", "else", "other", "ещё", "еще", "другой", "другое", "тағы", "басқа")
        if (more || has("cook", "recipe", "eat", "dinner", "lunch", "breakfast", "hungry", "suggest", "make", "idea",
                "приготов", "рецепт", "ужин", "обед", "завтрак", "голод", "поесть", "пісір", "тамақ", "кешкі ас", "түскі ас", "таңғы ас")) {
            if (store.data.pantry.isEmpty() && foods.isEmpty()) {
                return NutrikReply(L("Your fridge is empty 😿 Add some products in the Search tab first — then I'll find you a recipe!"), NutrikMood.SAD)
            }
            var list = store.rankedRecipes()
            if (foods.isNotEmpty()) list = list.filter { r -> r.ingredients.any { i -> foods.any { it.name == i.name } } }
            if (has("quick", "fast", "быстр", "жылдам", "тез")) {
                list = list.filter { r ->
                    val minutes = r.time.takeWhile { it.isDigit() }.toIntOrNull()
                    minutes != null && minutes <= 20 && r.time.contains("min") && !r.time.contains("+")
                }
            }
            if (has("zero waste", "zero-waste", "leftover", "остатк", "қалдық")) list = list.filter { it.zeroWaste }
            if (list.isEmpty()) return NutrikReply(L("I couldn't find a recipe with that. Try another product! 🤔"), NutrikMood.SAD)
            store.update { it.copy(suggestIndex = if (more) it.suggestIndex + 1 else 0) }
            val r = list[Math.floorMod(store.data.suggestIndex, list.size)]
            val miss = r.missing(store.pantryNames)
            val zw = if (r.zeroWaste) L(" ♻️ Zero-waste!") else ""
            val need = if (miss.isEmpty()) L("You have everything!") else L("You still need: {0}.", miss.joinToString(", ") { nmS(it) })
            val time = if (rl == AppLang.EN) r.time else r.time.replace("min", L("min"))
            return NutrikReply(L("{0} {1} — {2} kcal per serving, {3}.{4} {5} Say \"another\" for more ideas.", r.emoji, nmS(r.name), r.kcal, time, zw, need),
                NutrikMood.EATING, r.name)
        }

        if (foods.isNotEmpty()) {
            val f = foods[0]
            val storeTip = tip(f)?.let { L(". Store it {0}", it) } ?: ""
            return NutrikReply(L("{0} {1}: {2} kcal per 100 g, keeps about {3}{4}. Ask \"what can I cook with {5}?\"",
                f.emoji, nm(f), f.kcal, Lp(f.shelf, "day|days"), storeTip, nm(f).lowercase()), NutrikMood.HAPPY)
        }
        // Похоже на просьбу-действие, но ни ИИ, ни разбор её не поняли — честно, без выдуманного «сделал»
        if (has("add ", "put ", "i ate", "threw", "freeze", "remove", "delete", "добав", "полож", "съел", "выбро", "выкин", "замороз", "удали", "убери",
                "қос", "жедім", "тастадым", "мұздат")) {
            val text = when (rl) {
                AppLang.RU -> "🙈 Не получилось понять, что сделать, — я ничего не менял. Попробуй так: «добавь 2 яйца в холодильник», «съел банан», «выбросил кефир», «заморозь курицу» или «добавь молоко в список покупок»."
                AppLang.KK -> "🙈 Не істеу керегін түсінбедім — ештеңе өзгертпедім. Былай жазып көр: «тоңазытқышқа 2 жұмыртқа қос», «банан жедім», «кефирді тастадым», «сүтті сатып алу тізіміне қос»."
                AppLang.EN -> "🙈 I couldn't work out what to do, so I didn't change anything. Try: \"add 2 eggs to fridge\", \"I ate a banana\", \"threw away kefir\", \"freeze the chicken\" or \"add milk to shopping list\"."
            }
            return NutrikReply(text, NutrikMood.SAD)
        }
        return NutrikReply(L("Hmm, I didn't quite get \"{0}\" 🙈 Try: \"what can I cook?\", \"what expires soon?\", \"how to store tomatoes\", \"can I freeze bread?\", \"do I have milk?\" or \"help\".", message), NutrikMood.SAD)
    }

    /** Срок продукта на языке ответа (те же ключи, что PantryItem.status). */
    private fun status(p: PantryItem, rl: AppLang): String {
        fun word(n: Int) = "$n ${L10n.plural(n, L10n.raw("day|days", rl))}"
        val d = p.daysLeft
        return when {
            d < 0 -> L10n.raw("Expired {0} ago", rl).replace("{0}", word(-d))
            d == 0 -> L10n.raw("Use today!", rl)
            d == 1 -> L10n.raw("Expires tomorrow", rl)
            else -> L10n.raw("{0} left", rl).replace("{0}", word(d))
        }
    }
}
