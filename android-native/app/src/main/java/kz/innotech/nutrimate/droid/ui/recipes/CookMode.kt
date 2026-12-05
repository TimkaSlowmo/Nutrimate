package kz.innotech.nutrimate.droid.ui.recipes

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.CookSteps
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.Sf
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.statusBarTop
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import kotlin.math.ceil

/** Таймер шага в режиме готовки. */
data class CookTimer(val step: Int, val seconds: Int, val end: Long) {
    fun left(now: Long): Int = maxOf(0, ceil((end - now) / 1000.0).toInt())
}

private fun durationText(s: Int): String {
    if (s < 60) return L("{0} s", s)
    val h = s / 3600
    val m = s / 60 % 60
    if (h == 0) return L("{0} min", m)
    return if (m == 0) L("{0} h", h) else L("{0} h {1} min", h, m)
}

/** Режим готовки на весь экран поверх приложения (fullScreenCover). */
@Composable
fun CookModeCover(recipe: Recipe, onCooked: () -> Unit = {}, dismiss: () -> Unit) {
    val anim = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    fun close(after: () -> Unit = {}) {
        scope.launch {
            anim.animateTo(1f, swiftSpring(0.35, 1.0, 0.002f))
            dismiss()
            after()
        }
    }
    Dialog(
        onDismissRequest = { close() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false, dismissOnClickOutside = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        LaunchedEffect(window) { window?.setDimAmount(0f); window?.setWindowAnimations(0) }
        LaunchedEffect(Unit) { anim.animateTo(0f, swiftSpring(0.45, 0.92, 0.0005f)) }
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = anim.value * size.height }.background(NM.appBackground)) {
            var cooked by remember { mutableStateOf(false) }
            CookModeScreen(recipe, onCooked = { cooked = true }, close = { close { if (cooked) onCooked() } })
        }
    }
}

/**
 * «Готовим с Нутриком»: подготовка → шаги крупно по одному (свайп или «Далее») → финиш.
 * Таймеры берутся из текста шага, работают и с выключенным экраном, экран во время готовки не гаснет.
 * `startPage` и `demoTimer` — для снимков экрана; `inSheet` — открыт листом, а не на весь экран.
 */
