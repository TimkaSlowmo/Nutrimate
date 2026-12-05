package kz.innotech.nutrimate.droid.ui.recipes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.Sf
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.statusBarTop

/** Экран рецепта. `inSheet` — открыт внутри листа (план, снимки экрана). */
@Composable
fun RecipeDetailScreen(name: String, serves: Int?, onBack: () -> Unit, inSheet: Boolean = false) {
    val store = LocalStore.current
    val base = store.db.recipeByName[name]
    if (base == null) {
        LaunchedEffect(name) { onBack() }
        return
    }
    RecipeDetail(base, serves, onBack, inSheet)
}

@Composable
private fun RecipeDetail(base: Recipe, initialServes: Int?, onBack: () -> Unit, inSheet: Boolean) {
    val store = LocalStore.current
    var serves by rememberSaveable(base.name) { mutableIntStateOf((initialServes ?: base.servings).coerceIn(1, 12)) }
    var portions by rememberSaveable(base.name) { mutableIntStateOf(1) }
    var keepLeftovers by rememberSaveable(base.name) { mutableStateOf(true) }
    var done by rememberSaveable(base.name) { mutableStateOf(listOf<Int>()) }
    var cooking by rememberSaveable(base.name) { mutableStateOf(false) }
    val recipe = remember(base, serves) { base.scaled(serves) }
    val have = store.pantryNames
    val missing = recipe.missing(have)
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val scrolled by remember { derivedStateOf { scroll.value > 4 } }
    val top = if (inSheet) 10.dp else statusBarTop()

    Box(Modifier.fillMaxSize()) {
        LiveBackground()
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .padding(start = 16.dp, end = 16.dp, top = top + 48.dp, bottom = LocalBottomBarPadding.current + 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RecipeHeader(recipe, big = true)

            PrimaryButton(L("Cook with Nutrik — step by step"), icon = Sf.icon("play.fill")) { cooking = true }

            GlassCard(spacing = 8.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle(L("Ingredients"), Modifier.weight(1f))
                    ServesStepper(serves) {
                        serves = it.coerceIn(1, 12)
                        portions = minOf(portions, serves)
                    }
                }
                IngredientRows(recipe)
                Text(L("Also: {0}", recipe.localStaples), style = T.caption.color(NM.secondary))
                if (missing.isNotEmpty()) {
                    SoftButton(L("Add {0} missing to shopping list", missing.size), icon = Sf.icon("cart.badge.plus")) { store.addShopping(missing) }
                }
            }

            GlassCard(spacing = 10.dp) {
                SectionTitle(L("Steps"))
                recipe.localizedSteps.forEachIndexed { n, s ->
                    val ticked = n in done
                    Row(
                        Modifier.fillMaxWidth().pressable(1f, Haptic.SELECTION) { done = if (ticked) done - n else done + n },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(Modifier.size(26.dp).background(if (ticked) NM.freshGreen else NM.brand, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${n + 1}", style = T.subheadline.bold().color(NM.cream))
                        }
                        Text(
                            s, Modifier.weight(1f),
                            style = T.body.color(if (ticked) NM.secondary else NM.primary).copy(textDecoration = if (ticked) TextDecoration.LineThrough else null),
                        )
                    }
                }
            }

            GlassCard(spacing = 10.dp, horizontalAlignment = Alignment.CenterHorizontally) {
                Stepper(L("Portions eaten: {0} · {1} kcal", portions, recipe.kcal * portions), portions, 1..maxOf(1, recipe.servings)) { portions = it }
                LeftoversToggle(recipe, portions, keepLeftovers) { keepLeftovers = it }
                PrimaryButton(L("I cooked it! 👩‍🍳")) {
                    store.cook(recipe, portions, if (keepLeftovers) maxOf(0, recipe.servings - portions) else 0)
                    onBack()
                }
                Text(L("Ingredients from your fridge are used up — the ones expiring first."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
            }
        }
        BackBar(if (scrolled) N(recipe.name) else "", top, scrolled, onBack)
    }

    if (cooking) {
        CookModeCover(
            recipe,
            // приготовлено в режиме готовки — закрываем и экран рецепта
            onCooked = { scope.launch { delay(400); onBack() } },
            dismiss = { cooking = false },
        )
    }
}

/** Крупная эмодзи, название и строка «⏱ время · порции · ккал». */
@Composable
internal fun RecipeHeader(recipe: Recipe, big: Boolean) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Emoji(recipe.emoji, if (big) 72.dp else 64.dp)
        Text(N(recipe.name), style = (if (big) T.title else T.title2).bold().color(NM.burgundy), textAlign = TextAlign.Center)
        Text(
            L("⏱ {0} · {1} · {2} kcal each", recipe.localTime, Lp(recipe.servings, "serving|servings"), recipe.kcal),
            style = T.subheadline.color(NM.secondary), textAlign = TextAlign.Center,
        )
        if (big && recipe.zeroWaste) Text(L("♻️ Zero-waste recipe — rescues leftovers"), style = T.caption.bold().color(NM.freshGreen))
    }
}
