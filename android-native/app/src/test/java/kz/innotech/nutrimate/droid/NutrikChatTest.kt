package kz.innotech.nutrimate.droid

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import kz.innotech.nutrimate.droid.data.AppData
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.ChatMessage
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.NutrikAI
import kz.innotech.nutrimate.droid.data.NutrikActions
import kz.innotech.nutrimate.droid.data.NutrikBrain
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.l10n.AppLang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/** Команды чата на трёх языках должны на самом деле менять данные; действия сервера — проверяться. */
class NutrikChatTest {
    @Before fun setUp() {
        TestEnv.load()
        NutrikAI.resetPause()
    }

    /** Отменённая область: отложенные сохранения и тосты в тестах не запускаются. */
    private fun store(data: AppData = AppData(language = AppLang.EN)) = AppStore(
        Repository(File.createTempFile("nutrik", ".json").apply { deleteOnExit() }),
        CoroutineScope(Job().apply { cancel() }),
        initial = data,
    )

    private fun food(n: String) = FoodDB.shared.byName.getValue(n)
    private fun AppStore.with(name: String, qty: Int = 1): AppStore {
        add(food(name), storage = StorageKind.FRIDGE, count = qty, quiet = true)
        return this
    }

    private fun AppStore.talk(text: String) = NutrikBrain.reply(text, this)

    private fun checkLocal(text: String) = assertTrue("локальная команда: $text", NutrikBrain.isLocalCommand(text))

    @Test fun addToFridgeInThreeLanguages() {
        val cases = listOf(
            "add 2 eggs to fridge" to "Added",
            "добавь 2 яйца в холодильник" to "Добавил",
            "тоңазытқышқа 2 жұмыртқа қос" to "қосылды",
        )
        for ((text, word) in cases) {
            checkLocal(text)
            val s = store()
            val r = s.talk(text)
            assertEquals(text, 2, s.count("Eggs"))
            assertEquals(text, StorageKind.FRIDGE, s.data.pantry.first { it.name == "Eggs" }.storage)
            assertTrue(r.text, r.text.contains(word))
        }
    }

    @Test fun eatInThreeLanguages() {
        for (text in listOf("I ate a banana", "съел банан", "банан жедім")) {
            checkLocal(text)
            val s = store().with("Banana", 2)
            s.talk(text)
            assertEquals(text, 1, s.count("Banana"))
            assertEquals(text, 1, s.data.log.size)
            assertEquals(text, 1, s.data.stats.consumed)
        }
    }

    @Test fun throwAwayInThreeLanguages() {
        for (text in listOf("threw away kefir", "выбросил кефир", "кефирді тастадым")) {
            checkLocal(text)
            val s = store().with("Kefir")
            s.talk(text)
            assertEquals(text, 0, s.count("Kefir"))
            assertEquals(text, 1, s.data.stats.wasted)
        }
    }

    @Test fun freezeInThreeLanguages() {
        for (text in listOf("freeze the chicken breast", "заморозь курицу", "тауық етін мұздат")) {
            checkLocal(text)
            val s = store().with("Chicken Breast")
            s.talk(text)
            assertEquals(text, StorageKind.FREEZER, s.data.pantry.single().storage)
        }
    }

    @Test fun shoppingListInThreeLanguages() {
        for (text in listOf("add milk to shopping list", "добавь молоко в список покупок", "сүтті сатып алу тізіміне қос")) {
            checkLocal(text)
            val s = store()
            s.talk(text)
            assertEquals(text, listOf("Milk"), s.data.shopping)
            assertTrue(text, s.data.pantry.isEmpty())
        }
    }

    @Test fun dislikeAndLikeAgainInThreeLanguages() {
        val cases = listOf(
            "I don't like onion" to "I like onion again",
            "не люблю лук" to "снова люблю лук",
            "маған пияз ұнамайды" to "пияз қайта ұнайды",
        )
        for ((no, yes) in cases) {
            checkLocal(no)
            checkLocal(yes)
            val s = store()
            s.talk(no)
            assertEquals(no, listOf("onion"), s.data.dislikes)
            s.talk(yes)
            assertTrue(yes, s.data.dislikes.isEmpty())
        }
    }

    @Test fun missingOrUnknownProductChangesNothing() {
        val s = store()
        s.talk("I ate a banana")
        assertTrue(s.data.log.isEmpty())
        val r = s.talk("add 3 zzzqx to fridge")
        assertTrue(s.data.pantry.isEmpty())
        assertTrue(r.text, r.text.contains("didn't change anything"))
    }

