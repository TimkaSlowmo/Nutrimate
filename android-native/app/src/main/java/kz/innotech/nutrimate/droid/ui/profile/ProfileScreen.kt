package kz.innotech.nutrimate.droid.ui.profile

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kz.innotech.nutrimate.droid.data.AppAppearance
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Medal
import kz.innotech.nutrimate.droid.data.NutrikAI
import kz.innotech.nutrimate.droid.ui.nutrik.ChatScreen
import kz.innotech.nutrimate.droid.l10n.AppCurrency
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.notify.NotifySettingsView
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.Detent
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.Sans
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.Sf
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.glass
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.statusBarTop
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

/** Режим скриншотов: что открыть в профиле сразу (push = edit | medals | dislikes | memory | notify) и прокрутка вниз. */
object ProfileShot {
    var push by mutableStateOf<String?>(null)
    var scrollBottom by mutableStateOf(false)
}

/** Вкладка «Профиль» со своими «вложенными» экранами (NavigationStack в iOS). */
@Composable
fun ProfileScreen() {
    var path by rememberSaveable { mutableStateOf("") }
    val push = ProfileShot.push
    LaunchedEffect(push) {
        if (push != null) {
            path = push
            ProfileShot.push = null
        }
    }
    fun open(r: String) { path = if (path.isEmpty()) r else "$path/$r" }
    fun back() { path = path.substringBeforeLast('/', "") }
    BackHandler(enabled = path.isNotEmpty()) { back() }
    val holder = rememberSaveableStateHolder()
    AnimatedContent(
        path,
        transitionSpec = {
            val forward = targetState.length > initialState.length
            (slideInHorizontally(swiftSpring(0.4, 1.0)) { if (forward) it else -it / 3 } togetherWith
                slideOutHorizontally(swiftSpring(0.4, 1.0)) { if (forward) -it / 3 else it })
                .apply { targetContentZIndex = if (forward) 1f else -1f }
        },
        label = "profilePath",
    ) { p ->
        holder.SaveableStateProvider("p:$p") {
            when (p.substringAfterLast('/')) {
                "edit" -> EditProfileView(onBack = { back() }, openActivity = { open("activity") })
                "activity" -> ActivityPickerView(onBack = { back() })
                "medals" -> MedalsView(onBack = { back() })
                "dislikes" -> DislikesView(onBack = { back() })
                "memory" -> MemoryScreen(onBack = { back() })
                "notify" -> NotifySettingsView(onBack = { back() })
                else -> ProfileRoot { open(it) }
            }
        }
    }
}

