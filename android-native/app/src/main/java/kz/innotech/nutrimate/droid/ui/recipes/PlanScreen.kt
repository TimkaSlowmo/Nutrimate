package kz.innotech.nutrimate.droid.ui.recipes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.PantryGroup
import kz.innotech.nutrimate.droid.data.UseUpPlan
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.Sf
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.heavy
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import java.time.LocalDate
import java.time.format.TextStyle

/** Лист «План: доедаем всё» — открывается с Главной («Использовать в первую очередь») и из рецептов. */
@Composable
fun PlanScreen(close: () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    BackHandler(open != null) { open = null }
    AnimatedContent(
        open,
        transitionSpec = {
            if (targetState != null) slideInHorizontally(swiftSpring(0.4, 1.0)) { it } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 }
            else slideInHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { it }
        },
        label = "planPush",
    ) { name ->
        if (name != null) RecipeDetailScreen(name, null, onBack = { open = null }, inSheet = true)
        else PlanList(close) { open = it }
    }
}

@Composable
private fun PlanList(close: () -> Unit, openRecipe: (String) -> Unit) {
    val store = LocalStore.current
    val data = store.data
    val plan = remember(data) { UseUpPlan(store) }
    SheetScaffold(L("Use-it-up plan"), trailing = { BarText(L("Done"), bold = true, onClick = close) }, background = { LiveBackground() }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val headline = if (plan.isEmpty) L("Nothing is about to expire. 🎉")
            else L("{0} expire in the next {1} days — here's a plan so nothing goes to waste:", Lp(plan.atRisk.size, "product|products"), UseUpPlan.WINDOW)
            NutrikSays(headline, if (plan.isEmpty) NutrikMood.WAVE else NutrikMood.HAPPY, size = 76.dp)
            if (plan.isEmpty) {
                EmptyPlan()
            } else {
                for (d in plan.days) DayCard(d) { openRecipe(d.recipe.name) }
                if (plan.freeze.isNotEmpty()) FreezeCard(plan.freeze)
                if (plan.eatAsIs.isNotEmpty()) EatCard(plan.eatAsIs)
                val missing = plan.allMissing
                if (missing.isNotEmpty()) {
                    SoftButton(L("Add {0} missing to shopping list", missing.size), Modifier.fillMaxWidth(), icon = Sf.icon("cart.badge.plus")) { store.addShopping(missing) }
                }
                Text(L("The plan updates by itself when your fridge changes."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun dayTitle(n: Int): String = when (n) {
    0 -> L("Today")
    1 -> L("Tomorrow")
    else -> {
        val locale = AppLang.current.locale
        LocalDate.now().plusDays(n.toLong()).dayOfWeek.getDisplayName(TextStyle.FULL, locale).replaceFirstChar { it.titlecase(locale) }
    }
}

private fun shortStatus(g: PantryGroup): String =
    if (g.daysLeft == 0) L("today") else if (g.daysLeft == 1) L("tomorrow") else L("in {0}", Lp(g.daysLeft, "day|days"))

@Composable
private fun DayCard(d: UseUpPlan.Day, open: () -> Unit) {
    val r = d.recipe
    GlassCard(radius = 20.dp, padding = 14.dp, spacing = 10.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                dayTitle(d.id).uppercase(AppLang.current.locale),
                style = T.caption.heavy().color(if (d.id == 0) NM.warnOrange else NM.burgundy.copy(alpha = 0.6f)), modifier = Modifier.weight(1f),
            )
            Text(L("⏱ {0} · {1} kcal/serving", r.localTime, r.kcal), style = T.caption.color(NM.secondary))
        }
        Row(Modifier.fillMaxWidth().pressable(1f, onClick = open), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(56.dp).background(NM.paper.copy(alpha = 0.65f), CircleShape), contentAlignment = Alignment.Center) { Emoji(r.emoji, 36.dp) }
            Text(N(r.name), style = T.headline.color(NM.burgundy), modifier = Modifier.weight(1f))
            SfIcon("chevron.right", NM.burgundy.copy(alpha = 0.5f), 14.dp)
        }
        Text(L("Rescues"), style = T.caption.bold().color(NM.secondary))
        StatusChips(d.rescues.map { Triple("${it.emoji} ${N(it.name)}", NM.freshness(it.daysLeft), shortStatus(it)) })
        if (d.missing.isNotEmpty()) Text(L("To buy: {0}", d.missing.joinToString(", ") { N(it) }), style = T.caption.color(NM.secondary))
    }
}

@Composable
private fun FreezeCard(list: List<PantryGroup>) {
    val store = LocalStore.current
    GlassCard(radius = 20.dp, padding = 14.dp, spacing = 10.dp) {
        SectionTitle(L("❄️ Freeze today"))
        Text(L("No recipe for these right now — the freezer keeps them for months."), style = T.caption.color(NM.secondary))
        for (g in list) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmojiBadge(g.emoji, g.name)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(g.title, style = T.subheadline.semibold().color(NM.burgundy))
                    Text(g.status, style = T.caption.color(NM.freshness(g.daysLeft)))
                }
                BorderedButton(onClick = { store.freeze(g.first.id) }) {
                    SfIcon("snowflake", NM.burgundy, 14.dp)
                    Text(L("Freeze"), style = T.caption.bold().color(NM.burgundy))
                }
            }
        }
    }
}

@Composable
private fun EatCard(list: List<PantryGroup>) {
    GlassCard(radius = 20.dp, padding = 14.dp, spacing = 10.dp) {
        SectionTitle(L("🍎 Just eat these"))
        Text(L("A snack, a side or breakfast — no recipe needed."), style = T.caption.color(NM.secondary))
        StatusChips(list.map { Triple("${it.emoji} ${it.title}", NM.freshness(it.daysLeft), shortStatus(it)) })
    }
}

@Composable
private fun EmptyPlan() {
    GlassCard(spacing = 8.dp, horizontalAlignment = Alignment.CenterHorizontally) {
        NutrikView(NutrikMood.CHEER, size = 96.dp)
        Text(L("Everything is fresh! You're a zero-waste star ⭐"), style = T.headline.color(NM.burgundy), textAlign = TextAlign.Center)
        Text(L("When something is about to expire, I'll plan what to cook with it here."), style = T.subheadline.color(NM.secondary), textAlign = TextAlign.Center)
    }
}
