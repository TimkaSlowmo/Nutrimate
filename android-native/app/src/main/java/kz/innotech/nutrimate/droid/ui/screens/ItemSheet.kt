package kz.innotech.nutrimate.droid.ui.screens

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.PantryGroup
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.data.UnitKind
import kz.innotech.nutrimate.droid.data.daysBetween
import kz.innotech.nutrimate.droid.data.localDate
import kz.innotech.nutrimate.droid.data.now
import kz.innotech.nutrimate.droid.data.packInfo
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.FreshBar
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Карточка продукта: количество −/＋, партии, срок, место, «съел», заморозить, поделиться, выбросить. */
@Composable
fun ItemSheet(key: String, close: () -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val live = store.group(key)
    var last by remember { mutableStateOf(live) }
    if (live != null) last = live
    // продукт кончился или переехал — закрываемся (пока идёт анимация, показываем последнее состояние)
    LaunchedEffect(live == null) { if (live == null) close() }
    val g: PantryGroup = last ?: return
    val id = g.first.id
    var grams by remember { mutableIntStateOf(g.defaultGrams) }

    SheetScaffold(trailing = { BarText(L("Done"), true, close) }, background = { LiveBackground() }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmojiBadge(g.emoji, g.name, 96.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(N(g.name), style = T.title.bold().color(NM.burgundy), textAlign = TextAlign.Center)
                val recipe = if (g.isLeftover) store.db.recipeByName[g.name] else null
                Text(
                    if (recipe != null) L("🥡 Leftovers · {0} kcal / portion", recipe.kcal) else L("{0} · {1} kcal / 100 g", N(g.category), g.kcal),
                    style = T.body.color(NM.secondary), textAlign = TextAlign.Center,
                )
            }

            // Количество: одинаковые продукты сложены в одну строку
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(L("Quantity"), style = T.headline.color(NM.burgundy))
                        Text(
                            if (g.batches.size > 1) L("{0} · oldest goes first", Lp(g.batches.size, "batch|batches")) else amountHint(g),
                            style = T.caption.color(NM.secondary),
                        )
                        val info = g.packInfo
                        if (info.choices.isNotEmpty()) {
                            Row(
                                Modifier.padding(top = 4.dp).pressable(0.95f) {
                                    sheets.menu(L("Pack size"), info.choices.map { v -> ActionItem(info.sizeText(v)) { store.setPack(id, v) } })
                                }.background(NM.burgundy.copy(alpha = 0.09f), Capsule).padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                SfIcon("scalemass", NM.burgundy, 16.dp, description = L("Pack size"))
                                Text(info.sizeText(), style = T.subheadline.semibold().color(NM.burgundy))
                            }
                        }
                    }
                    QtyButton("minus", L("One less")) { store.decrement(key) }
                    FitText(g.packInfo.countText(g.qty), T.title2.bold().color(NM.burgundy), Modifier.widthIn(min = 52.dp, max = 96.dp), 0.6f, TextAlign.Center)
                    QtyButton("plus", L("One more")) { store.increment(key) }
                }
            }

            GlassCard(spacing = 8.dp) {
                Text(g.status, style = T.headline.color(NM.freshness(g.daysLeft)))
                FreshBar(g.fresh, NM.freshness(g.daysLeft))
                if (g.batches.size > 1) for (b in g.batches) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("📦 ${b.packInfo.countText(b.qty)}", style = T.subheadline.semibold())
                        Text(b.status, style = T.subheadline.color(NM.freshness(b.daysLeft)))
                    }
                }
                OpenRow(g, close)
                BestBefore(if (g.batches.size > 1) L("Oldest batch best before") else L("Best before"), g.first.expiry) { store.setExpiry(id, it) }
                Segmented(StorageKind.entries.map { it to "${it.emoji} ${L(it.key)}" }, g.storage) { s ->
                    if (s != g.storage) { close(); store.move(id, s) } // строка переехала (и могла сложиться с другой)
                }
            }

            GlassCard(spacing = 10.dp) {
                Text(L("I ate some"), style = T.headline.color(NM.burgundy))
                Stepper(L("{0} g · {1} kcal", grams, g.kcal * grams / 100), grams, 10..2000, 10) { grams = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    SoftButton(L("Ate a part")) { store.eat(id, grams, false) }
                    PrimaryButton(if (g.qty > 1) L("Finished 1") else L("Finished it"), Modifier.weight(1f)) {
                        val lastOne = g.qty <= 1
                        if (lastOne) close()
                        store.eat(id, grams, true)
                    }
                }
            }

            // равные плитки «иконка над подписью»
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (g.storage != StorageKind.FREEZER && FoodDB.canFreeze(g.food)) {
                    ActionTile(if (g.qty > 1) L("Freeze all") else L("Freeze"), "snowflake", Modifier.weight(1f)) { close(); store.freeze(id) }
                }
                ActionTile(if (g.qty > 1) L("Share 1") else L("Share"), "hand.raised.fill", Modifier.weight(1f)) {
                    if (g.qty <= 1) close()
                    store.share(id)
                }
                ActionTile(if (g.qty > 1) L("Bin 1") else L("Bin"), "trash", Modifier.weight(1f)) {
                    askWasteReason(sheets) { reason ->
                        if (g.qty <= 1) close()
                        store.throwAway(id, reason)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 50.dp).pressable(0.97f) { close(); store.delete(id) }.background(NM.red, rounded(16.dp)),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("xmark.bin.fill", Color.White, 20.dp, Modifier.padding(end = 8.dp))
                Text(L("Delete"), style = T.headline.color(Color.White))
            }
            Text(L("Delete removes it without any statistics. You can undo."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
        }
    }
}