/** Экран с маленьким заголовком по центру; панель получает фон, когда контент уходит под неё. */
@Composable
internal fun InlineScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    background: @Composable () -> Unit = { LiveBackground() },
    state: LazyListState = rememberLazyListState(),
    spacing: Dp = 18.dp,
    content: LazyListScope.() -> Unit,
) {
    val top = statusBarTop()
    val scrolled by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 8 } }
    val barAlpha by animateFloatAsState(if (scrolled) 1f else 0f, label = "bar")
    Box(Modifier.fillMaxSize().background(NM.appBackground)) {
        background()
        LazyColumn(
            Modifier.fillMaxSize().imePadding(), state = state,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 52.dp, bottom = LocalBottomBarPadding.current + 30.dp),
            verticalArrangement = Arrangement.spacedBy(spacing), content = content,
        )
        Box(Modifier.fillMaxWidth().height(top + 44.dp)) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = barAlpha }.background(NM.appBackground.copy(alpha = 0.95f)))
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(44.dp)) {
                if (onBack != null) {
                    Row(
                        Modifier.align(Alignment.CenterStart).pressable(1f, onClick = onBack).padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        SfIcon("chevron.left", NM.burgundy, 19.dp)
                        Text(L("Profile"), style = T.style(17f, 22f, FontWeight.Normal, Sans, NM.burgundy), maxLines = 1)
                    }
                }
                FitText(
                    title, T.style(17f, 22f, FontWeight.SemiBold, Sans),
                    Modifier.align(Alignment.Center).widthIn(max = 200.dp), minScale = 0.75f, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ProfileRoot(open: (String) -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val context = LocalContext.current
    val state = rememberLazyListState()
    var confirmErase by remember { mutableStateOf(false) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?" }
    val scrollBottom = ProfileShot.scrollBottom
    LaunchedEffect(scrollBottom) {
        if (scrollBottom) {
            delay(600)
            state.scrollToItem((state.layoutInfo.totalItemsCount - 1).coerceAtLeast(0), 10_000)
            ProfileShot.scrollBottom = false
        }
    }

    InlineScreen(L("Profile"), state = state) {
        item(key = "header") { Header(onAvatar = { sheets.show(Detent.Medium) { c -> AvatarPicker(c) } }, onEdit = { open("edit") }) }
        item(key = "stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${store.data.stats.rescued}", L("products\nsaved"), "🦸", Modifier.weight(1f))
                StatTile("${store.streakDays}", L("days without\nwaste"), "🌱", Modifier.weight(1f))
                StatTile(Money(store.data.stats.rescuedMoney), L("money\nsaved"), "💰", Modifier.weight(1f))
            }
        }
        item(key = "medals") { MedalsStrip { open("medals") } }
        item(key = "body") {
            val p = store.data.profile
            SettingsGroup(L("Body & goal")) {
                SettingsRow(Pi.gauge, Color(0xFFD84315), L("Body dashboard"), L("BMI {0}", f1(p.bmi)), p.bmiCategory.zoneColor()) { sheets.show { c -> BodyScreen(c) } }
                RowDivider()
                SettingsRow(Sf.icon("flame.fill"), NM.warnOrange, L("Daily goal"), L("{0} kcal", store.targetCalories)) { open("edit") }
                RowDivider()
                SettingsRow(Sf.icon("scale.mass.fill"), Color(0xFF5E35B1), L("Weight"), L("{0} kg", f1(p.weight))) { open("edit") }
            }
        }
        item(key = "progress") {
            val w = store.challenges
            SettingsGroup(L("Progress")) {
                SettingsRow(Pi.chart, NM.brandLight, L("Weekly report"), L("score {0}", WeekStats(store).score)) { sheets.show { c -> WeekReportScreen(c) } }
                RowDivider()
                SettingsRow(Pi.target, Color(0xFFC2185B), L("Weekly challenges"), "${w.doneCount}/${w.items.size}") { sheets.show { c -> ChallengesScreen(c) } }
                RowDivider()
                SettingsRow(Pi.leaf, NM.freshGreen, L("Eco impact"), L("{0} kg CO₂", f1(store.co2))) { sheets.show { c -> EcoImpactScreen(c) } }
                RowDivider()
                SettingsRow(Pi.medal, Color(0xFFF9A825), L("Medals"), "${store.data.unlocked.size}/${Medal.all.size}") { open("medals") }
            }
        }
        item(key = "nutrik") {
            SettingsGroup(L("Nutrik")) {
                SettingsRow(Sf.icon("bubble.left.and.bubble.right.fill"), Color(0xFF1E88E5), L("Chat with Nutrik")) { sheets.show { c -> ChatScreen(c) } }
                RowDivider()
                SettingsToggle(
                    Sf.icon("sparkles"), Color(0xFF8E24AA), L("Smart Nutrik (online AI)"),
                    // у Android-версии нет распознавания фото — подпись без него, чтобы не обещать лишнего
                    if (NutrikAI.isConfigured) L("Free AI answers in chat. AI answers can be wrong. Sends only your name, fridge, today's kcal and the last messages.")
                    else L("AI answers can be wrong. The AI server isn't connected yet — Nutrik answers offline for now."),
                    store.data.smartNutrik,
                ) { v -> store.update { it.copy(smartNutrik = v) } }
                RowDivider()
                SettingsToggle(Pi.paw,Color(0xFF6D4C41), L("Nutrik reacts"), L("Runs in when you eat, cook, freeze or bin food"), store.data.nutrikBuddy) { v -> store.update { it.copy(nutrikBuddy = v) } }
                RowDivider()
                SettingsRow(Pi.thumbDown, Color(0xFF757575), L("Skipped in recipes"), if (store.data.dislikes.isEmpty()) L("none") else "${store.data.dislikes.size}") { open("dislikes") }
                RowDivider()
                SettingsRow(Pi.brain, Color(0xFF00695C), L("What I remember")) { open("memory") }
                RowDivider()
                SettingsRow(Pi.cap, Color(0xFF00897B), L("Replay tutorial"), chevron = false) { store.replayTutorial() }
            }
        }
        item(key = "appearance") {
            SettingsGroup(L("Appearance")) {
                val a = store.data.appearance
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val icon = when (a) { AppAppearance.LIGHT -> "sun.max.fill"; AppAppearance.DARK -> "moon.stars.fill"; AppAppearance.SYSTEM -> "iphone" }
                    SettingsIcon(Sf.icon(icon), Color(0xFF5E35B1))
                    FitText(L("Theme"), T.body, Modifier.weight(1f), minScale = 0.8f)
                    Segmented(AppAppearance.entries.map { it to it.title }, a, Modifier.widthIn(max = 230.dp).weight(2.4f)) { v -> store.update { it.copy(appearance = v) } }
                }
            }
        }
        item(key = "language") {
            SettingsGroup(L("Language & currency")) {
                val lang = store.data.language
                PressRow({
                    sheets.menu(L("Language"), AppLang.entries.map { l -> ActionItem("${l.flag} ${l.native}", icon = if (l == lang) "checkmark" else null) { store.update { it.copy(language = l) } } })
                }) {
                    SettingsIcon(Sf.icon("globe"), Color(0xFF3949AB))
                    FitText(L("App language"), T.body, Modifier.weight(1f), minScale = 0.8f)
                    Text("${lang.flag} ${lang.native}", style = T.subheadline.color(NM.secondary), maxLines = 1)
                    PiIcon(Pi.upDown, NM.tertiary, 15.dp)
                }
                RowDivider()
                val cur = store.data.effectiveCurrency
                PressRow({
                    sheets.menu(L("Currency"), AppCurrency.entries.map { c -> ActionItem("${c.symbol}  ${c.title}", icon = if (c == cur) "checkmark" else null) { store.update { it.copy(currency = c) } } })
                }) {
                    SettingsIcon(Pi.banknote, Color(0xFF2E7D32))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        FitText(L("Currency"), T.body, minScale = 0.8f)
                        Text(L("Money saved and at risk — approximate"), style = T.caption.color(NM.secondary), maxLines = 2)
                    }
                    Text("${cur.symbol} ${cur.title}", style = T.subheadline.color(NM.secondary), maxLines = 1)
                    PiIcon(Pi.upDown, NM.tertiary, 15.dp)
                }
            }
        }
        item(key = "notifications") {
            SettingsGroup(L("Notifications")) {
                SettingsRow(Sf.icon("bell.badge.fill"), NM.badRed, L("Smart notifications"), if (store.data.notifications) L("on") else L("off")) { open("notify") }
            }
        }
        item(key = "data") {
            SettingsGroup(L("Data"), footer = L("Everything is saved on this iPhone automatically. Reinstalling the app on top keeps your data.")) {
                SettingsRow(Pi.basket, Color(0xFF7CB342), L("Add demo products"), chevron = false) { store.loadDemo() }
                RowDivider()
                SettingsRow(Pi.trashFill, NM.badRed, L("Erase all data"), titleColor = NM.badRed, chevron = false) { confirmErase = true }
            }
        }
        item(key = "about") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("NutriMate Pro · Android v$version", style = T.footnote.bold().color(NM.burgundy.copy(alpha = 0.7f)))
                Text(L("CEE 181 «Fostering Sustainability in Almaty» — fighting food waste. Prof. Alberto Frigerio."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
            }
        }
    }
    if (confirmErase) {
        IosAlert(
            L("Erase all data?"), L("Fridge, diary, weight, shopping list and medals will be deleted. This cannot be undone."),
            L("Erase"), onConfirm = { store.eraseAll() }, onDismiss = { confirmErase = false },
        )
    }
}

