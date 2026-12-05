package kz.innotech.nutrimate.droid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.Food
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.PackInfo
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Chip
import kz.innotech.nutrimate.droid.ui.theme.Detent
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.glass
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold

private val suggestions = listOf("Kurt", "Baursaks", "Kazy", "Shubat", "Kumys", "Irimshik", "Milk", "Eggs", "Banana", "Chicken Breast", "Tomato", "Bread")

/** Сначала то, что человек часто добавляет (внутри равных — порядок поиска). */
fun searchResults(store: AppStore, query: String, category: String?): List<Food> {
    val found = store.db.search(query, category)
    val score = store.habits.scores()
    if (score.isEmpty() || found.isEmpty()) return found
    val q = query.trim().lowercase()
    val exact = found.filter { it.name.lowercase() == q || N(it.name).lowercase() == q }
    val exactNames = exact.map { it.name }.toSet()
    val rest = found.filter { it.name !in exactNames }
    return exact + rest.filter { it.name in score }.sortedByDescending { score[it.name] } + rest.filter { it.name !in score }
}

/** Вкладка «＋ Добавить». `close` != null — открыта листом (с кнопкой «Готово»). */
@Composable
fun SearchScreen(initialQuery: String = "", close: (() -> Unit)? = null) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current
    val searching = query.isNotEmpty() || category != null
    // тяжёлый поиск — только когда меняется запрос, категория или память
    val results = remember(query, category, store.data.memory) { if (searching) searchResults(store, query, category) else emptyList() }

    fun pick(c: String?) {
        category = if (category == c) null else c
    }

    fun addSheet(f: Food) = sheets.show { c -> AddFoodSheet(f, c) }

    LargeTitleScreen(
        if (close != null) L("Search") else L("Add products"), inSheet = close != null,
        actions = if (close != null) ({ BarText(L("Done"), true, close) }) else null,
    ) {
        item(key = "field") {
            Row(
                Modifier.fillMaxWidth().background(NM.glassFill, rounded(18.dp)).border(1.dp, NM.paper.copy(alpha = 0.85f), rounded(18.dp)).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SfIcon("magnifyingglass", NM.burgundy, 19.dp)
                PlainField(
                    query, { query = it }, L("Search {0} products…", store.db.foods.size), Modifier.weight(1f),
                    keyboard = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false, capitalization = KeyboardCapitalization.None),
                    actions = androidx.compose.foundation.text.KeyboardActions(onSearch = { focus.clearFocus() }),
                )
                if (query.isNotEmpty()) Box(Modifier.pressable(1f) { query = "" }) { SfIcon("xmark.circle.fill", NM.secondary, 19.dp) }
            }
        }
        item(key = "cats") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(L("All"), category == null, Modifier.pressable(0.95f, Haptic.SELECTION) { category = null })
                for (c in store.db.categories) Chip("${FoodDB.catEmoji[c] ?: "🍽️"} ${N(c)}", category == c, Modifier.pressable(0.95f, Haptic.SELECTION) { pick(c) })
            }
        }
        if (!searching) {
            item(key = "quick") { QuickAddCard() }
            item(key = "usual") {
                val usual = store.habits.frequent(10).mapNotNull { store.db.byName[it] }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SectionTitle(if (usual.size >= 4) L("You often add") else L("Popular in Almaty 🇰🇿"))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (f in if (usual.size >= 4) usual else suggestions.mapNotNull { store.db.byName[it] }) {
                            Chip("${f.emoji} ${N(f.name)}  ＋", modifier = Modifier.pressable(0.95f) { store.add(f, storage = store.habits.usualStorage(f.name)) })
                        }
                    }
                }
            }
            item(key = "catTitle") { SectionTitle(L("Categories")) }
            item(key = "grid") {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = maxOf(1, ((maxWidth + 10.dp) / 110.dp).toInt())
                    val cell = (maxWidth - 10.dp * (columns - 1)) / columns - 0.5.dp // запас на округление пикселей, иначе колонка переносится
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), maxItemsInEachRow = columns) {
                        for (c in store.db.categories) {
                            Column(
                                Modifier.width(cell).pressable(0.96f, Haptic.SELECTION) { pick(c) }.glass(18.dp).padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Emoji(FoodDB.catEmoji[c] ?: "🍽️", 34.dp, Modifier.height(41.dp))
                                Text(N(c), style = T.caption.semibold().color(NM.burgundy), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${store.db.countByCategory[c] ?: 0}", style = T.caption2.color(NM.secondary))
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "count") {
                Text(
                    if (results.isEmpty()) L("Nothing found 🤔 Try another word.") else L("{0} found", results.size),
                    style = (if (results.isEmpty()) T.body else T.caption).color(NM.secondary),
                )
            }
            items(results, key = { it.name }) { f ->
                FoodRow(
                    f, store.count(f.name), onAdd = { store.add(f) }, onRemove = { store.decrementAny(f.name) },
                    modifier = Modifier.pressable(
                        1f,
                        onLongClick = {
                            sheets.menu(
                                N(f.name),
                                listOf(
                                    ActionItem(L("Add to fridge"), icon = "refrigerator.fill") { store.add(f) },
                                    ActionItem(L("Log as eaten…"), icon = "fork.knife") { sheets.show(Detent.Height(330.dp)) { c -> LogFoodSheet(f, c) } },
                                    ActionItem(L("Add to shopping list"), icon = "cart.fill") { store.addShopping(listOf(f.name)) },
                                ),
                            )
                        },
                    ) { addSheet(f) },
                )
            }
        }
    }
}

/** Вход в «список или чек»: бордовая карточка. */
@Composable
private fun QuickAddCard() {
    val sheets = LocalSheets.current
    Row(
        Modifier.fillMaxWidth().pressable(0.98f) { sheets.show { close -> ListAddSheet(close) } }
            .background(Brush.linearGradient(listOf(NM.brandLight, NM.brand)), rounded(20.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(44.dp).background(Color.White.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) { SfIcon("doc.text.viewfinder", NM.cream, 24.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(L("Add a list"), style = T.headline.color(NM.cream))
            Text(L("Type \"2 eggs, milk, bread\" — everything goes in at once"), style = T.caption.color(NM.cream.copy(alpha = 0.8f)))
        }
        SfIcon("chevron.right", NM.cream.copy(alpha = 0.7f), 14.dp)
    }
}

@Composable
fun FoodRow(food: Food, count: Int, onAdd: () -> Unit, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().glass(16.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EmojiBadge(food.emoji, food.name, 42.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(N(food.name), style = T.body.semibold().color(NM.burgundy))
            Text(L("{0} kcal · keeps {1} · {2}", food.kcal, FoodDB.shelfText(food.shelf), FoodDB.defaultStorage(food).emoji), style = T.caption.color(NM.secondary))
        }
        if (count > 0) {
            Row(Modifier.background(NM.brand, Capsule), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).pressable(0.85f, onClick = onRemove), contentAlignment = Alignment.Center) { SfIcon("minus", NM.cream, 18.dp, description = L("One less")) }
                Text(PackInfo.of(food).countText(count), style = T.subheadline.bold().color(NM.cream).copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 26.dp))
                Box(Modifier.size(38.dp).pressable(0.85f, onClick = onAdd), contentAlignment = Alignment.Center) { SfIcon("plus", NM.cream, 18.dp, description = L("One more")) }
            }
        } else {
            Box(Modifier.size(40.dp).pressable(0.7f, onClick = onAdd).background(NM.brand, CircleShape), contentAlignment = Alignment.Center) {
                SfIcon("plus", NM.cream, 19.dp, description = L("Add {0}", N(food.name)))
            }
        }
    }
}
