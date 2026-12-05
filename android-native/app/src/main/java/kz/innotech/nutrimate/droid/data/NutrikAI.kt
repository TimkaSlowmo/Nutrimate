package kz.innotech.nutrimate.droid.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/**
 * Онлайн-Нутрик (NutrikAI.swift): бесплатный ИИ через наш Cloudflare Worker (POST /chat).
 * Любая проблема (нет адреса/сети, ошибка, лимит) → null, и чат молча отвечает офлайн (NutrikBrain).
 * Ключей нет; уходят только случайный номер устройства, имя, холодильник, ккал за сегодня и последние сообщения.
 */
object NutrikAI {
    @Serializable
    data class Msg(val role: String, val content: String)

    @Serializable
    data class FridgeItem(val name: String, val daysLeft: Int, val qty: Int)

    @Serializable
    data class RecipeInfo(val name: String, val kcal: Int, val time: String, val ingredients: List<String>, val missing: List<String>)

    @Serializable
    data class Context(
        val name: String,
        val fridge: List<FridgeItem>,
        val kcalToday: Int,
        val kcalGoal: Int,
        val dislikes: List<String>,
        val recipes: List<RecipeInfo>,
        val language: String,
    )

    @Serializable
    data class Payload(
        val deviceId: String,
        val messages: List<Msg>,
        val context: Context,
        /** Приложение само выполняет действия, предложенные ИИ (структурированно), и пишет подтверждение. */
        val actions: Boolean = true,
    )

    @Serializable
    private data class Answer(
        val reply: String,
        val actions: List<NutrikActions.ServerAction>? = null,
        /** Сервер заменил ложное «добавил» подсказкой — лучше ответит офлайн-Нутрик. */
        val guarded: Boolean? = null,
    )

    data class Response(val code: Int, val body: String)

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    val isConfigured: Boolean get() = runCatching { URL(NutrikServer.url).host.isNotEmpty() }.getOrDefault(false)

    /** Сервер сказал «лимит на сегодня» — не дёргаем сеть до завтра (до перезапуска приложения). */
    @Volatile private var pausedDay: String? = null

    private fun dayKey(): String = LocalDate.now().toString()

    fun resetPause() { pausedDay = null }

    /** Запрос к серверу по последнему сообщению пользователя (история уже содержит его в `store.data.chat`). */
    fun payload(store: AppStore): Payload? {
        val d = store.data
        val history = d.chat.takeLast(10).map { Msg(if (it.fromUser) "user" else "assistant", clip(it.text, 600)) }
        val lastUser = history.lastOrNull()?.takeIf { it.role == "user" } ?: return null
        // язык приложения; если сообщение явно на другом из трёх языков — на нём
        val lang = NutrikActions.replyLang(lastUser.content).code
        val have = store.pantryNames
        val recipes = store.rankedRecipes().take(8).map { r ->
            RecipeInfo(r.name, r.kcal, r.time, r.ingredients.map { "${it.name} ${it.g} g" }, r.missing(have))
        }
        return Payload(
            deviceId = d.deviceId,
            messages = history,
            context = Context(
                name = d.profile.name,
                fridge = store.sortedPantry.take(40).map { FridgeItem(it.name, it.daysLeft, it.qty) },
                kcalToday = store.eatenToday, kcalGoal = store.targetCalories,
                dislikes = d.dislikes, recipes = recipes, language = lang,
            ),
        )
    }

    fun encode(p: Payload): String = json.encodeToString(p)

    private fun clip(s: String, n: Int): String {
        if (s.length <= n) return s
        val cut = s.substring(0, n)
        // не разрываем эмодзи пополам
        return if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut
    }

    /** Ответ ИИ или null — тогда отвечает офлайн-Нутрик. `send` — сеть (в тестах подменяется). */
    suspend fun ask(store: AppStore, send: suspend (String) -> Response? = { post(it) }): NutrikReply? {
        if (!store.data.smartNutrik || store.demoMode || !isConfigured) return null
        if (pausedDay == dayKey()) return null
        val p = payload(store) ?: return null
        val response = send(encode(p)) ?: return null
        return handle(store, response, p.messages.last().content)
    }