@Composable
private fun Header(onAvatar: () -> Unit, onEdit: () -> Unit) {
    val store = LocalStore.current
    val lv = store.level
    GlassCard(radius = 28.dp, padding = 18.dp, spacing = 12.dp, horizontalAlignment = Alignment.CenterHorizontally) {
        val change = L("Change avatar")
        Box(Modifier.pressable(1f, Haptic.LIGHT, onClick = onAvatar).semantics { contentDescription = change }) {
            AvatarView(104.dp)
            Box(
                Modifier.align(Alignment.BottomEnd).offset(x = (-1).dp, y = (-1).dp).size(30.dp).background(NM.cream, CircleShape).padding(1.5.dp).background(NM.brand, CircleShape),
                contentAlignment = Alignment.Center,
            ) { SfIcon("pencil", NM.cream, 14.dp) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            FitText(store.data.profile.name, T.title.bold().color(NM.burgundy), minScale = 0.6f, textAlign = TextAlign.Center)
            Text(
                if (store.daysWithUs == 1) L("With NutriMate since today 🌱") else L("With NutriMate for {0} 🌱", Lp(store.daysWithUs, "day|days")),
                style = T.subheadline.color(NM.secondary), textAlign = TextAlign.Center,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileBadge(L("Lv {0} · {1}", lv.n, L(lv.title)), "star.fill", NM.burgundy, Modifier.weight(1f, fill = false))
            if (store.streakDays > 0) ProfileBadge(L("{0}-day streak", store.streakDays), "flame.fill", NM.warnOrange, Modifier.weight(1f, fill = false))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ProgressBar(lv.progress)
            Text(L("{0} XP to level {1} · rescue, cook and freeze food to level up", lv.toNext, lv.n + 1), style = T.caption2.color(NM.secondary), textAlign = TextAlign.Center)
        }
        SoftButton(L("Edit profile"), icon = Sf.icon("square.and.pencil"), onClick = onEdit)
    }
}

@Composable
private fun MedalsStrip(onClick: () -> Unit) {
    val store = LocalStore.current
    val got = Medal.all.filter { it.id in store.data.unlocked }
    Row(
        Modifier.fillMaxWidth().pressable(1f, onClick = onClick).glass(20.dp).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(L("Medals"), style = T.headline.color(NM.burgundy))
            Text(L("{0} of {1}", got.size, Medal.all.size), style = T.caption.color(NM.secondary))
        }
        if (got.isEmpty()) {
            Text(L("Earn your first one 🍽️"), style = T.caption.color(NM.secondary))
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                for (m in got.takeLast(5)) {
                    Box(Modifier.size(38.dp).background(NM.appBackground, CircleShape).border(2.dp, NM.paper, CircleShape), contentAlignment = Alignment.Center) {
                        Emoji(m.emoji, 24.dp)
                    }
                }
            }
        }
        SfIcon("chevron.right", NM.tertiary, 13.dp)
    }
}