    @Test fun questionsAreNotCommands() {
        assertFalse(NutrikBrain.isLocalCommand("What can I cook?"))
        assertNull(NutrikActions.parse("can I freeze bread?", FoodDB.shared))
        assertEquals(AppLang.KK, NutrikActions.replyLang("сәлем"))
        assertEquals(AppLang.RU, NutrikActions.replyLang("привет"))
        assertEquals(AppLang.EN, NutrikActions.replyLang("what expires soon"))
    }

    // ── Действия сервера ──

    private fun action(type: String, name: String, qty: Int? = null) = NutrikActions.ServerAction(type, name, qty)

    @Test fun serverActionsAreValidated() {
        val s = store()
        assertNull(NutrikActions.perform(listOf(action("erase_all", "Eggs", 3)), "do it", s))
        assertTrue(s.data.pantry.isEmpty())

        val unknown = NutrikActions.perform(listOf(action("add_fridge", "Zzzqx", 3)), "add it", s)
        assertNotNull(unknown)
        assertTrue(s.data.pantry.isEmpty())
        assertTrue(s.data.shopping.isEmpty())

        NutrikActions.perform(listOf(action("add_fridge", "egg", 5000)), "add eggs", s)
        assertEquals("не больше 99", 99, s.count("Eggs"))
        NutrikActions.perform(listOf(action("add_freezer", "Banana", -4)), "add banana", s)
        assertEquals("не меньше 1", 1, s.count("Banana"))
        assertEquals(StorageKind.FREEZER, s.data.pantry.first { it.name == "Banana" }.storage)
    }

    @Test fun atMostFiveServerActions() {
        val s = store()
        val names = listOf("Milk", "Eggs", "Banana", "Kefir", "Onion", "Apple", "Rice")
        NutrikActions.perform(names.map { action("add_shopping", it) }, "buy", s)
        assertEquals(names.take(5), s.data.shopping)
    }

    // ── Ответы сервера ──

    private fun answer(s: AppStore, code: Int, body: String) = NutrikAI.handle(s, NutrikAI.Response(code, body), "hello there my friend")

    @Test fun serverProblemsFallBackToOffline() {
        val s = store()
        assertNull(answer(s, 503, """{"error":"offline"}"""))
        assertNull(answer(s, 200, "not json"))
        assertNull(answer(s, 200, """{"reply":""}"""))
        assertNull(answer(s, 200, """{"reply":"Try typing it","guarded":true,"actions":[]}"""))
        assertNull("ложное «добавил»", answer(s, 200, """{"reply":"I have added the eggs to your fridge."}"""))
        assertEquals("Hello!", answer(s, 200, """{"reply":"Hello!","model":"x","actions":[]}""")?.text)
        val r = answer(s, 200, """{"reply":"","actions":[{"type":"add_fridge","name":"Eggs","qty":2}],"model":"x"}""")
        assertNotNull(r)
        assertEquals(2, s.count("Eggs"))
    }

    @Test fun requestHasNoEmailAndDailyLimitPausesNetwork() {
        val s = store(
            AppData(
                language = AppLang.EN, profile = Profile(name = "Alex", email = "secret@example.com"),
                chat = listOf(ChatMessage(text = "ideas for dinner", fromUser = true)),
            ),
        )
        val sent = mutableListOf<String>()
        runBlocking {
            assertNull(NutrikAI.ask(s) { sent.add(it); null }) // нет сети
            assertNull(NutrikAI.ask(s) { sent.add(it); NutrikAI.Response(429, "") })
            assertNull(NutrikAI.ask(s) { sent.add(it); NutrikAI.Response(200, """{"reply":"Hi"}""") })
        }
        assertEquals("после 429 сеть до завтра не дёргаем", 2, sent.size)
        val body = sent.first()
        assertFalse(body.contains("secret@example.com"))
        assertTrue(body.contains("\"actions\":true"))
        assertTrue(body.contains("\"deviceId\":\"${s.data.deviceId}\""))
        assertTrue(body.contains("\"language\":\"en\""))

        NutrikAI.resetPause()
        s.update { it.copy(smartNutrik = false) }
        runBlocking { assertNull(NutrikAI.ask(s) { sent.add(it); null }) }
        assertEquals(2, sent.size)
    }
}
