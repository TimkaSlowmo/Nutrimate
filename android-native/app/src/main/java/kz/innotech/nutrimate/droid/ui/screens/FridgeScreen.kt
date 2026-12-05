package kz.innotech.nutrimate.droid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.PantryGroup
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.data.WasteReason
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.AppTab
import kz.innotech.nutrimate.droid.ui.LocalNav
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.notify.NotifyAskCard
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarIcon
import kz.innotech.nutrimate.droid.ui.theme.Chip
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.SheetController
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.SwipeAction
import kz.innotech.nutrimate.droid.ui.theme.SwipeRow
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable

@Composable
fun FridgeScreen() {
    val store = LocalStore.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    var filter by rememberSaveable { mutableStateOf<StorageKind?>(null) }
    val all = store.sortedPantry
    val items = all.filter { filter == null || it.storage == filter }

    LargeTitleScreen(
        L("My Fridge"), spacing = 0.dp, horizontal = 20.dp,
        actions = {
            BarIcon("doc.text.viewfinder", description = L("Add a list or receipt")) { sheets.show { c -> ListAddSheet(c) } }
            BarIcon("plus.circle.fill", 28.dp, description = L("Add products")) { nav.tab(AppTab.SEARCH) }
        },
    ) {
        item(key = "chips") {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 22.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(L("All · {0}", all.size), filter == null) { filter = null }
                for (s in StorageKind.entries) FilterChip("${s.emoji} ${L(s.key)} · ${all.count { it.storage == s }}", filter == s) { filter = s }
            }
        }
        if (items.isEmpty()) {
            item(key = "empty") {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NutrikView(NutrikMood.SAD, size = 110.dp)
                    Text(if (store.data.pantry.isEmpty()) L("Your fridge is empty") else L("Nothing here"), style = T.headline.color(NM.burgundy))
                    Text(L("Tap ＋ Add below to put in what you have."), style = T.subheadline.color(NM.secondary), textAlign = TextAlign.Center)
                    PrimaryButton(L("Add products")) { nav.tab(AppTab.SEARCH) }
                    if (store.data.pantry.isEmpty()) SoftButton(L("Add demo products")) { store.loadDemo() }
                }
            }
        } else {
            if (SmartNotify.shouldAsk(store.data)) item(key = "notifyAsk") { NotifyAskCard(Modifier.animateItem().padding(bottom = 22.dp)) }
            itemsIndexed(items, key = { _, g -> g.id }) { i, g ->
                val shape = RoundedCornerShape(
                    topStart = if (i == 0) 11.dp else 0.dp, topEnd = if (i == 0) 11.dp else 0.dp,
                    bottomStart = if (i == items.lastIndex) 11.dp else 0.dp, bottomEnd = if (i == items.lastIndex) 11.dp else 0.dp,
                )
                Column(Modifier.animateItem().clip(shape)) {
                    FridgeRow(g, sheets)
                    if (i != items.lastIndex) Box(Modifier.fillMaxWidth().background(NM.glassFill)) {
                        Box(Modifier.padding(start = 76.dp, end = 20.dp).fillMaxWidth().height(0.5.dp).background(NM.separator))
                    }
                }
            }
            item(key = "footer") {
                Text(L("Swipe right — ate it · swipe left — delete, bin or freeze. Tap for details."), style = T.caption.color(NM.secondary), modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun FilterChip(title: String, selected: Boolean, onClick: () -> Unit) {
    Chip(title, selected, Modifier.pressable(0.95f, Haptic.SELECTION, onClick = onClick))
}

fun askWasteReason(sheets: SheetController, onPick: (WasteReason) -> Unit) =
    sheets.actions(L("Why is it going in the bin?"), WasteReason.entries.map { r -> ActionItem(r.title) { onPick(r) } })

@Composable
private fun FridgeRow(g: PantryGroup, sheets: SheetController) {
    val store = LocalStore.current
    val id = g.first.id
    fun bin() = askWasteReason(sheets) { store.throwAway(id, it) }
    val trailing = buildList {
        add(SwipeAction(L("Delete"), "xmark.bin.fill", NM.red) { store.delete(id) })
        add(SwipeAction(L("Bin"), "trash", NM.badRed) { bin() })
        if (g.storage != StorageKind.FREEZER && FoodDB.canFreeze(g.food)) add(SwipeAction(L("Freeze"), "snowflake", NM.blue) { store.freeze(id) })
    }
    val leading = listOf(SwipeAction(if (g.qty > 1) L("Ate 1") else L("Ate it"), "fork.knife", NM.freshGreen) { store.eat(id, g.defaultGrams, true) })
    SwipeRow(leading, trailing) {
        Box(
            Modifier.fillMaxWidth().background(NM.glassFill).pressable(
                1f,
                onLongClick = {
                    sheets.menu(g.title, listOf(ActionItem(L("Delete"), true, "trash") { store.delete(id) }, ActionItem(L("Bin"), icon = "trash.slash") { bin() }))
                },
            ) { sheets.show { close -> ItemSheet(g.id, close) } }.padding(horizontal = 20.dp, vertical = 7.dp),
        ) { PantryRow(g) }
    }
}
