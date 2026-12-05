package kz.innotech.nutrimate.droid.ui.screens

import android.text.format.DateFormat
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.AppTab
import kz.innotech.nutrimate.droid.ui.LocalNav
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.notify.NotifyAskCard
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.recipes.PlanScreen
import kz.innotech.nutrimate.droid.ui.recipes.localTime
import kz.innotech.nutrimate.droid.ui.shopping.ShoppingScreen
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.glass
import kz.innotech.nutrimate.droid.ui.theme.heavy
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.statusBarTop
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.min

private val tips = listOf(
    LK("Tip: put older food in front of the fridge, new food at the back 🧊"),
    LK("Bread going stale? Freeze it in slices — toast straight from the freezer 🍞"),
    LK("Brown bananas make the sweetest banana bread 🍌"),
    LK("Wilted greens? 10 minutes in ice water brings them back 🥬"),
    LK("Leftover rice + egg + veggies = fried rice in 10 minutes 🍳"),
    LK("Kurt keeps for months — a perfect zero-waste snack 🧀"),
    LK("Plan 3 dinners before shopping — you'll buy 30% less 🛒"),
    LK("Stale baursaks? Bake them into a sweet bread pudding 🍮"),
    LK("Tap me again for another tip! (careful, I trip sometimes 😅)"),
)

/** «Рецепт дня»: сначала тот, что спасает продукты, которые скоро испортятся. */
private fun recipeOfDay(store: AppStore): Pair<Recipe, List<String>>? {
    val urgent = store.toRescue.map { it.name }.toSet()
    val ranked = store.rankedRecipes()
    if (urgent.isNotEmpty()) {
        ranked.firstOrNull { r -> r.ingredients.any { it.name in urgent } }?.let { r -> return r to r.ingredients.map { it.name }.filter { it in urgent } }
    }
    val pool = ranked.take(12)
    if (pool.isEmpty()) return null
    return pool[(LocalDate.now().toEpochDay() % pool.size).toInt()] to emptyList()
}

private fun greeting(): String {
    val h = LocalTime.now().hour
    return if (h < 5) L("Good night") else if (h < 12) L("Good morning") else if (h < 18) L("Good afternoon") else L("Good evening")
}

private fun nutrikLine(store: AppStore): Pair<String, NutrikMood> {
    val rescue = store.toRescue
    if (store.data.pantry.isEmpty()) return L("Your fridge is empty! Let's add what you have 🧺") to NutrikMood.SAD
    rescue.firstOrNull()?.let { first ->
        return if (first.daysLeft == 0) L("Psst! {0} {1} needs to be eaten today!", first.emoji, N(first.name)) to NutrikMood.EATING
        else L("{0} will expire soon — let's rescue them 🦸", Lp(rescue.size, "product|products")) to NutrikMood.HAPPY
    }
    if (store.expired.isNotEmpty()) return L("Some food has expired 😿 Check your fridge.") to NutrikMood.SAD
    return L("Everything is fresh! You're a zero-waste star ⭐") to NutrikMood.WAVE
}

@Composable
fun HomeScreen() {
    val store = LocalStore.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    var tipIndex by remember { mutableStateOf<Int?>(null) }
    fun shopping() = sheets.show { close -> ShoppingScreen(close) }

    Box(Modifier.fillMaxSize()) {
        LiveBackground()
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = statusBarTop() + 8.dp, bottom = LocalBottomBarPadding.current + 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "head") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val locale = AppLang.current.locale
                    val date = LocalDate.now().format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale))
                    Text(date.replaceFirstChar { it.titlecase(locale) }, style = T.subheadline.color(NM.burgundy.copy(alpha = 0.65f)))
                    Text(L("{0}, {1}!", greeting(), store.data.profile.name), style = T.largeTitle.bold().color(NM.burgundy))
                }
            }
            if (store.data.pantry.isEmpty()) item(key = "nutrik") {
                val line = tipIndex?.let { L(tips[it % tips.size]) to NutrikMood.HAPPY } ?: nutrikLine(store)
                NutrikSays(line.first, line.second, onTap = { tipIndex = (tipIndex ?: -1) + 1 })
            }
            if (SmartNotify.shouldAsk(store.data)) item(key = "notifyAsk") { NotifyAskCard(Modifier.animateItem()) }
            item(key = "rescue") { RescueCard(store) }
            recipeOfDay(store)?.let { (r, rescues) -> item(key = "recipe") { RecipeOfDayCard(r, rescues) { nav.openRecipe(r.name) } } }
            item(key = "kcal") {
                CaloriesCard(store.eatenToday, maxOf(1, store.targetCalories)) { sheets.show { close -> DiaryScreen(close) } }
            }
            item(key = "buttons") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigButton("plus.circle.fill", L("Add products"), true, Modifier.weight(1f)) { nav.tab(AppTab.SEARCH) }
                    BigButton("cart.fill", L("Shopping"), false, Modifier.weight(1f)) { shopping() }
                }
            }
        }
    }
}