@Composable
fun CookModeScreen(
    recipe: Recipe,
    startPage: Int = 0,
    demoTimer: Boolean = false,
    inSheet: Boolean = false,
    onCooked: () -> Unit = {},
    close: () -> Unit,
) {
    val store = LocalStore.current
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val steps = recipe.localizedSteps
    val lastPage = steps.size + 1 // 0 — подготовка, 1…N — шаги, N+1 — готово
    val pager = rememberPagerState(initialPage = startPage.coerceIn(0, lastPage)) { lastPage + 1 }
    val page = pager.currentPage
    val timers = remember { mutableStateMapOf<String, CookTimer>() }
    val rung = remember { mutableSetOf<String>() }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var portions by rememberSaveable { mutableIntStateOf(1) }
    var keepLeftovers by rememberSaveable { mutableStateOf(true) }
    var alert by remember { mutableStateOf<String?>(null) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun schedule(key: String, t: CookTimer) {
        if (store.demoMode) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        CookAlarm.schedule(
            context, key, t.end, L("⏰ Time's up — step {0}", t.step + 1),
            "${recipe.emoji} ${N(recipe.name)} · " + L("Nutrik says: check it!"), L("Cook mode timers"),
        )
    }
    fun alarmKey(k: String) = "${recipe.name}-$k"
    fun start(step: Int, secs: Int, elapsed: Int = 0) {
        val k = "$step-$secs"
        val t = CookTimer(step, secs, System.currentTimeMillis() + (secs - elapsed) * 1000L)
        now = System.currentTimeMillis()
        timers[k] = t
        rung.remove(k)
        alert = null
        schedule(alarmKey(k), t)
    }
    fun extend(k: String, by: Int) {
        val t = timers[k] ?: return
        val n = t.copy(end = maxOf(t.end, System.currentTimeMillis()) + by * 1000L)
        timers[k] = n
        rung.remove(k)
        schedule(alarmKey(k), n)
    }
    fun stop(k: String) {
        timers.remove(k)
        rung.remove(k)
        alert = null
        CookAlarm.cancel(context, alarmKey(k))
    }
    fun go(p: Int) {
        haptics.play(Haptic.SELECTION)
        scope.launch { pager.animateScrollToPage(p.coerceIn(0, lastPage), animationSpec = tween(250)) }
    }

    val cleanup by rememberUpdatedState { for (k in timers.keys) CookAlarm.cancel(context, alarmKey(k)) }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false; cleanup() }
    }
    LaunchedEffect(Unit) {
        if (demoTimer && page in 1..recipe.steps.size) {
            CookSteps.durations(recipe.steps[page - 1]).firstOrNull()?.let { start(page - 1, it, elapsed = minOf(it - 30, 187)) }
        }
    }
    LaunchedEffect(timers.isNotEmpty()) {
        while (timers.isNotEmpty()) {
            now = System.currentTimeMillis()
            for ((k, t) in timers.toMap()) if (t.end <= now && k !in rung) {
                rung.add(k)
                haptics.play(Haptic.SUCCESS)
                alert = L("⏰ Step {0}: time's up! Check it 👀", t.step + 1)
            }
            delay(250)
        }
    }
    var shownPage by remember { mutableIntStateOf(page) }
    LaunchedEffect(page) { if (shownPage != page) { alert = null; shownPage = page } }

    val tips = listOf(
        LK("Take your time — cooking is not a race 🐾"), LK("Smells good already! 😋"),
        LK("Tip: clean as you go — less mess at the end 🧽"), LK("Taste it — a pinch of salt fixes a lot 🧂"),
        LK("You're doing great, chef! 👩‍🍳"),
    )
    val line = alert ?: when {
        page == 0 -> if (recipe.missing(store.pantryNames).isEmpty()) L("You have everything! Let's cook together — swipe or tap Next 🐾")
        else L("Let's cook together! Something is missing — maybe swap it or skip it 🐾")
        page == lastPage -> L("Yum! Tell me how many portions you ate — I'll log them 🍽️")
        CookSteps.durations(recipe.steps.getOrElse(page - 1) { "" }).isNotEmpty() -> L("Start the timer — I'll call you, even if the screen is off ⏰")
        else -> L(tips[(page - 1) % tips.size])
    }

    Box(Modifier.fillMaxSize()) {
        LiveBackground()
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            // шапка
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, top = (if (inSheet) 14.dp else statusBarTop()) + 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).pressable(0.9f, onClick = close).background(NM.glassFill, CircleShape), contentAlignment = Alignment.Center) {
                        SfIcon("xmark", NM.burgundy, 16.dp, description = L("Close"))
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("${recipe.emoji} ${N(recipe.name)}", style = T.subheadline.semibold().color(NM.burgundy), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val title = when (page) { 0 -> L("Get ready"); lastPage -> L("Done!"); else -> L("Step {0} of {1}", page, steps.size) }
                        Text(title, style = T.caption.color(NM.secondary))
                    }
                    Box(Modifier.size(38.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0..lastPage) {
                        val c by animateColorAsState(if (i <= page) NM.brand else NM.brand.copy(alpha = 0.15f), tween(250), label = "dot")
                        Box(Modifier.weight(1f).height(5.dp).background(c, Capsule))
                    }
                }
            }
            // таймер, запущенный на другом шаге — плашка сверху, по нажатию — к его шагу
            val other = timers.values.filter { it.step + 1 != page }.minByOrNull { it.end }
            var shownOther by remember { mutableStateOf(other) }
            if (other != null) shownOther = other
            AnimatedVisibility(other != null, enter = expandVertically(swiftSpring(0.35, 0.8)) + fadeIn(), exit = shrinkVertically(swiftSpring(0.35, 0.8)) + fadeOut()) {
                shownOther?.let { t -> RunningPill(t, t.left(now)) { go(t.step + 1) } }
            }
            HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { p ->
                when (p) {
                    0 -> PrepPage(recipe)
                    lastPage -> FinishPage(
                        recipe, portions, { portions = it }, keepLeftovers, { keepLeftovers = it },
                        cooked = {
                            store.cook(recipe, portions, if (keepLeftovers) maxOf(0, recipe.servings - portions) else 0)
                            onCooked()
                            close()
                        },
                        back = { go(lastPage - 1) },
                    )
                    else -> StepPage(recipe, p - 1) { step, secs ->
                        val k = "$step-$secs"
                        val t = timers[k]
                        if (t == null) {
                            SoftButton(L("Start timer · {0}", durationText(secs)), Modifier.fillMaxWidth(), icon = Sf.icon("timer")) {
                                haptics.play(Haptic.LIGHT)
                                start(step, secs)
                            }
                        } else {
                            TimerCard(t, t.left(now), secs, plus = { extend(k, 60) }, cancel = { stop(k) })
                        }
                    }
                }
            }
            NutrikSays(
                line, if (page == lastPage) NutrikMood.CHEER else if (alert != null) NutrikMood.WAVE else NutrikMood.HAPPY,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp), size = 58.dp,
            )
            if (page < lastPage) {
                Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (page > 0) SoftButton(L("Back"), Modifier.width(130.dp), icon = Sf.icon("chevron.left")) { go(page - 1) }
                    PrimaryButton(
                        if (page == 0) L("Let's cook ▶︎") else if (page == steps.size) L("Finish 🎉") else L("Next"),
                        Modifier.weight(1f),
                    ) { go(page + 1) }
                }
            }
        }
    }
}

