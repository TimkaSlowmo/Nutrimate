package kz.innotech.nutrimate.droid.ui.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Medal
import kz.innotech.nutrimate.droid.data.MemorySummary
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.Detent
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.FormRow
import kz.innotech.nutrimate.droid.ui.theme.FormSection
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.StepperButtons
import kz.innotech.nutrimate.droid.ui.theme.SwipeAction
import kz.innotech.nutrimate.droid.ui.theme.SwipeRow
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.semibold

@Composable
private fun PlainBackground() = Box(Modifier.fillMaxSize().background(NM.appBackground))

private fun formFill() = NM.paper.copy(alpha = 0.6f)

/** Вес из строки поля: 25…300 кг, запятая или точка. */
internal fun parseWeight(s: String): Double? = s.replace(",", ".").trim().toDoubleOrNull()?.takeIf { it > 25 && it < 300 }

// ── Редактирование профиля ──

@Composable
internal fun EditProfileView(onBack: () -> Unit, openActivity: () -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val focus = LocalFocusManager.current
    var newWeight by rememberSaveable { mutableStateOf("") }
    DisposableEffect(Unit) {
        onDispose {
            val n = store.data.profile.name.trim()
            store.updateProfile { it.copy(name = n.ifEmpty { "Friend" }) }
        }
    }
    fun log() {
        val kg = parseWeight(newWeight) ?: return
        store.addWeight(kg)
        newWeight = ""
        focus.clearFocus()
    }
    InlineScreen(L("Edit profile"), onBack, background = { PlainBackground() }, spacing = 28.dp) {
        item(key = "avatar") {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.pressable(1f, Haptic.LIGHT) { sheets.show(Detent.Medium) { c -> AvatarPicker(c) } }.padding(top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AvatarView(84.dp)
                    Text(L("Change avatar"), style = T.footnote.semibold().color(NM.burgundy))
                }
            }
        }
        item(key = "name") {
            FormSection(header = L("Name"), fill = formFill()) {
                FormRow(divider = false) {
                    PlainField(
                        store.data.profile.name, { v -> store.updateProfile { it.copy(name = v) } }, L("Your name"), Modifier.weight(1f),
                        keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        actions = KeyboardActions(onDone = { focus.clearFocus() }),
                    )
                }
            }
        }
        item(key = "body") {
            val p = store.data.profile
            FormSection(header = L("Body"), fill = formFill()) {
                FormRow {
                    Segmented(listOf(true to L("Male"), false to L("Female")), p.isMan) { v -> store.updateProfile { it.copy(isMan = v) } }
                }
                FormRow {
                    Text(L("Age"), style = T.body, modifier = Modifier.weight(1f))
                    Text("${p.age}", style = T.body.bold().color(NM.burgundy))
                    StepperButtons(p.age, 10..100) { v -> store.updateProfile { it.copy(age = v) } }
                }
                FormRow(divider = false) {
                    Text(L("Height"), style = T.body, modifier = Modifier.weight(1f))
                    Text(L("{0} cm", p.height.toInt()), style = T.body.bold().color(NM.burgundy))
                    StepperButtons(p.height.toInt(), 120..220) { v -> store.updateProfile { it.copy(height = v.toDouble()) } }
                }
            }
        }
        item(key = "weight") {
            FormSection(header = L("Weight"), footer = L("Log your weight once a week — Nutrik keeps the history and the trend."), fill = formFill()) {
                FormRow {
                    Text(L("Current"), style = T.body, modifier = Modifier.weight(1f))
                    Text(L("{0} kg", f1(store.data.profile.weight)), style = T.body.bold().color(NM.burgundy))
                }
                val chart = store.data.weights.size > 1
                FormRow(divider = chart) {
                    PlainField(
                        newWeight, { newWeight = it }, L("New weight, kg"), Modifier.weight(1f),
                        keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                        actions = KeyboardActions(onDone = { if (parseWeight(newWeight) != null) log() else focus.clearFocus() }),
                    )
                    SoftButton(L("Log"), Modifier.alpha(if (parseWeight(newWeight) != null) 1f else 0.5f)) { log() }
                }
                if (chart) FormRow(divider = false) { WeightChart(store.data.weights, Modifier.padding(vertical = 4.dp)) }
            }
        }
        item(key = "goal") {
            val p = store.data.profile
            FormSection(header = L("Activity & goal"), footer = L("Base metabolism {0} kcal × activity, ± goal. Losing never goes below your base metabolism.", p.bmr), fill = formFill()) {
                FormRow(onClick = openActivity) {
                    Text(L("Activity"), style = T.body)
                    Text(
                        L(Profile.activityTitles[p.activity.coerceIn(0, 4)]), style = T.body.color(NM.secondary), maxLines = 1,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.weight(1f),
                    )
                    SfIcon("chevron.right", NM.tertiary, 13.dp)
                }
                FormRow {
                    Segmented(listOf(-1 to L("Lose"), 0 to L("Keep"), 1 to L("Gain")), p.goal) { v -> store.updateProfile { it.copy(goal = v) } }
                }
                FormRow(divider = false) {
                    Text(L("Daily goal"), style = T.body, modifier = Modifier.weight(1f))
                    AnimatedContent(store.targetCalories, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "kcal") { k ->
                        Text(L("{0} kcal", k), style = T.body.bold().color(NM.burgundy))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActivityPickerView(onBack: () -> Unit) {
    val store = LocalStore.current
    InlineScreen(L("Activity"), onBack, background = { PlainBackground() }) {
        item(key = "list") {
            FormSection(Modifier.padding(top = 10.dp), fill = formFill()) {
                Profile.activityTitles.forEachIndexed { i, t ->
                    FormRow(divider = i != Profile.activityTitles.lastIndex, onClick = { store.updateProfile { it.copy(activity = i) }; onBack() }) {
                        Text(L(t), style = T.body, modifier = Modifier.weight(1f))
                        if (store.data.profile.activity == i) SfIcon("checkmark", NM.burgundy, 17.dp)
                    }
                }
            }
        }
    }
}

// ── Медали ──

/** Чёрно-белый вариант содержимого (.grayscale). */
private fun Modifier.grayscale(on: Boolean): Modifier = if (!on) this else drawWithContent {
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    drawIntoCanvas { c ->
        c.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        c.restore()
    }
}

@Composable
internal fun MedalsView(onBack: () -> Unit) {
    val store = LocalStore.current
    InlineScreen(L("Medals"), onBack, spacing = 12.dp) {
        item(key = "count") {
            Text(
                L("{0} of {1} unlocked", store.data.unlocked.size, Medal.all.size), style = T.subheadline.color(NM.secondary),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp),
            )
        }
        val rows = Medal.all.chunked(2)
        items(rows.size, key = { rows[it][0].id }) { r ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (m in rows[r]) {
                    val got = m.id in store.data.unlocked
                    GlassCard(Modifier.weight(1f).fillMaxHeight(), radius = 20.dp, padding = 12.dp) {
                        Column(
                            Modifier.fillMaxWidth().heightIn(min = 150.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        ) {
                            Emoji(m.emoji, 48.dp, Modifier.graphicsLayer { alpha = if (got) 1f else 0.35f }.grayscale(!got))
                            Text(L(m.title), style = T.subheadline.bold().color(if (got) NM.burgundy else NM.secondary), textAlign = TextAlign.Center)
                            Text(L(m.desc), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
                            if (got) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                PiIcon(Pi.seal, NM.freshGreen, 13.dp)
                                Text(L("Unlocked"), style = T.caption2.bold().color(NM.freshGreen))
                            }
                        }
                    }
                }
                if (rows[r].size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

// ── Нелюбимые продукты ──

@Composable
internal fun DislikesView(onBack: () -> Unit) {
    val store = LocalStore.current
    val list = store.data.dislikes
    InlineScreen(L("Skipped in recipes"), onBack, background = { PlainBackground() }) {
        item(key = "list") {
            FormSection(Modifier.padding(top = 10.dp), footer = if (list.isEmpty()) null else L("Swipe left to like a product again."), fill = formFill()) {
                if (list.isEmpty()) FormRow(divider = false) {
                    Text(L("Nothing here. When you throw food away because you didn't like it, recipes with it go to the end of the list."), style = T.body.color(NM.secondary))
                }
                list.forEachIndexed { i, d ->
                    key(d) {
                        SwipeRow(trailing = listOf(SwipeAction(L("Remove"), "trash", NM.red) { store.update { x -> x.copy(dislikes = x.dislikes.filter { it != d }) } })) {
                            FormRow(divider = i != list.lastIndex) {
                                Text("${store.db.byName[d]?.emoji ?: "🙅"} ${N(d)}", style = T.body)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── «Что я о тебе помню» ──

private fun memoryDetail(s: MemorySummary): String {
    val parts = mutableListOf<String>()
    if (s.added > 0) parts.add(L("added {0}", s.added))
    if (s.eaten > 0) parts.add(L("eaten {0}", s.eaten))
    if (s.cooked > 0) parts.add(L("cooked {0}", s.cooked))
    if (s.wasted > 0) parts.add(L("thrown away {0}", s.wasted))
    return parts.joinToString(" · ")
}

@Composable
internal fun MemoryScreen(onBack: () -> Unit) {
    val store = LocalStore.current
    var confirm by remember { mutableStateOf(false) }
    val memory = store.habits.summaries()
    InlineScreen(L("What I remember"), onBack, background = { PlainBackground() }, spacing = 0.dp) {
        item(key = "intro") {
            FormSection(Modifier.padding(top = 12.dp, bottom = 35.dp)) {
                FormRow(divider = false) {
                    Text(L("I learn what you add, eat, cook and throw away — to put your usual things first and suggest better amounts and dishes. It stays on this iPhone."), style = T.subheadline.color(NM.secondary))
                }
            }
        }
        if (memory.isEmpty()) {
            item(key = "empty") { FormSection { FormRow(divider = false) { Text(L("Nothing yet."), style = T.body.color(NM.secondary)) } } }
        } else {
            items(memory.size, key = { "m:" + memory[it].name }) { i ->
                val s = memory[i]
                val first = if (i == 0) 11.dp else 0.dp
                val last = if (i == memory.lastIndex) 11.dp else 0.dp
                Column(Modifier.animateItem().fillMaxWidth().background(NM.cell, RoundedCornerShape(first, first, last, last))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EmojiBadge(FoodDB.shared.byName[s.name]?.emoji ?: FoodDB.shared.recipeByName[s.name]?.emoji ?: "🍽️", s.name, 40.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(N(s.name), style = T.body.semibold().color(NM.burgundy))
                            Text(memoryDetail(s), style = T.caption.color(NM.secondary))
                        }
                        val forget = L("Forget {0}", N(s.name))
                        Box(Modifier.size(36.dp).pressable(0.9f, Haptic.LIGHT) { store.forget(s.name) }.semantics { contentDescription = forget }, contentAlignment = Alignment.Center) {
                            SfIcon("xmark", NM.burgundy.copy(alpha = 0.6f), 14.dp)
                        }
                    }
                    if (i != memory.lastIndex) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(NM.separator))
                }
            }
            item(key = "forget") {
                FormSection(Modifier.padding(top = 35.dp)) {
                    FormRow(divider = false, onClick = { confirm = true }) { Text(L("Forget everything"), style = T.body.color(NM.red)) }
                }
            }
        }
    }
    if (confirm) {
        IosAlert(
            L("Forget everything?"), L("Your fridge and diary stay. Only the habits are erased."), L("Forget everything"),
            onConfirm = { store.forgetAll() }, onDismiss = { confirm = false },
        )
    }
}
