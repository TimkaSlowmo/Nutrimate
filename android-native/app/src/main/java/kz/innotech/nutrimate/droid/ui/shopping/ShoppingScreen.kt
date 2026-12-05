package kz.innotech.nutrimate.droid.ui.shopping

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.Food
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.ShopHint
import kz.innotech.nutrimate.droid.data.addDays
import kz.innotech.nutrimate.droid.data.now
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.screens.ListAddSheet
import kz.innotech.nutrimate.droid.ui.theme.BarIcon
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FoodIcon
import kz.innotech.nutrimate.droid.ui.theme.FormRow
import kz.innotech.nutrimate.droid.ui.theme.FormSection
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SwipeAction
import kz.innotech.nutrimate.droid.ui.theme.SwipeRow
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.semibold

private const val OTHER = "__other"

/** Список покупок (ShoppingView): по отделам магазина, подсказки «обычно покупаешь» и «уже есть дома». */
@Composable
fun ShoppingScreen(close: () -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val context = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }
    val data = store.data
    val hints = remember(text) { if (text.length < 2) emptyList() else store.db.search(text, null).take(5) }
    val suggestions = remember(data.pantry, data.shopping, data.log, data.memory) { suggestions(store) }
    val shopHints = remember(data.shopping, data.pantry, data.wasteLog) { data.shopping.associateWith { store.shopHint(it) } }
    val atHome = data.shopping.filter { (shopHints[it]?.homeQty ?: 0) > 0 }
    val aisles = remember(data.shopping) {
        val map = data.shopping.groupBy { store.db.byName[it]?.category ?: OTHER }
        (store.db.categories + OTHER).mapNotNull { c -> map[c]?.let { c to it } }
    }

    fun addTyped() {
        val t = text.trim()
        if (t.isEmpty()) return
        val match = store.db.foods.firstOrNull { it.name.lowercase() == t.lowercase() }
        store.addShopping(listOf(match?.name ?: t))
        text = ""
    }

    fun share() {
        val body = (listOf(L("🛒 Shopping list — NutriMate")) + data.shopping.map { "• ${store.db.byName[it]?.emoji ?: "🛒"} ${N(it)}" }).joinToString("\n")
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body)
        context.startActivity(Intent.createChooser(send, L("Share")))
    }

    LargeTitleScreen(
        L("Shopping list"), inSheet = true, spacing = 22.dp,
        leading = if (data.shopping.isNotEmpty()) ({ BarIcon("square.and.arrow.up", 22.dp, L("Share")) { share() } }) else null,
        actions = { BarText(L("Done"), bold = true, onClick = close) },
        background = { Box(Modifier.fillMaxSize().background(NM.appBackground)) },
    ) {
        item(key = "input") {
            FormSection {
                FormRow(divider = hints.isNotEmpty()) {
                    PlainField(
                        text, { text = it }, L("Add product…"), Modifier.weight(1f),
                        keyboard = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                        actions = KeyboardActions(onDone = { addTyped() }),
                    )
                    val can = text.trim().isNotEmpty()
                    Box(Modifier.pressable(0.85f, Haptic.LIGHT, enabled = can) { addTyped() }) {
                        SfIcon("plus.circle.fill", if (can) NM.burgundy else NM.tertiary, 24.dp, description = L("Add"))
                    }
                }
                hints.forEachIndexed { i, f ->
                    FormRow(divider = i < hints.lastIndex, onClick = { store.addShopping(listOf(f.name)); text = "" }) {
                        FoodLabel(f.emoji, f.name, color = NM.burgundy)
                    }
                }
            }
        }
        if (suggestions.isNotEmpty()) item(key = "suggestions") {
            FormSection(header = L("You usually buy — not at home")) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (f in suggestions) Suggestion(f) { store.addShopping(listOf(f.name)) }
                }
            }
        }
        if (atHome.isNotEmpty()) item(key = "home") { HomeBanner(store, atHome) }
        if (data.shopping.isEmpty()) item(key = "empty") {
            FormSection { FormRow(divider = false) { Text(L("The list is empty. Add missing ingredients from any recipe 🍲"), style = T.body.color(NM.secondary)) } }
        }
        // по отделам магазина: молочка, овощи, хлеб… — меньше бегать между полками
        for ((cat, names) in aisles) item(key = "aisle-$cat") {
            Column(Modifier.animateItem()) {
                FormSection(header = "${FoodDB.catEmoji[cat] ?: "🛒"} ${if (cat == OTHER) L("Other") else N(cat)}") {
                    names.forEachIndexed { i, n ->
                        androidx.compose.runtime.key(n) {
                            SwipeRow(trailing = listOf(SwipeAction(L("Delete"), "trash", NM.red) { store.removeShopping(n) })) {
                                ShoppingRow(store, n, shopHints[n] ?: ShopHint(), divider = i < names.lastIndex)
                            }
                        }
                    }
                }
            }
        }
        if (data.shopping.isNotEmpty()) item(key = "scan") {
            FormSection(footer = L("Tap the circle when you bought it — it goes straight into your fridge.")) {
                FormRow(divider = false, onClick = { sheets.show { c -> ListAddSheet(c) } }) {
                    SfIcon("doc.text.viewfinder", NM.burgundy, 22.dp)
                    Text(L("Back from the shop? Add everything as a list"), style = T.subheadline.semibold().color(NM.burgundy), modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** «Часто ешь, но в холодильнике нет»: личная память, затем дневник за 3 недели. */
private fun suggestions(store: AppStore): List<Food> {
    val data = store.data
    val have = data.pantry.map { it.name }.toSet()
    val listed = data.shopping.toSet()
    val since = addDays(now(), -21)
    // в дневнике названия записаны на языке интерфейса — ищем продукт и по английскому, и по переводу
    val local = HashMap<String, String>()
    for (f in store.db.foods) local.putIfAbsent(N(f.name), f.name)
    val counts = HashMap<String, Int>()
    for (e in data.log) {
        if (e.date < since) continue
        val raw = e.name.substringBefore(" · ")
        val n = (if (store.db.byName[raw] != null) raw else local[raw]) ?: continue
        if (n in have || n in listed) continue
        counts[n] = (counts[n] ?: 0) + 1
    }
    val names = store.habits.shoppingSuggestions(have, data.shopping).toMutableList()
    for (e in counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })) if (e.key !in names) names.add(e.key)
    return names.take(8).mapNotNull { store.db.byName[it] }
}

@Composable
private fun FoodLabel(emoji: String, name: String, size: Dp = 22.dp, color: Color = NM.primary) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FoodIcon(emoji, name, size)
        Text(N(name), style = T.body.color(color), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Suggestion(f: Food, onClick: () -> Unit) {
    Row(
        Modifier.pressable(0.94f, Haptic.LIGHT, onClick = onClick).background(NM.burgundy.copy(alpha = 0.08f), Capsule)
            .border(1.dp, NM.burgundy.copy(alpha = 0.18f), Capsule).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FoodIcon(f.emoji, f.name, 18.dp)
        Text(N(f.name), style = T.subheadline.color(NM.burgundy), maxLines = 1, softWrap = false)
        SfIcon("plus", NM.burgundy, 12.dp)
    }
}

@Composable
private fun HomeBanner(store: AppStore, names: List<String>) {
    val money = names.sumOf { store.price(store.db.byName[it]?.category ?: "") }
    FormSection(fill = NM.warnOrange.copy(alpha = 0.12f)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Emoji("🏠", 22.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(L("{0} already at home", Lp(names.size, "product|products")), style = T.subheadline.semibold())
                Text(L("Check before buying — skipping them saves about {0} and keeps food out of the bin.", Money(money)), style = T.caption.color(NM.secondary))
                Box(Modifier.pressable(0.94f, Haptic.LIGHT) { store.removeShoppingAtHome() }.background(NM.warnOrange, Capsule).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(L("Remove from the list"), style = T.caption.semibold().color(Color.White))
                }
            }
        }
    }
}

@Composable
private fun ShoppingRow(store: AppStore, n: String, h: ShopHint, divider: Boolean) {
    Column(Modifier.fillMaxWidth().background(NM.cell)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.pressable(0.8f) { store.buy(n) }) { SfIcon("circle", NM.burgundy, 23.dp, description = L("Bought")) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                FoodLabel(store.db.byName[n]?.emoji ?: "🛒", n)
                if (h.homeQty > 0) Text(L("🏠 At home: ×{0} · {1}", h.homeQty, daysText(h.homeDays ?: 0)), style = T.caption.semibold().color(NM.warnOrange))
                if (h.wasted > 0) Text(L("🗑️ Thrown away {0} lately — take a smaller pack", Lp(h.wasted, "time|times")), style = T.caption.color(NM.secondary))
            }
        }
        if (divider) Box(Modifier.padding(start = 49.dp).fillMaxWidth().height(0.5.dp).background(NM.separator))
    }
}

private fun daysText(d: Int): String = when (d) {
    0 -> L("Use today!")
    1 -> L("Expires tomorrow")
    else -> L("{0} left", Lp(d, "day|days"))
}