/** «1 уп. = 1 кг», «1 шт. ≈ 60 г» */
private fun amountHint(g: PantryGroup): String {
    val i = g.packInfo
    val one = if (i.unit == UnitKind.PIECE || i.unit == UnitKind.PORTION || i.unit == UnitKind.BUNCH) "≈ " + i.sizeText() else "= " + i.sizeText()
    return "${i.countText(1)} $one"
}

/** «Открыл(а)»: после вскрытия срок короче — молоко ~5 дней, консервы 3, сок неделя. */
@Composable
private fun OpenRow(g: PantryGroup, close: () -> Unit) {
    val store = LocalStore.current
    val o = g.opened
    if (o != null) {
        val ago = daysBetween(o, now())
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SfIcon("lock.open.fill", NM.warnOrange, 18.dp)
            Text(if (ago <= 0) L("Opened today") else L("Opened {0} ago", Lp(ago, "day|days")), style = T.subheadline.semibold(), modifier = Modifier.weight(1f))
            FoodDB.openedRule(g.food)?.let { Text(L("keeps ~{0} once open", Lp(it, "day|days")), style = T.caption.color(NM.secondary)) }
        }
    } else if (g.storage != StorageKind.FREEZER && !g.isLeftover) {
        val d = FoodDB.openedDays(g.food, g.daysLeft) ?: return
        Row(
            Modifier.fillMaxWidth().pressable(0.98f) { close(); store.open(g.first.id) } // открытая штука стала своей строкой
                .background(NM.burgundy.copy(alpha = 0.07f), rounded(14.dp)).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SfIcon("lock.open", NM.burgundy, 20.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(if (g.qty > 1) L("I opened one") else L("I opened it"), style = T.subheadline.bold().color(NM.burgundy))
                Text(L("Once open it keeps ~{0} — I'll shorten the date", Lp(d, "day|days")), style = T.caption.color(NM.secondary))
            }
            SfIcon("chevron.right", NM.burgundy.copy(alpha = 0.4f), 12.dp)
        }
    }
}

/** DatePicker(.date) в компактном виде: подпись и капсула с датой, по нажатию — календарь. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BestBefore(label: String, value: Long, onChange: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val locale = AppLang.current.locale
    val text = localDate(value).format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMyyyy"), locale))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = T.body, modifier = Modifier.weight(1f))
        Box(Modifier.pressable(1f) { open = true }.background(NM.burgundy.copy(alpha = 0.08f), rounded(8.dp)).padding(horizontal = 11.dp, vertical = 6.dp)) {
            Text(text, style = T.body.color(NM.burgundy), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = localDate(value).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                BarText(L("Done"), true) {
                    state.selectedDateMillis?.let { ms ->
                        val day = java.time.Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        onChange(day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                    }
                    open = false
                }
            },
            dismissButton = { BarText(L("Cancel")) { open = false } },
        ) { DatePicker(state, showModeToggle = false) }
    }
}

@Composable
private fun ActionTile(title: String, icon: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.heightIn(min = 62.dp).pressable(0.94f, onClick = onClick).background(NM.burgundy.copy(alpha = 0.09f), rounded(18.dp)).padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
    ) {
        SfIcon(icon, NM.burgundy, 20.dp)
        Text(title, style = T.caption.semibold().color(NM.burgundy), maxLines = 2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun QtyButton(icon: String, label: String, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).pressable(0.9f, onClick = onClick).background(NM.burgundy.copy(alpha = 0.09f), CircleShape), contentAlignment = Alignment.Center) {
        SfIcon(icon, NM.burgundy, 19.dp, description = label)
    }
}