@Composable
private fun RescueCard(store: AppStore) {
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val list = store.expiringSoon
    GlassCard(spacing = 10.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(L("Use these first"), Modifier.weight(1f))
            if (store.moneyAtRisk > 0) Text(L("{0} at risk", Money(store.moneyAtRisk, 1)), style = T.caption.bold().color(NM.warnOrange), maxLines = 1)
        }
        if (list.isEmpty()) {
            Text(L("Nothing is about to expire. 🎉"), style = T.body.color(NM.secondary))
        } else {
            for (p in list.take(5)) PantryRow(p, Modifier.pressable(1f) { sheets.show { close -> ItemSheet(p.id, close) } })
            if (list.size > 5) SoftButton(L("See all {0} in Fridge", list.size)) { nav.tab(AppTab.FRIDGE) }
            val risk = store.planRiskCount
            if (risk > 0) PlanEntryCard(risk) { sheets.show { close -> PlanScreen(close) } }
        }
    }
}

@Composable
fun PlanEntryCard(count: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressable(0.98f, onClick = onClick)
            .background(Brush.linearGradient(listOf(NM.brandLight, NM.brand)), rounded(20.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(50.dp).background(NM.cream.copy(alpha = 0.18f), CircleShape), contentAlignment = Alignment.Center) { Emoji("🗓️", 30.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(L("Use-it-up plan"), style = T.headline.color(NM.cream))
            Text(L("What to cook in the next 3 days so {0} don't go to waste", Lp(count, "product|products")), style = T.caption.color(NM.cream.copy(alpha = 0.8f)))
        }
        SfIcon("chevron.right", NM.cream.copy(alpha = 0.7f), 14.dp)
    }
}

@Composable
private fun RecipeOfDayCard(r: Recipe, rescues: List<String>, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().pressable(0.98f, onClick = onClick).glass(20.dp).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(62.dp).background(NM.paper.copy(alpha = 0.65f), CircleShape), contentAlignment = Alignment.Center) { Emoji(r.emoji, 40.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (rescues.isEmpty()) L("RECIPE OF THE DAY") else L("RESCUE RECIPE OF THE DAY"),
                style = T.caption2.heavy().color(if (rescues.isEmpty()) NM.burgundy.copy(alpha = 0.6f) else NM.warnOrange),
            )
            Text(N(r.name), style = T.headline.color(NM.burgundy), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                if (rescues.isEmpty()) L("⏱ {0} · {1} kcal/serving", r.localTime, r.kcal) else L("Uses {0} before it spoils", rescues.take(3).joinToString(", ") { N(it) }),
                style = T.caption.color(NM.secondary), maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        SfIcon("chevron.right", NM.burgundy.copy(alpha = 0.5f), 14.dp)
    }
}

/** Кольцо калорий плавно заполняется (spring response 0.8, damping 0.8). */
@Composable
private fun CaloriesCard(eaten: Int, target: Int, onClick: () -> Unit) {
    val frac = min(1f, eaten.toFloat() / target)
    val anim = remember { Animatable(0f) }
    LaunchedEffect(frac) { anim.animateTo(frac, swiftSpring(0.8, 0.8, 0.001f)) }
    Row(
        Modifier.fillMaxWidth().pressable(1f, onClick = onClick).glass().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(Modifier.size(96.dp), contentAlignment = Alignment.Center) {
            val track = NM.burgundy.copy(alpha = 0.1f)
            val colors = listOf(NM.brandLight, NM.brand, NM.brandLight)
            Canvas(Modifier.fillMaxSize()) {
                val w = 12.dp.toPx()
                drawCircle(track, style = Stroke(w))
                rotate(-90f) {
                    drawArc(Brush.sweepGradient(colors, center), 0f, 360f * anim.value.coerceIn(0f, 1f), false, Offset.Zero, Size(size.width, size.height), style = Stroke(w, cap = StrokeCap.Round))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$eaten", style = T.title2.bold().color(NM.burgundy))
                Text(L("kcal"), style = T.caption.color(NM.secondary))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(L("Today"), style = T.headline.color(NM.burgundy))
            Text(L("Goal {0} kcal", target), style = T.subheadline.color(NM.secondary))
            val left = target - eaten
            Text(if (left >= 0) L("{0} kcal left", left) else L("{0} kcal over", -left), style = T.subheadline.semibold().color(if (left >= 0) NM.freshGreen else NM.warnOrange))
        }
    }
}

@Composable
private fun BigButton(icon: String, title: String, primary: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = rounded(20.dp)
    Column(
        modifier.pressable(0.96f, onClick = onClick)
            .then(if (primary) Modifier.background(Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), shape) else Modifier.background(NM.paper.copy(alpha = 0.85f), shape))
            .border(1.dp, if (primary) Color.Transparent else NM.burgundy.copy(alpha = 0.12f), shape)
            .heightIn(min = 84.dp).padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        val tint = if (primary) NM.cream else NM.burgundy
        SfIcon(icon, tint, 28.dp)
        kz.innotech.nutrimate.droid.ui.theme.FitText(title, T.headline.color(tint).copy(fontWeight = FontWeight.SemiBold), minScale = 0.75f)
    }
}
