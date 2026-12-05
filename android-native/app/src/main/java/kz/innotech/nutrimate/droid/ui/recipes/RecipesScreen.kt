package kz.innotech.nutrimate.droid.ui.recipes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalNav
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.screens.PlanEntryCard
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.statusBarTop
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

/**
 * Вкладка «Рецепты»: то, что реально можно приготовить, и то, где не хватает 1–2 продуктов.
 * Весь каталог — отдельная страница «Все рецепты». `startAll` — сразу открыть каталог (снимки экрана).
 */
@Composable
fun RecipesScreen(startAll: Boolean = false) {
    var all by rememberSaveable { mutableStateOf(startAll) }
    val holder = rememberSaveableStateHolder()
    BackHandler(all) { all = false }
    AnimatedContent(
        all,
        transitionSpec = {
            if (targetState) slideInHorizontally(swiftSpring(0.4, 1.0)) { it } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 }
            else slideInHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { it }
        },
        label = "allRecipes",
    ) { showAll ->
        holder.SaveableStateProvider(showAll) {
            if (showAll) AllRecipes { all = false } else ForYou { all = true }
        }
    }
}

@Composable
private fun ForYou(openAll: () -> Unit) {
    val store = LocalStore.current
    val nav = LocalNav.current
    val data = store.data
    val lists = remember(data) {
        val have = store.pantryNames
        val ranked = store.rankedRecipes()
        val ready = ranked.filter { it.missing(have).isEmpty() }
        val almost = ranked.filter { r -> val m = r.missing(have).size; m in 1..2 && r.ingredients.size > m }.take(12)
        Triple(have, ready.take(15), almost)
    }
    val (have, ready, almost) = lists
    Box(Modifier.fillMaxSize()) {
        LargeTitleScreen(L("Recipes"), spacing = 12.dp) {
            if (ready.isNotEmpty()) {
                item(key = "ready-title") { SectionTitle(L("Can cook now")) }
                items(ready, key = { "r-" + it.name }) { r -> RecipeCard(r, have) { nav.openRecipe(r.name) } }
            }
            if (almost.isNotEmpty()) {
                item(key = "almost-title") { SectionTitle(L("Almost there — buy 1–2 things")) }
                items(almost, key = { "a-" + it.name }) { r ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        RecipeCard(r, have) { nav.openRecipe(r.name) }
                        Text(
                            L("Need to buy: {0}", r.missing(have).joinToString(", ") { N(it) }),
                            style = T.footnote.semibold().color(NM.warnOrange), modifier = Modifier.padding(horizontal = 6.dp),
                        )
                    }
                }
            }
            if (ready.isEmpty() && almost.isEmpty()) item(key = "empty") {
                EmptyRecipes(
                    if (data.pantry.isEmpty()) L("Add a few products and I'll suggest what to cook.")
                    else L("Nothing matches your fridge yet. Browse all recipes or add more products."),
                )
            }
            item(key = "all") {
                val shape = rounded(18.dp)
                Row(
                    Modifier.padding(top = 6.dp).fillMaxWidth().pressable(0.98f, onClick = openAll)
                        .background(NM.paper.copy(alpha = 0.85f), shape).border(1.dp, NM.burgundy.copy(alpha = 0.12f), shape)
                        .heightIn(min = 54.dp).padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    androidx.compose.material3.Icon(booksIcon, null, tint = NM.burgundy)
                    Text(L("All recipes ({0})", store.db.recipes.size), style = T.headline.color(NM.burgundy), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private val booksIcon by lazy {
    androidx.compose.ui.graphics.vector.ImageVector.Builder("books", androidx.compose.ui.unit.Dp(20f), androidx.compose.ui.unit.Dp(20f), 24f, 24f).apply {
        addPath(
            androidx.compose.ui.graphics.vector.addPathNodes("M3,4 L7,4 L7,21 L3,21 Z M8.5,3 L12.5,3 L12.5,21 L8.5,21 Z M13.6,5.2 L17.5,4.2 L21.8,20 L17.9,21 Z"),
            fill = androidx.compose.ui.graphics.SolidColor(androidx.compose.ui.graphics.Color.Black),
        )
    }.build()
}

@Composable
private fun EmptyRecipes(text: String) {
    Column(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NutrikView(NutrikMood.SAD, size = 100.dp)
        Text(text, style = T.body.color(NM.secondary), textAlign = TextAlign.Center)
    }
}

/** mode: 0 все, 1 можно готовить, 2 zero-waste; поиск по-английски, по-русски и по-казахски. */
private fun filtered(store: AppStore, mode: Int, query: String): List<Recipe> {
    val have = store.pantryNames
    var r = store.rankedRecipes()
    if (mode == 1) r = r.filter { it.missing(have).isEmpty() }
    if (mode == 2) r = r.filter { it.zeroWaste }
    val q = query.lowercase().trim()
    if (q.isEmpty()) return r
    fun hit(vararg names: String?) = names.any { it?.lowercase()?.contains(q) == true }
    return r.filter { rec ->
        hit(rec.name, rec.ru, rec.kk) || rec.ingredients.any { i ->
            val f = store.db.byName[i.name]
            hit(i.name, f?.ru, f?.kk)
        }
    }
}

@Composable
private fun AllRecipes(back: () -> Unit) {
    val store = LocalStore.current
    val nav = LocalNav.current
    val sheets = LocalSheets.current
    val focus = LocalFocusManager.current
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val state = rememberLazyListState()
    val data = store.data
    val items = remember(data, mode, query) { filtered(store, mode, query) }
    val have = remember(data) { store.pantryNames }
    val scrolled by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 4 } }
    LaunchedEffect(state.isScrollInProgress) { if (state.isScrollInProgress) focus.clearFocus() }
    val top = statusBarTop()
    Box(Modifier.fillMaxSize()) {
        LiveBackground()
        LazyColumn(
            Modifier.fillMaxSize(), state = state,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = top + 52.dp, bottom = LocalBottomBarPadding.current + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "mode") {
                Segmented(listOf(0 to L("For you"), 1 to L("Cook now"), 2 to L("♻️ Zero-waste")), mode) { mode = it }
            }
            item(key = "search") {
                Row(
                    Modifier.fillMaxWidth().background(NM.glassFill, rounded(16.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SfIcon("magnifyingglass", NM.burgundy, 18.dp)
                    PlainField(
                        query, { query = it }, L("Recipe or ingredient"), Modifier.weight(1f),
                        keyboard = KeyboardOptions(autoCorrectEnabled = false, capitalization = KeyboardCapitalization.None),
                    )
                    if (query.isNotEmpty()) Box(Modifier.pressable(0.9f) { query = "" }) { SfIcon("xmark.circle.fill", NM.tertiary, 18.dp, description = L("Clear")) }
                }
            }
            val risk = store.planRiskCount
            if (mode == 0 && query.isEmpty() && risk > 0) item(key = "plan") { PlanEntryCard(risk) { sheets.show { close -> PlanScreen(close) } } }
            if (items.isEmpty()) item(key = "empty") {
                EmptyRecipes(if (mode == 1) L("Nothing can be cooked only from your fridge yet. Try \"For you\" — I'll show what's missing.") else L("No recipes found."))
            }
            items(items, key = { it.name }) { r -> RecipeCard(r, have) { nav.openRecipe(r.name) } }
        }
        BackBar(L("All recipes"), top, scrolled, back)
    }
}
