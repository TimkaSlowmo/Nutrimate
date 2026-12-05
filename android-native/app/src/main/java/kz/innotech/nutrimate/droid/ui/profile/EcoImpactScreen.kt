package kz.innotech.nutrimate.droid.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.WasteReason
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kotlin.math.roundToInt

/** Дерево поглощает ≈ 21 кг CO₂ в год. */
private fun trees(co2: Double): String {
    val frac = co2 / 21
    return if (frac >= 1) f1(frac) + "×" else "${(frac * 100).roundToInt()}%"
}

private fun ecoLine(store: AppStore): Pair<String, NutrikMood> {
    val s = store.data.stats
    if (s.rescued == 0 && s.wasted == 0) return L("Rescue your first product and I'll start counting your impact 🌱") to NutrikMood.HAPPY
    if (s.wasted > s.rescued) return L("More food went to the bin than we saved 😿 Let's turn it around this week!") to NutrikMood.SAD
    return L("You saved {0} kg of food — that's {1} of a tree's yearly CO₂ work! 🌳", f1(store.rescuedKg), trees(store.co2)) to NutrikMood.WAVE
}

private fun reasonTip(reason: String): String = when (reason) {
    WasteReason.TOO_MUCH.title -> L("💡 Most waste comes from buying too much. Check your fridge before shopping and use the shopping list.")
    WasteReason.FORGOT.title -> L("💡 Food gets forgotten. Turn on smart notifications in Profile.")
    WasteReason.EXPIRED.title -> L("💡 Things expire before you eat them. Freeze bread, meat and fruit early ❄️")
    WasteReason.DISLIKED.title -> L("💡 Nutrik now hides recipes with food you didn't like.")
    else -> L("💡 Store greens in a box with a paper towel and keep the fridge at 2–4 °C.")
}

/** Экран Eco Impact: спасённая еда, деньги, CO₂, графики по неделям, причины и категории отходов. */
@Composable
fun EcoImpactScreen(close: () -> Unit) {
    val store = LocalStore.current
    LargeTitleScreen(L("Eco Impact"), inSheet = true, spacing = 16.dp, actions = { BarText(L("Done"), true, close) }) {
        item(key = "nutrik") {
            val (text, mood) = ecoLine(store)
            NutrikSays(text = text, mood = mood, size = 76.dp)
        }
        item(key = "tiles") {
            val s = store.data.stats
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile("🦸", "${s.rescued}", L("products rescued"), L("≈ {0} kg of food", f1(store.rescuedKg)), Modifier.weight(1f))
                    Tile("💰", Money(s.rescuedMoney, 2), L("money saved"), L("{0} lost to the bin", Money(s.wastedMoney, 2)), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tile("🌍", L("{0} kg", f1(store.co2)), L("CO₂ avoided"), L("{0} of a tree / year", trees(store.co2)), Modifier.weight(1f))
                    Tile("🌱", "${store.streakDays}", L("days without waste"), L("eco score {0}", store.ecoScore), Modifier.weight(1f))
                }
            }
        }
        item(key = "weekly") {
            GlassCard(spacing = 10.dp) {
                SectionTitle(L("Saved vs wasted"))
                Text(L("Rescued, frozen or shared products compared with thrown away, by week."), style = T.caption.color(NM.secondary))
                EcoWeeksChart()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Legend(L("Saved"), NM.freshGreen)
                    Legend(L("Wasted"), NM.badRed)
                }
            }
        }
        val reasons = store.wasteReasons
        if (reasons.isNotEmpty()) item(key = "reasons") {
            val palette = listOf(NM.burgundy, NM.warnOrange, Color(0xFFC9A66B), NM.badRed, Color(0xFF8E6C8A))
            GlassCard(spacing = 10.dp) {
                SectionTitle(L("Why food was thrown away"))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Donut(reasons.map { it.count }, palette, Modifier.size(130.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        reasons.forEachIndexed { i, r ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(9.dp).background(palette[i % palette.size], CircleShape))
                                Text(L(r.name), style = T.caption, modifier = Modifier.weight(1f))
                                Text("${r.count}", style = T.caption.bold().color(NM.burgundy))
                            }
                        }
                    }
                }
                reasons.maxByOrNull { it.count }?.let { Text(reasonTip(it.name), style = T.footnote.color(NM.burgundy.copy(alpha = 0.85f))) }
            }
        }
        val cats = store.wasteCategories.take(5)
        if (cats.isNotEmpty()) item(key = "categories") {
            val top = maxOf(1, cats.first().count)
            GlassCard(spacing = 10.dp) {
                SectionTitle(L("What gets wasted most"))
                for (c in cats) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(FoodDB.catEmoji[c.name] ?: "🍽️", style = T.body)
                        FitText(N(c.name), T.subheadline, Modifier.width(110.dp), minScale = 0.7f)
                        BoxWithConstraints(Modifier.weight(1f).height(10.dp)) {
                            Box(Modifier.width(max(8.dp, maxWidth * (c.count.toFloat() / top))).height(10.dp).background(NM.burgundy.copy(alpha = 0.75f), Capsule))
                        }
                        Text("${c.count}", style = T.caption.bold().color(NM.burgundy))
                    }
                }
            }
        }
        item(key = "tips") {
            GlassCard(Modifier.padding(bottom = 10.dp), spacing = 8.dp) {
                SectionTitle(L("Why it matters in Almaty"))
                Text(L("About a third of all food in the world is lost or wasted. In Kazakhstan most household waste ends up in landfills, where food rots and releases methane. Every product you rescue keeps money in your pocket and CO₂ out of the air above the mountains. 🏔️"), style = T.footnote.color(NM.secondary))
                Text(L("Estimates: 0.3 kg per product, 2.5 kg CO₂ per kg of food."), style = T.caption2.color(NM.secondary))
            }
        }
    }
}

@Composable
private fun Legend(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Text(text, style = T.caption2.color(NM.secondary))
    }
}

@Composable
private fun Tile(emoji: String, value: String, label: String, sub: String, modifier: Modifier) {
    GlassCard(modifier, radius = 20.dp, padding = 14.dp, spacing = 3.dp) {
        Text(emoji, style = T.title2)
        FitText(value, T.title2.bold().color(NM.burgundy), minScale = 0.6f)
        Text(label, style = T.caption.semibold().color(NM.burgundy.copy(alpha = 0.8f)), maxLines = 2)
        FitText(sub, T.caption2.color(NM.secondary), minScale = 0.7f)
    }
}
