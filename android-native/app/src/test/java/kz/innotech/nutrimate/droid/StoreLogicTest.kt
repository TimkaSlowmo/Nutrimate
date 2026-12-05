package kz.innotech.nutrimate.droid

import kz.innotech.nutrimate.droid.data.AppData
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.DemoData
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.PantryItem
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.data.QuickAdd
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.data.addDays
import kz.innotech.nutrimate.droid.data.now
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

class StoreLogicTest {
    @Before fun setUp() = TestEnv.load()

    private fun food(n: String) = FoodDB.shared.byName.getValue(n)

    @Test fun sameBatchMergesIntoOneRow() {
        val t = now()
        var p = emptyList<PantryItem>()
        p = AppStore.addToPantry(p, food("Eggs"), t, addDays(t, 10), StorageKind.FRIDGE, 4)
        p = AppStore.addToPantry(p, food("Eggs"), t, addDays(t, 11), StorageKind.FRIDGE, 6)
        assertEquals(1, p.size)
        assertEquals(10, p[0].qty)
        p = AppStore.addToPantry(p, food("Eggs"), t, addDays(t, 25), StorageKind.FRIDGE, 1)
        assertEquals("другой срок — отдельная партия", 2, p.size)
    }

    @Test fun normalizingKeepsEveryPiece() {
        val t = now()
        val a = PantryItem(name = "Milk", emoji = "🥛", category = "Dairy", kcal = 60, added = t, expiry = addDays(t, 3), storage = StorageKind.FRIDGE, qty = 2)
        val b = a.copy(id = "b", expiry = addDays(t, 4), qty = 3)
        val c = a.copy(id = "c", storage = StorageKind.FREEZER)
        val out = AppStore.normalized(listOf(a, b, c))
        assertEquals(2, out.size)
        assertEquals(7, out.sumOf { it.qty })
    }

    @Test fun mifflinStJeorAndGoals() {
        val man = Profile(isMan = true, age = 19, weight = 70.0, height = 176.0, activity = 1, goal = 0)
        assertEquals(1710, man.bmr)   // 700 + 1100 − 95 + 5
        assertEquals(2351, man.targetCalories)
        assertEquals(1951, man.copy(goal = -1).targetCalories)
        assertEquals(2651, man.copy(goal = 1).targetCalories)
        val woman = man.copy(isMan = false)
        assertEquals(1544, woman.bmr)
        val thin = man.copy(weight = 50.0, goal = -1)
        assertEquals("при недовесе «похудеть» не применяется", thin.maintenance, thin.targetCalories)
        val sitting = man.copy(activity = 0, goal = -1)
        assertTrue("не ниже обмена в покое", sitting.targetCalories >= sitting.bmr)
    }

    @Test fun shoppingListTextIsParsed() {
        val lines = QuickAdd.parse("яйца 10 шт\nмолоко ×2\nИТОГО 5200", FoodDB.shared)
        assertEquals(listOf("Eggs", "Milk"), lines.map { it.food?.name })
        assertEquals(listOf(10, 2), lines.map { it.qty })
    }

    @Test fun dataSurvivesSaveAndOldOrBrokenFiles() {
        val data = DemoData.make(DemoData.Options())
        val back = Repository.decode(Repository.encode(data))
        assertEquals(data, back)
        // мягкая миграция: незнакомые поля и отсутствие новых не ломают чтение
        val old = Repository.decode("""{"shopping":["Milk"],"fieldFromTheFuture":1}""")
        assertEquals(listOf("Milk"), old.shopping)
        val dir = File.createTempFile("nutrimate", "").apply { delete(); mkdirs() }
        val file = File(dir, "nutrimate.json").apply { writeText("{broken") }
        val fresh = Repository(file).load()
        assertEquals(AppData(deviceId = fresh.deviceId, stats = fresh.stats), fresh) // номер и дата начала серии — свои у каждой копии
        assertTrue("копия битого файла", dir.listFiles()!!.any { it.name.contains(".broken-") })
    }
}