    /** Разбор ответа сервера. Действия проверяются по базе продуктов, прежде чем менять данные. */
    fun handle(store: AppStore, response: Response, userText: String): NutrikReply? {
        if (response.code == 429) {
            pausedDay = dayKey()
            return null
        }
        if (response.code != 200) return null
        val a = runCatching { json.decodeFromString<Answer>(response.body) }.getOrNull() ?: return null
        // ИИ предложил действия — приложение проверяет продукт по базе, выполняет и само пишет, что реально сделано
        val acts = a.actions
        if (!acts.isNullOrEmpty()) return NutrikActions.perform(acts, userText, store)
        if (a.guarded == true) return null
        val text = a.reply.trim()
        if (text.isEmpty()) return null
        // ИИ не умеет менять данные: если он «отчитался», что что-то добавил/выбросил, — это неправда,
        // отвечаем честно офлайн-Нутриком (он либо сделает действие, либо скажет, что не понял).
        if (claimsAction(text)) return null
        return NutrikReply(text, mood(text), recipeMentioned(text, store))
    }

    /** Рецепт из базы, названный в ответе ИИ (самое длинное совпадение), — для кнопки «Open recipe». */
    fun recipeMentioned(text: String, store: AppStore): String? {
        val t = text.lowercase()
        // по-английски или по переводу названия (ИИ отвечает на языке приложения)
        return store.db.recipes
            .mapNotNull { r ->
                val hit = listOf(r.name, r.ru ?: "", r.kk ?: "").filter { it.length >= 5 && t.contains(it.lowercase()) }.maxOfOrNull { it.length }
                hit?.let { r.name to it }
            }
            .maxByOrNull { it.second }?.first
    }

    private val claimPatterns: List<Regex> by lazy {
        listOf(
            Regex("""\bi('ve| have)? (just )?(added|put|logged|removed|deleted|froze|frozen|moved|marked|updated|saved)\b"""),
            Regex("""\b(added|logged|moved|put) (it|them|\d+|two|three|some|your|the)\b.*\b(fridge|freezer|pantry|list|diary|log)\b"""),
            Regex("""\b(has|have) been (added|logged|removed|frozen)\b"""),
            Regex("(добавил|добавила|добавлено|записал|записала|положил|положила|выбросил|удалил|заморозил|отметил)"),
            Regex("(қостым|қосылды|жаздым|салдым|тастадым|мұздаттым)"),
        )
    }

    fun claimsAction(text: String): Boolean {
        val t = text.lowercase()
        return claimPatterns.any { it.containsMatchIn(t) }
    }

    private fun mood(text: String): NutrikMood {
        val t = text.lowercase()
        fun has(vararg w: String) = w.any { t.contains(it) }
        return when {
            has("🎉", "great", "yay", "awesome", "well done", "супер", "молодец", "жарайсың", "керемет") -> NutrikMood.CHEER
            has("cook", "recipe", "eat", "🍳", "🥗", "готов", "рецепт", "пісір", "тамақ") -> NutrikMood.EATING
            has("sorry", "😿", "unfortunately", "к сожалению", "өкінішке") -> NutrikMood.SAD
            else -> NutrikMood.HAPPY
        }
    }

    private suspend fun post(body: String): Response? = withContext(Dispatchers.IO) {
        var c: HttpURLConnection? = null
        try {
            val con = URL(NutrikServer.url.trimEnd('/') + "/chat").openConnection() as HttpURLConnection
            c = con
            con.requestMethod = "POST"
            con.connectTimeout = TIMEOUT_MS
            con.readTimeout = TIMEOUT_MS
            con.doOutput = true
            con.setRequestProperty("Content-Type", "application/json")
            con.setRequestProperty("X-NutriMate-Client", "android")
            // без модели телефона и версии системы, которые Android подставляет по умолчанию
            con.setRequestProperty("User-Agent", "NutriMate")
            con.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = con.responseCode
            Response(code, if (code == 200) con.inputStream.bufferedReader().use { it.readText() } else "")
        } catch (e: Exception) {
            null
        } finally {
            c?.disconnect()
        }
    }

    private const val TIMEOUT_MS = 12_000
}
