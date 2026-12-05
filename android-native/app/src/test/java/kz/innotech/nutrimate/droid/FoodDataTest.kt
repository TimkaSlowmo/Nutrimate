package kz.innotech.nutrimate.droid

import kz.innotech.nutrimate.droid.data.FoodDB
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class FoodDataTest {
    @Before fun setUp() = TestEnv.load()

    @Test fun databaseIsComplete() {
        val db = FoodDB.shared
        assertTrue("мало продуктов: ${db.foods.size}", db.foods.size >= 1400)
        assertTrue("мало рецептов: ${db.recipes.size}", db.recipes.size >= 100)
        assertEquals("повторяющиеся названия", emptyList<String>(), db.foods.groupBy { it.name }.filter { it.value.size > 1 }.keys.toList())
        val broken = db.foods.filter { it.name.isBlank() || it.emoji.isBlank() || it.category.isBlank() || it.kcal < 0 || it.kcal > 950 || it.shelf <= 0 }
        assertEquals(emptyList<String>(), broken.map { it.name })
    }

    @Test fun everyRecipeIngredientExists() {
        val db = FoodDB.shared
        val missing = db.recipes.flatMap { r -> r.ingredients.map { it.name } }.filter { it !in db.byName }.distinct()
        assertEquals(emptyList<String>(), missing)
    }

    @Test fun searchFindsInThreeLanguagesAndWithTypos() {
        val db = FoodDB.shared
        fun top(q: String) = db.search(q, null).take(8).map { it.name }
        assertTrue(top("milk").contains("Milk"))
        assertTrue(top("молоко").contains("Milk"))
        assertTrue(top("помидор").contains("Tomato"))
        assertTrue(top("қызанақ").contains("Tomato"))
        assertTrue("опечатка: ${top("tomatp")}", top("tomatp").contains("Tomato"))
        assertTrue("опечатка: ${top("бананн")}", top("бананн").contains("Banana"))
    }
}