@Composable
private fun PrepPage(recipe: Recipe) {
    val store = LocalStore.current
    val missing = recipe.missing(store.pantryNames)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        RecipeHeader(recipe, big = false)
        GlassCard(spacing = 10.dp) {
            SectionTitle(L("Get everything ready"))
            IngredientRows(recipe, big = true)
            Text(L("Also: {0}", recipe.localStaples), style = T.caption.color(NM.secondary))
            if (missing.isNotEmpty()) {
                SoftButton(L("Add {0} missing to shopping list", missing.size), icon = Sf.icon("cart.badge.plus")) { store.addShopping(missing) }
            }
        }
        val timed = recipe.steps.count { CookSteps.durations(it).isNotEmpty() }
        if (timed > 0) {
            GlassCard(radius = 16.dp, padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SfIcon("timer", NM.burgundy, 18.dp)
                    Text(L("{0} steps have a timer — I'll ring when it's time", timed), style = T.footnote.semibold().color(NM.burgundy))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepPage(recipe: Recipe, index: Int, timer: @Composable (step: Int, secs: Int) -> Unit) {
    val store = LocalStore.current
    val used = CookSteps.ingredients(recipe, index)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Box(Modifier.size(54.dp).background(NM.brand, CircleShape), contentAlignment = Alignment.Center) {
            Text("${index + 1}", style = T.title.bold().color(NM.cream))
        }
        Text(recipe.localizedSteps.getOrElse(index) { "" }, style = T.style(22f, 31f, FontWeight.Medium), modifier = Modifier.fillMaxWidth())
        if (used.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (ing in used) {
                    Box(Modifier.background(NM.glassFill, Capsule).border(1.dp, NM.paper.copy(alpha = 0.8f), Capsule).padding(horizontal = 12.dp, vertical = 7.dp)) {
                        Text("${store.db.byName[ing.name]?.emoji ?: "•"} ${N(ing.name)} · " + L("{0} g", ing.g), style = T.subheadline.semibold().color(NM.burgundy))
                    }
                }
            }
        }
        for (secs in CookSteps.durations(recipe.steps.getOrElse(index) { "" })) timer(index, secs)
    }
}

@Composable
private fun FinishPage(
    recipe: Recipe, portions: Int, onPortions: (Int) -> Unit, keep: Boolean, onKeep: (Boolean) -> Unit,
    cooked: () -> Unit, back: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Emoji("🎉", 72.dp)
        Text(L("{0} is ready!", N(recipe.name)), style = T.title2.bold().color(NM.burgundy), textAlign = TextAlign.Center)
        GlassCard(spacing = 12.dp, horizontalAlignment = Alignment.CenterHorizontally) {
            Stepper(L("Portions eaten: {0} · {1} kcal", portions, recipe.kcal * portions), portions, 1..maxOf(1, recipe.servings), onChange = onPortions)
            LeftoversToggle(recipe, portions, keep, onKeep)
            PrimaryButton(L("I cooked it! 👩‍🍳"), onClick = cooked)
            Text(L("Ingredients from your fridge are used up — the ones expiring first."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
        }
        SoftButton(L("Back"), icon = Sf.icon("chevron.left"), onClick = back)
    }
}

@Composable
private fun TimerCard(t: CookTimer, left: Int, secs: Int, plus: () -> Unit, cancel: () -> Unit) {
    val done = left == 0
    val color = if (done) NM.freshGreen else NM.brand
    val frac by animateFloatAsState(left.toFloat() / maxOf(1, t.seconds), tween(1000, easing = LinearEasing), label = "timer")
    GlassCard(radius = 20.dp, padding = 14.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                val track = NM.brand.copy(alpha = 0.15f)
                Canvas(Modifier.fillMaxSize()) {
                    val w = 7.dp.toPx()
                    drawCircle(track, style = Stroke(w))
                    drawArc(color, -90f, 360f * frac.coerceIn(0f, 1f), false, Offset.Zero, Size(size.width, size.height), style = Stroke(w, cap = StrokeCap.Round))
                }
                SfIcon(if (done) "checkmark" else "timer", if (done) NM.freshGreen else NM.burgundy, 20.dp)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (done) L("Time's up!") else CookSteps.clock(left),
                    style = T.style(34f, 41f, FontWeight.Bold, color = if (done) NM.freshGreen else NM.burgundy).copy(fontFeatureSettings = "tnum", fontSize = if (done) 26.sp else 34.sp),
                )
                Text(L("Timer · {0}", durationText(secs)), style = T.caption.color(NM.secondary))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!done) BorderedButton(onClick = plus) { Text(L("+1 min"), style = T.caption.bold().color(NM.burgundy)) }
                BorderedButton(onClick = cancel) { SfIcon("xmark", NM.burgundy, 13.dp, description = L("Cancel")) }
            }
        }
    }
}

/** .buttonStyle(.bordered) с бордовым оттенком. */
@Composable
internal fun BorderedButton(modifier: Modifier = Modifier, radius: Dp = 7.dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    Row(
        modifier.pressable(0.94f, onClick = onClick).background(NM.burgundy.copy(alpha = 0.15f), kz.innotech.nutrimate.droid.ui.theme.rounded(radius))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) { content() }
}

@Composable
private fun RunningPill(t: CookTimer, left: Int, onClick: () -> Unit) {
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).fillMaxWidth().pressable(0.98f, onClick = onClick)
            .background(if (left == 0) NM.freshGreen else NM.brand, Capsule).padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SfIcon(if (left == 0) "bell.fill" else "timer", NM.cream, 16.dp)
        Text(L("Step {0}", t.step + 1), style = T.subheadline.semibold().color(NM.cream), modifier = Modifier.weight(1f))
        Text(if (left == 0) L("Time's up!") else CookSteps.clock(left), style = T.subheadline.bold().color(NM.cream).copy(fontFeatureSettings = "tnum"))
    }
}
