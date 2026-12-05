package kz.innotech.nutrimate.droid.data

import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L

/* Единицы количества (как Units.swift): «2 шт.», «2 × 1 кг», «1 бут.». Тип и размер упаковки выводятся из базы. */

enum class UnitKind { PIECE, PACK, BOTTLE, CAN, JAR, BUNCH, PORTION }

data class PackInfo(val unit: UnitKind, val size: Int, val liquid: Boolean = false) {

    /** Размеры на выбор (для штучных и порций — нет). */
    val choices: List<Int>
        get() {
            val base = when (unit) {
                UnitKind.PIECE, UnitKind.PORTION, UnitKind.BUNCH -> return emptyList()
                UnitKind.BOTTLE -> listOf(250, 500, 1000, 1500, 2000)
                UnitKind.CAN -> listOf(185, 250, 400, 800)
                UnitKind.JAR -> listOf(200, 350, 500, 1000)
                UnitKind.PACK -> if (size < 150) listOf(30, 50, 100, 200) else listOf(100, 200, 500, 1000, 2000)
            }
            return (base + size).distinct().sorted()
        }

    /** «1 кг», «500 г», «1,5 л», «250 мл» */
    fun sizeText(value: Int? = null): String {
        val v = value ?: size
        if (v >= 1000) {
            var s = if (v % 1000 == 0) (v / 1000).toString() else String.format(java.util.Locale.US, "%.1f", v / 1000.0)
            if (AppLang.current != AppLang.EN) s = s.replace(".", ",")
            return if (liquid) L("{0} l", s) else L("{0} kg", s)
        }
        return if (liquid) L("{0} ml", v) else L("{0} g", v)
    }

    fun countText(n: Int): String = when (unit) {
        UnitKind.PIECE -> L("{0} pcs", n)
        UnitKind.PACK -> L("{0} pk", n)
        UnitKind.BOTTLE -> L("{0} btl", n)
        UnitKind.CAN -> L("{0} cans", n)
        UnitKind.JAR -> L("{0} jars", n)
        UnitKind.BUNCH -> L("{0} bunch", n)
        UnitKind.PORTION -> L("{0} serv.", n)
    }

    /** Штуки — «3 шт.», упаковки — «1 кг» или «2 × 1 кг». */
    fun amountText(n: Int): String = when (unit) {
        UnitKind.PIECE, UnitKind.BUNCH, UnitKind.PORTION -> countText(n)
        else -> if (n == 1) sizeText() else "$n × ${sizeText()}"
    }

    companion object {
        private val liquidWords = setOf("Milk", "Kefir", "Juice", "Water", "Ayran", "Kumys", "Shubat", "Lemonade", "Cola", "Soda", "Broth", "Stock", "Nectar", "Kvass", "Smoothie", "Wine", "Beer")
        private val smallBottleWords = setOf("Oil", "Vinegar", "Sauce", "Syrup", "Dressing", "Ketchup")
        private val jarWords = setOf("Jam", "Honey", "Paste", "Spread", "Mustard", "Mayonnaise", "Preserves", "Marmalade", "Tahini", "Pesto")
        private val herbs = setOf("Parsley", "Dill", "Cilantro", "Basil", "Mint", "Green Onion", "Chives", "Rosemary", "Thyme", "Sorrel", "Tarragon", "Oregano", "Sage", "Lemongrass")
        private val leafy = listOf("Spinach", "Lettuce", "Arugula", "Salad", "Greens", "Sprouts", "Microgreens", "Kale", "Watercress", "Mushroom", "Cherry Tomato", "Green Beans", "Peas", "Brussels")

        fun of(f: Food): PackInfo {
            val n = f.name
            val last = n.split(" ").last()
            Ing.pieceGrams[n]?.let { return PackInfo(UnitKind.PIECE, it.toInt()) }
            if (n.endsWith("Eggs") && f.category != "Canned") return PackInfo(UnitKind.PIECE, 60)
            if (n in herbs && f.category != "Spices") return PackInfo(UnitKind.BUNCH, 50)
            if (f.category == "Canned" || n.startsWith("Canned ")) return PackInfo(UnitKind.CAN, if (n.contains("Tuna") || n.contains("Sardine")) 185 else 400)
            if (last in liquidWords) return PackInfo(UnitKind.BOTTLE, 1000, true)
            if (last in smallBottleWords) return PackInfo(UnitKind.BOTTLE, 500, true)
            if (last in jarWords || (n.endsWith("Butter") && n != "Butter")) return PackInfo(UnitKind.JAR, 350)
            fun has(vararg k: String) = k.any { n.contains(it) }
            return when (f.category) {
                "Drinks" -> if (has("Tea", "Coffee", "Cocoa", "Matcha", "Chicory")) PackInfo(UnitKind.PACK, 100) else PackInfo(UnitKind.BOTTLE, 1000, true)
                "Fruits" -> PackInfo(UnitKind.PIECE, 150)
                "Berries" -> PackInfo(UnitKind.PACK, 250)
                "Vegetables" -> if (leafy.any { n.contains(it) }) PackInfo(UnitKind.PACK, 200) else PackInfo(UnitKind.PIECE, 200)
                "Grains" -> if (has("Pasta", "Spaghetti", "Noodle", "Oat", "Penne")) PackInfo(UnitKind.PACK, 500) else PackInfo(UnitKind.PACK, 1000)
                "Bakery" -> if (has("Bread", "Loaf", "Baguette")) PackInfo(UnitKind.PIECE, 400) else PackInfo(UnitKind.PIECE, 80)
                "Dairy" -> when {
                    n.contains("Cheese") -> PackInfo(UnitKind.PACK, 200)
                    n == "Butter" -> PackInfo(UnitKind.PACK, 180)
                    has("Yogurt", "Cream") -> PackInfo(UnitKind.PACK, 200)
                    else -> PackInfo(UnitKind.PACK, 500)
                }
                "Meat" -> PackInfo(UnitKind.PACK, 500)
                "Seafood" -> PackInfo(UnitKind.PACK, 400)
                "Spices" -> PackInfo(UnitKind.PACK, 50)
                "Sweets", "Snacks" -> PackInfo(UnitKind.PACK, 100)
                "Pantry" -> if (has("Sugar", "Salt", "Flour")) PackInfo(UnitKind.PACK, 1000) else PackInfo(UnitKind.PACK, 200)
                "Nuts & Legumes" -> if (has("Beans", "Lentil", "Chickpea", "Peas")) PackInfo(UnitKind.PACK, 800) else PackInfo(UnitKind.PACK, 200)
                else -> PackInfo(UnitKind.PACK, 350)
            }
        }
    }
}

val PantryItem.packInfo: PackInfo
    get() {
        if (leftover) return PackInfo(UnitKind.PORTION, FoodDB.shared.recipeByName[name]?.portionGrams ?: 100)
        var i = PackInfo.of(food)
        val p = pack
        if (p != null && p > 0 && i.choices.isNotEmpty()) i = i.copy(size = p)
        return i
    }
