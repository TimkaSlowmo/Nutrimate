package kz.innotech.nutrimate.droid.ui.recipes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Ing
import kz.innotech.nutrimate.droid.data.Recipe
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.FoodIcon
import kz.innotech.nutrimate.droid.ui.theme.IosSwitch
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.Sans
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.glass
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

/** Карточка рецепта; множества «есть в холодильнике» считаются один раз на весь список. */
@Composable
fun RecipeCard(recipe: Recipe, have: Set<String>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val haveCount = recipe.ingredients.count { it.name in have }
    Row(
        modifier.fillMaxWidth().pressable(1f, onClick = onClick).glass(20.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(58.dp).background(NM.paper.copy(alpha = 0.6f), CircleShape), contentAlignment = Alignment.Center) { Emoji(recipe.emoji, 38.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(N(recipe.name), style = T.headline.color(NM.burgundy), maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(L("⏱ {0} · {1} kcal/serving", recipe.localTime, recipe.kcal), style = T.caption.color(NM.secondary))
            val c = if (haveCount == recipe.ingredients.size) NM.freshGreen else NM.burgundy
            Box(Modifier.background(c.copy(alpha = 0.12f), Capsule).padding(horizontal = 7.dp, vertical = 3.dp)) {
                FitText(L("{0}/{1} in fridge", haveCount, recipe.ingredients.size), T.caption2.bold().color(c), minScale = 0.75f)
            }
        }
        SfIcon("chevron.right", NM.burgundy.copy(alpha = 0.4f), 14.dp)
    }
}

/** «− 4 порции ＋» — на сколько порций готовим. */
@Composable
fun ServesStepper(serves: Int, onChange: (Int) -> Unit) {
    val label = L("Cooking for {0}", Lp(serves, "serving|servings"))
    Row(
        Modifier.background(NM.burgundy.copy(alpha = 0.08f), Capsule).padding(3.dp).semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepperPill("minus", serves > 1, L("One less")) { onChange(serves - 1) }
        AnimatedContent(
            serves, Modifier.widthIn(min = 76.dp),
            transitionSpec = {
                val up = if (targetState > initialState) 1 else -1
                (slideInVertically(swiftSpring(0.35, 0.85)) { it * up } + fadeIn()) togetherWith
                    (slideOutVertically(swiftSpring(0.35, 0.85)) { -it * up } + fadeOut()) using SizeTransform(clip = false)
            },
            contentAlignment = Alignment.Center, label = "serves",
        ) { n ->
            Text(
                Lp(n, "serving|servings"), style = T.footnote.semibold().color(NM.burgundy).copy(fontFeatureSettings = "tnum"),
                maxLines = 1, softWrap = false, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 76.dp),
            )
        }
        StepperPill("plus", serves < 12, L("One more")) { onChange(serves + 1) }
    }
}

@Composable
private fun StepperPill(icon: String, enabled: Boolean, description: String, act: () -> Unit) {
    Box(
        Modifier.size(30.dp).pressable(0.85f, Haptic.SELECTION, enabled = enabled, onClick = act)
            .background(if (enabled) NM.brand else Color.Transparent, CircleShape),
        contentAlignment = Alignment.Center,
    ) { SfIcon(icon, if (enabled) NM.cream else NM.burgundy.copy(alpha = 0.35f), 13.dp, description = description) }
}

/** Список ингредиентов: граммы, штуки и сколько есть дома (✓ хватает, «1/3» — мало, ○ — нет). */
@Composable
fun IngredientRows(recipe: Recipe, big: Boolean = false) {
    val store = LocalStore.current
    for (i in recipe.ingredients) {
        val have = store.count(i.name)
        val pieces = i.pieces
        val need = maxOf(1, pieces ?: 1)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (big) 10.dp else 8.dp)) {
            FoodIcon(store.db.byName[i.name]?.emoji ?: "•", i.name, if (big) 28.dp else 22.dp)
            Text(N(i.name), style = T.body, maxLines = 2, modifier = Modifier.weight(1f))
            Text(amount(i), style = T.body.color(NM.secondary).copy(fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
            if (have == 0) {
                SfIcon("circle", NM.burgundy.copy(alpha = 0.35f), 19.dp)
            } else if (pieces != null && have < need) {
                val d = L("You have {0} of {1}", have, need)
                Box(Modifier.background(NM.warnOrange.copy(alpha = 0.14f), Capsule).padding(horizontal = 6.dp, vertical = 2.dp).semantics { contentDescription = d }) {
                    Text("$have/$need", style = T.caption2.bold().color(NM.warnOrange).copy(fontFeatureSettings = "tnum"))
                }
            } else {
                SfIcon("checkmark.circle.fill", NM.freshGreen, 19.dp)
            }
        }
    }
}

private fun amount(i: Ing): String {
    val g = L("{0} g", i.g)
    val p = i.pieces
    return if (p != null && p >= 1) Lp(p, "pc|pcs") + " · " + g else g
}

/** «🥡 Убрать остатки в холодильник»: приготовили больше, чем съели → порции-остатки, срок 3 дня. */
@Composable
fun LeftoversToggle(recipe: Recipe, portions: Int, on: Boolean, onChange: (Boolean) -> Unit) {
    val left = recipe.servings - portions
    AnimatedVisibility(left > 0, enter = fadeIn() + expandVertically(swiftSpring(0.35, 0.85)), exit = fadeOut() + shrinkVertically(swiftSpring(0.35, 0.85))) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(L("🥡 Put {0} in the fridge", Lp(maxOf(1, left), "leftover portion|leftover portions")), style = T.subheadline.semibold().color(NM.burgundy))
                Text(L("Eat within 3 days — Nutrik will remind you"), style = T.caption.color(NM.secondary))
            }
            IosSwitch(on, tint = NM.freshGreen, onChange = onChange)
        }
    }
}

/** Чипы «🍌 Banana · today», переносятся на новую строку. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatusChips(items: List<Triple<String, Color, String>>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((text, color, status) in items) {
            Row(
                Modifier.background(color.copy(alpha = 0.12f), Capsule).padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(text, style = T.caption.semibold().color(NM.burgundy), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Text("· $status", style = T.caption2.bold().color(color), maxLines = 1)
            }
        }
    }
}

/** Верхняя панель вложенного экрана: «назад», маленький заголовок и фон, проявляющийся при прокрутке. */
@Composable
fun BackBar(title: String, top: Dp, scrolled: Boolean, onBack: () -> Unit) {
    val alpha by animateFloatAsState(if (scrolled) 1f else 0f, label = "backbar")
    Box(Modifier.fillMaxWidth().height(top + 48.dp)) {
        Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha }.background(NM.appBackground.copy(alpha = 0.94f)))
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
            Box(
                Modifier.align(Alignment.CenterStart).size(40.dp).pressable(0.9f, onClick = onBack)
                    .background(NM.paper.copy(alpha = 0.8f), CircleShape).border(1.dp, NM.paper, CircleShape),
                contentAlignment = Alignment.Center,
            ) { SfIcon("chevron.left", NM.burgundy, 18.dp, description = L("Back")) }
            if (title.isNotEmpty()) {
                Text(
                    title, style = T.style(17f, 22f, androidx.compose.ui.text.font.FontWeight.SemiBold, Sans), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 52.dp),
                )
            }
        }
    }
}
