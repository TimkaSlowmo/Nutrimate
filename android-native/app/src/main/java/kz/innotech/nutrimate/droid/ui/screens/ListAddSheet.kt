package kz.innotech.nutrimate.droid.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kz.innotech.nutrimate.droid.data.BatchItem
import kz.innotech.nutrimate.droid.data.Food
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.PackInfo
import kz.innotech.nutrimate.droid.data.QuickAdd
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.Sf
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold

private data class FoundRow(val line: QuickAdd.Line, val food: Food)

private val clipboardIcon: ImageVector by lazy {
    ImageVector.Builder("clipboard", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            addPathNodes("M8,4.5 L6,4.5 C5,4.5 4.5,5 4.5,6 L4.5,20 C4.5,21 5,21.5 6,21.5 L18,21.5 C19,21.5 19.5,21 19.5,20 L19.5,6 C19.5,5 19,4.5 18,4.5 L16,4.5 M9,2.8 L15,2.8 L15,6.4 L9,6.4 Z M8.5,11 L15.5,11 M8.5,15.5 L15.5,15.5"),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
        )
    }.build()
}

/**
 * «Добавить списком» (QuickAddView.swift, текстовая часть): пишешь или вставляешь список (или текст чека) —
 * Нутрик находит каждый продукт (EN / RU / KK), количество и место; ничего не меняется, пока не нажмёшь «Добавить».
 */
@Composable
fun ListAddSheet(close: () -> Unit, initialText: String = "") {
    val store = LocalStore.current
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    var text by rememberSaveable { mutableStateOf(initialText) }
    var lines by remember { mutableStateOf(emptyList<QuickAdd.Line>()) }
    val chosen = remember { mutableStateMapOf<String, String>() }          // строка → продукт, выбранный вручную
    var off by remember { mutableStateOf(emptySet<String>()) }             // снятые галочки (по продукту)
    val qty = remember { mutableStateMapOf<String, Int>() }                // изменённое количество
    val place = remember { mutableStateMapOf<String, StorageKind>() }      // изменённое место

    LaunchedEffect(text) {
        if (text.isNotEmpty()) delay(250)
        val t = text
        val db = store.db
        lines = withContext(Dispatchers.Default) { QuickAdd.parse(t, db) }
    }

    val rows = buildList<FoundRow> {
        for (l in lines) {
            val f = chosen[l.source]?.let { store.db.byName[it] } ?: l.food ?: continue
            if (none { it.food == f }) add(FoundRow(l, f))
        }
    }
    val unknown = lines.filter { it.food == null && chosen[it.source] == null }
    fun count(r: FoundRow) = qty[r.food.name] ?: r.line.qty
    fun storage(f: Food) = place[f.name] ?: FoodDB.defaultStorage(f)
    val selected = rows.filter { it.food.name !in off }
    val units = selected.sumOf { count(it) }

    val headline = when {
        rows.isEmpty() && unknown.isEmpty() -> L("Type or paste your shopping list — I'll find every product!")
        rows.isEmpty() -> L("Hmm, I didn't recognize these. Pick a suggestion or write it differently.")
        else -> L("Found {0}. Check the amounts and tap Add 👇", Lp(rows.size, "product|products"))
    }

    SheetScaffold(L("Add a list or receipt"), leading = { BarText(L("Cancel"), onClick = close) }, background = { LiveBackground() }) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp).animateContentSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    NutrikSays(headline, if (rows.isEmpty()) NutrikMood.WAVE else NutrikMood.CHEER, size = 72.dp)

                    // ── ввод ──
                    GlassCard(spacing = 12.dp) {
                        Box(Modifier.fillMaxWidth().background(NM.paper.copy(alpha = 0.7f), rounded(14.dp))) {
                            BasicTextField(
                                text, { text = it },
                                Modifier.fillMaxWidth().heightIn(min = 112.dp, max = 196.dp).padding(start = 13.dp, top = 14.dp, bottom = 14.dp, end = 34.dp),
                                textStyle = T.body, cursorBrush = SolidColor(NM.burgundy),
                                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                                decorationBox = { inner ->
                                    Box {
                                        if (text.isEmpty()) Text(L("e.g. 2 eggs, milk, 3 bananas, bread"), style = T.body.color(NM.secondary.copy(alpha = 0.48f)))
                                        inner()
                                    }
                                },
                            )
                            if (text.isNotEmpty()) {
                                Box(
                                    Modifier.align(Alignment.TopEnd).pressable(0.85f) {
                                        text = ""; chosen.clear(); off = emptySet(); qty.clear(); place.clear()
                                    }.padding(8.dp),
                                ) { SfIcon("xmark.circle.fill", NM.secondary, 18.dp, description = L("Clear")) }
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().pressable(0.96f, Haptic.LIGHT) {
                                val clip = (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip
                                val s = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                                if (!s.isNullOrEmpty()) text = if (text.isEmpty()) s else text + "\n" + s
                                focus.clearFocus()
                            }.background(NM.burgundy.copy(alpha = 0.08f), rounded(14.dp)).padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(clipboardIcon, null, Modifier.size(22.dp), tint = NM.burgundy)
                            Text(L("Paste"), style = T.caption.semibold().color(NM.burgundy), maxLines = 1)
                        }
                    }

                    // ── найдено ──
                    if (rows.isNotEmpty()) {
                        GlassCard(spacing = 10.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(L("Found"), style = T.headline.color(NM.burgundy))
                                Box(Modifier.background(NM.brand, Capsule).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                    Text("${rows.size}", style = T.caption.bold().color(NM.cream))
                                }
                                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                                    Box(Modifier.pressable(1f, Haptic.SELECTION) { off = if (off.isEmpty()) rows.map { it.food.name }.toSet() else emptySet() }) {
                                        Text(if (off.isEmpty()) L("Uncheck all") else L("Check all"), style = T.caption.semibold().color(NM.burgundy))
                                    }
                                }
                            }
                            rows.forEachIndexed { i, r ->
                                androidx.compose.runtime.key(r.line.id) {
                                    FoundRowView(
                                        r, isOn = r.food.name !in off, n = count(r), storage = storage(r.food),
                                        onList = r.food.name in store.data.shopping,
                                        toggle = { off = if (r.food.name in off) off - r.food.name else off + r.food.name },
                                        exclude = { off = off + r.food.name },
                                        setQty = { qty[r.food.name] = it },
                                        setPlace = { place[r.food.name] = it },
                                        choose = { chosen[r.line.source] = it },
                                    )
                                }
                                if (i < rows.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(NM.separator.copy(alpha = 0.15f)))
                            }
                            Text(L("Tap the place icon to switch fridge / freezer / pantry. Hold a row if I picked the wrong product."), style = T.caption2.color(NM.secondary))
                        }
                    }

                    // ── не распознано ──
                    if (unknown.isNotEmpty()) {
                        GlassCard(spacing = 10.dp) {
                            Text(L("Didn't recognize"), style = T.headline.color(NM.burgundy))
                            for (l in unknown) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("“${l.source}”", style = T.subheadline.color(NM.secondary), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    if (l.suggestions.isEmpty()) {
                                        Text(L("Not in my food base — it won't be added."), style = T.caption2.color(NM.secondary))
                                    } else {
                                        Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(L("Maybe:"), style = T.caption.color(NM.secondary))
                                            for (s in l.suggestions) {
                                                Box(
                                                    Modifier.pressable(0.94f, Haptic.LIGHT) { chosen[l.source] = s.name }
                                                        .background(NM.glassFill, Capsule).border(1.dp, NM.burgundy.copy(alpha = 0.2f), Capsule)
                                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                                ) { Text("${s.emoji} ${N(s.name)}", style = T.caption.semibold().color(NM.burgundy), maxLines = 1, softWrap = false) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // ── кнопка ──
            Box(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(0f to NM.appBackground.copy(alpha = 0f), 0.5f to NM.appBackground.copy(alpha = 0.92f)))
                    .navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            ) {
                PrimaryButton(
                    if (units == 0) L("Nothing to add yet") else L("Add {0}", Lp(units, "product|products")),
                    enabled = units > 0, icon = Sf.icon("refrigerator.fill"),
                ) {
                    store.addBatch(selected.map { BatchItem(it.food, count(it), storage(it.food)) })
                    close()
                }
            }
        }
    }
}

@Composable
private fun FoundRowView(
    r: FoundRow, isOn: Boolean, n: Int, storage: StorageKind, onList: Boolean,
    toggle: () -> Unit, exclude: () -> Unit, setQty: (Int) -> Unit, setPlace: (StorageKind) -> Unit, choose: (String) -> Unit,
) {
    val sheets = LocalSheets.current
    val f = r.food
    fun menu() = sheets.menu(
        if (r.line.suggestions.isEmpty()) N(f.name) else L("Not this? Maybe:"),
        r.line.suggestions.map { s -> ActionItem("${s.emoji} ${N(s.name)}") { choose(s.name) } } +
            ActionItem(L("Don't add"), destructive = true, icon = "minus") { exclude() },
    )
    Row(
        Modifier.fillMaxWidth().graphicsLayer { alpha = if (isOn) 1f else 0.45f }.pressable(1f, onLongClick = { menu() }) {},
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.pressable(0.8f, Haptic.SELECTION, onClick = toggle)) {
            SfIcon(if (isOn) "checkmark.circle.fill" else "circle", if (isOn) NM.freshGreen else NM.secondary, 22.dp, description = if (isOn) L("Don't add") else L("Add"))
        }
        EmojiBadge(f.emoji, f.name, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(N(f.name), style = T.subheadline.semibold().color(NM.burgundy), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onList) Text(L("🛒 on your list"), style = T.caption2.semibold().color(NM.freshGreen), maxLines = 1)
                Text("“${r.line.source}”", style = T.caption2.color(NM.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val title = storage.title
        Box(
            Modifier.size(36.dp).pressable(0.85f) {
                sheets.menu(null, StorageKind.entries.map { k -> ActionItem("${k.emoji} ${k.title}") { setPlace(k) } })
            }.background(NM.burgundy.copy(alpha = 0.08f), CircleShape).semantics { contentDescription = title },
            contentAlignment = Alignment.Center,
        ) { Emoji(storage.emoji, 20.dp) }
        Row(Modifier.background(NM.burgundy.copy(alpha = 0.08f), Capsule), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(28.dp, 32.dp).pressable(0.8f, Haptic.SELECTION, enabled = n > 1) { setQty(maxOf(1, n - 1)) }, contentAlignment = Alignment.Center) {
                SfIcon("minus", NM.burgundy.copy(alpha = if (n > 1) 1f else 0.35f), 14.dp, description = L("One less"))
            }
            Text(
                PackInfo.of(f).countText(n), style = T.caption.bold().color(NM.burgundy).copy(fontFeatureSettings = "tnum"),
                maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 36.dp),
            )
            Box(Modifier.size(28.dp, 32.dp).pressable(0.8f, Haptic.SELECTION) { setQty(minOf(99, n + 1)) }, contentAlignment = Alignment.Center) {
                SfIcon("plus", NM.burgundy, 14.dp, description = L("One more"))
            }
        }
    }
}
