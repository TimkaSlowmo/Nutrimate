package kz.innotech.nutrimate.droid.ui.profile

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.DayValue
import kz.innotech.nutrimate.droid.data.EcoKind
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.addDays
import kz.innotech.nutrimate.droid.data.localDate
import kz.innotech.nutrimate.droid.data.now
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.Money
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.Sans
import kz.innotech.nutrimate.droid.ui.theme.Serif
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/** Недельная статистика: калории за 7 дней, дни «в цели», спасённая и выброшенная еда, сравнение с прошлой неделей. */
class WeekStats(store: AppStore) {
    val days: List<DayValue>
    val target: Int
    val avg: Int
    val loggedDays: Int
    val onTarget: Int
    val saved: Int
    val savedMoney: Double
    val wasted: Int
    val prevSaved: Int
    val prevWasted: Int
    val prevAvg: Int
    /** эмодзи, название, сколько раз */
    val topFoods: List<Triple<String, String, Int>>
    val weightDelta: Double?

    init {
        val t = now()
        val start = localDate(addDays(t, -6))
        val prevStart = localDate(addDays(t, -13))
        val all = store.caloriesByDay(14)
        days = all.takeLast(7)
        val prev = all.take(7)
        target = max(1, store.targetCalories)
        fun average(v: List<DayValue>): Int {
            val l = v.filter { it.value > 0 }
            return if (l.isEmpty()) 0 else l.sumOf { it.value } / l.size
        }
        avg = average(days)
        prevAvg = average(prev)
        loggedDays = days.count { it.value > 0 }
        onTarget = days.count { it.value >= target * 0.8 && it.value <= target * 1.1 }

        val good = setOf(EcoKind.RESCUED, EcoKind.FROZEN, EcoKind.SHARED)
        val week = store.data.events.filter { !localDate(it.date).isBefore(start) }
        val before = store.data.events.filter { val d = localDate(it.date); !d.isBefore(prevStart) && d.isBefore(start) }
        saved = week.count { it.kind in good }
        savedMoney = week.filter { it.kind in good }.sumOf { it.money }
        wasted = week.count { it.kind == EcoKind.WASTED }
        prevSaved = before.count { it.kind in good }
        prevWasted = before.count { it.kind == EcoKind.WASTED }

        val counts = LinkedHashMap<String, Pair<String, Int>>()
        for (e in store.data.log) {
            if (localDate(e.date).isBefore(start) || e.name == "Meals") continue
            val name = e.name.substringBefore(" · ")
            val c = counts[name] ?: (e.emoji to 0)
            counts[name] = c.first to c.second + 1
        }
        topFoods = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Pair<String, Int>>> { it.value.second }.thenBy { it.key })
            .take(3).map { Triple(it.value.first, it.key, it.value.second) }

        val w = store.data.weights.sortedBy { it.date }
        val last = w.lastOrNull()
        val base = w.lastOrNull { localDate(it.date).isBefore(start) } ?: if (w.size > 1) w.first() else null
        weightDelta = if (last != null && base != null) last.kg - base.kg else null
    }

    /** 0…100: калории в цели + спасённая еда − выброшенная. */
    val score: Int
        get() {
            val kcal = if (loggedDays == 0) 0.0 else onTarget / 7.0 * 50
            val eco = if (saved + wasted == 0) 25.0 else saved.toDouble() / (saved + wasted) * 50
            return (kcal + eco).roundToInt()
        }

    val verdict: Pair<String, NutrikMood>
        get() {
            if (loggedDays == 0 && saved == 0 && wasted == 0) return L("A quiet week! Log what you eat and rescue some food — next week's report will shine ✨") to NutrikMood.SLEEPY
            if (wasted == 0 && saved > 0) return L("Zero food in the bin this week! You saved {0} — I'm so proud 🥹", Lp(saved, "product|products")) to NutrikMood.CHEER
            if (score >= 70) return L("What a week! Calories on track and food rescued. Keep it up 💪") to NutrikMood.CHEER
            if (wasted > saved) return L("Oops, more food in the bin than rescued 😿 Check \"Use these first\" every morning — I'll help!") to NutrikMood.SAD
            if (onTarget < 3 && loggedDays >= 3) {
                return if (avg < target) L("You often ate less than your goal. Add a snack — your body needs fuel ⛽") to NutrikMood.HAPPY
                else L("Some days were a bit over the goal. Smaller portions, same tasty food 🍽️") to NutrikMood.HAPPY
            }
            return L("Good week! A little better every week is the Nutrik way 🐾") to NutrikMood.HAPPY
        }

    val range: String get() = "${dayMonth(days.firstOrNull()?.day ?: now())} – ${dayMonth(now())}"
}

private val iosYellow = Color(0xFFFFCC00)

@Composable
private fun ScoreRing(fraction: () -> Float, diameter: Dp, stroke: Dp, track: Color, colors: List<Color>, content: @Composable () -> Unit) {
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            drawCircle(track, size.width / 2, style = Stroke(w))
            val f = fraction().coerceIn(0f, 1f)
            if (f > 0f) rotate(-90f) {
                drawArc(Brush.sweepGradient(colors), 0f, 360f * f, false, Offset.Zero, Size(size.width, size.height), style = Stroke(w, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

@Composable
private fun Header(s: WeekStats) {
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(150); appear.animateTo(1f, swiftSpring(0.9, 0.75, 0.001f)) }
    val shape = rounded(24.dp)
    Row(
        Modifier.fillMaxWidth()
            .softShadow(shape, NM.burgundy.copy(alpha = 0.25f), 14.dp, 8.dp)
            .background(Brush.linearGradient(listOf(NM.brandLight, NM.brand)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScoreRing({ appear.value * s.score / 100f }, 92.dp, 10.dp, NM.cream.copy(alpha = 0.25f), listOf(NM.warnOrange, iosYellow, NM.freshGreen)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${s.score}", style = T.style(28f, 33f, FontWeight.Bold, color = NM.cream))
                Text(L("score"), style = T.caption2.color(NM.cream.copy(alpha = 0.7f)))
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(L("WEEKLY REPORT"), style = T.caption.bold().color(NM.cream.copy(alpha = 0.7f)).copy(letterSpacing = 1.2.sp))
            Text(s.range, style = T.title3.bold().color(NM.cream))
            Text(L("{0} logged · {1} saved · {2} wasted", Lp(s.loggedDays, "day|days"), s.saved, s.wasted), style = T.caption.color(NM.cream.copy(alpha = 0.85f)))
        }
    }
}

@Composable
private fun Tile(emoji: String, value: String, title: String, sub: String, delta: Int?, goodWhenUp: Boolean?, modifier: Modifier) {
    GlassCard(modifier, radius = 18.dp, padding = 14.dp, spacing = 4.dp) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = T.title3)
            Spacer(Modifier.weight(1f))
            if (delta != null && delta != 0) {
                val color = if (goodWhenUp == null) NM.secondary else if (goodWhenUp == (delta > 0)) NM.freshGreen else NM.badRed
                Box(Modifier.background(NM.paper.copy(alpha = 0.6f), Capsule).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("${if (delta > 0) "▲" else "▼"} ${abs(delta)}", style = T.caption2.bold().color(color))
                }
            }
        }
        FitText(value, T.style(26f, 31f, FontWeight.Bold, color = NM.burgundy), minScale = 0.6f)
        FitText(title, T.caption.bold().color(NM.burgundy.copy(alpha = 0.8f)), minScale = 0.75f)
        Text(sub, style = T.caption2.color(NM.secondary), maxLines = 1)
    }
}

/** Лист «Твоя неделя». */
@Composable
fun WeekReportScreen(close: () -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val s = WeekStats(store)
    SheetScaffold(L("Your week"), trailing = { BarText(L("Done"), true, close) }, background = { LiveBackground() }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Header(s)
            NutrikSays(text = s.verdict.first, mood = s.verdict.second)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("🔥", if (s.avg > 0) "${s.avg}" else "—", L("avg kcal / day"), L("goal {0}", s.target), if (s.prevAvg > 0 && s.avg > 0) s.avg - s.prevAvg else null, null, Modifier.weight(1f))
                    Tile("🎯", "${s.onTarget}/7", L("days on target"), L("80–110% of goal"), null, null, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Tile("🦸", "${s.saved}", L("products saved"), L("{0} kept", Money(s.savedMoney, 2)), s.saved - s.prevSaved, true, Modifier.weight(1f))
                    Tile("🗑️", "${s.wasted}", L("thrown away"), if (s.wasted == 0) L("perfect!") else L("let's do better"), s.wasted - s.prevWasted, false, Modifier.weight(1f))
                }
            }
            GlassCard { WeekCaloriesChart() }
            if (s.topFoods.isNotEmpty()) GlassCard(spacing = 10.dp) {
                Text(L("Most eaten"), style = T.headline.color(NM.burgundy))
                s.topFoods.forEachIndexed { i, f ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(listOf("🥇", "🥈", "🥉")[minOf(i, 2)], style = T.body)
                        Text(f.first, style = T.title3)
                        Text(N(f.second), style = T.body.color(NM.burgundy), maxLines = 1, modifier = Modifier.weight(1f))
                        Text("×${f.third}", style = T.subheadline.bold().color(NM.secondary))
                    }
                }
            }
            s.weightDelta?.let { d ->
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("⚖️", style = T.title2)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(L("Weight this week"), style = T.headline.color(NM.burgundy))
                            Text(if (abs(d) < 0.05) L("Stable — no change") else L("{0} kg", (if (d > 0) "+" else "−") + f1(abs(d))), style = T.subheadline.color(NM.secondary))
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().pressable(0.97f, Haptic.LIGHT) { sheets.show { c -> WeekShareScreen(c) } }
                    .background(Brush.horizontalGradient(listOf(NM.brandLight, NM.brand)), Capsule).padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("square.and.arrow.up", NM.cream, 18.dp)
                Text(L("Share my week"), style = T.headline.color(NM.cream))
            }
            Text(L("Compared with the 7 days before. Tip: log meals by long-pressing a product under \"Add\"."), style = T.caption.color(NM.secondary), modifier = Modifier.padding(horizontal = 4.dp).padding(bottom = 30.dp))
        }
    }
}

// ── Карточка «Моя неделя» для соцсетей (картинка 1080×1350) ──

private val wine = Color(0xFF6A041C)
private val wineLight = Color(0xFF8E1A33)
private val cardCream = Color(0xFFF5F1E5)

private fun cardText(size: Float, weight: FontWeight = FontWeight.Normal, color: Color = cardCream, family: FontFamily = Sans) =
    T.style(size, size * 1.22f, weight, family, color)

/** Статичная карточка недели 360×450 «точек». Цвета фиксированные, чтобы картинка одинаково выглядела днём и ночью. */
@Composable
private fun WeekShareCard(s: WeekStats) {
    Box(Modifier.size(360.dp, 450.dp).clip(rounded(28.dp)).background(Brush.linearGradient(listOf(wineLight, wine)))) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.07f), 130.dp.toPx(), center + Offset(140.dp.toPx(), (-170).dp.toPx()))
            drawCircle(Color(0xFFFFB36B).copy(alpha = 0.10f), 110.dp.toPx(), center + Offset((-150).dp.toPx(), 190.dp.toPx()))
        }
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FitText(L("MY WEEK WITH NUTRIMATE"), cardText(13f, FontWeight.Bold, cardCream.copy(alpha = 0.7f)).copy(letterSpacing = 1.4.sp))
                    FitText(s.range, cardText(26f, FontWeight.Bold, family = Serif))
                }
                ScoreRing({ s.score / 100f }, 82.dp, 9.dp, cardCream.copy(alpha = 0.22f), listOf(Color(0xFFFF8F45), iosYellow, Color(0xFF6CC070))) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${s.score}", style = cardText(26f, FontWeight.Bold))
                        Text(L("score"), style = cardText(10f, color = cardCream.copy(alpha = 0.7f)))
                    }
                }
            }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(96.dp, 110.dp)) { NutrikView(s.verdict.second, size = 96.dp, clumsy = false) }
                Box(Modifier.weight(1f, fill = false).background(cardCream, rounded(18.dp)).padding(12.dp)) {
                    Text(s.verdict.first, style = cardText(15f, FontWeight.Medium, wine))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardStat("🦸", "${s.saved}", L("products saved"), Modifier.weight(1f))
                    CardStat("💰", Money(s.savedMoney, 2), L("money kept"), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CardStat("🗑️", "${s.wasted}", L("thrown away"), Modifier.weight(1f))
                    CardStat("🎯", "${s.onTarget}/7", L("days on target"), Modifier.weight(1f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("🥗 NutriMate", style = cardText(15f, FontWeight.Bold, family = Serif))
                FitText(L("Eat well · waste less · save the planet"), cardText(11f, color = cardCream.copy(alpha = 0.75f)), Modifier.weight(1f), minScale = 0.7f, textAlign = TextAlign.End)
            }
        }
    }
}

@Composable
private fun CardStat(emoji: String, value: String, title: String, modifier: Modifier) {
    val shape = rounded(16.dp)
    Row(
        modifier.heightIn(min = 62.dp).background(Color.White.copy(alpha = 0.10f), shape).border(1.dp, Color.White.copy(alpha = 0.16f), shape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Emoji(emoji, 27.dp)
        Column(Modifier.weight(1f)) {
            FitText(value, cardText(20f, FontWeight.Bold), minScale = 0.6f)
            Text(title, style = cardText(11f, color = cardCream.copy(alpha = 0.75f)), maxLines = 2)
        }
    }
}

private suspend fun shareImage(context: Context, bitmap: Bitmap, title: String) {
    val uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "nutrimate-week.png")
        val soft = bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: bitmap
        file.outputStream().use { soft.compress(Bitmap.CompressFormat.PNG, 100, it) }
        FileProvider.getUriForFile(context, context.packageName + ".share", file)
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TITLE, title)
        clipData = ClipData.newRawUri(title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Лист «Поделиться неделей»: превью карточки + системное меню «Поделиться». */
@Composable
fun WeekShareScreen(close: () -> Unit) {
    val store = LocalStore.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    val s = remember { WeekStats(store) }
    val title = L("My week with NutriMate")
    SheetScaffold(L("Share my week"), trailing = { BarText(L("Done"), true, close) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Spacer(Modifier.height(48.dp))
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                val width = if (maxWidth < 340.dp) maxWidth else 340.dp
                val targetPx = with(LocalDensity.current) { width.toPx() }
                // карточка всегда рисуется в 1080×1350 px, на экране — уменьшается до ширины листа
                Box(
                    Modifier.softShadow(rounded(26.dp), Color.Black.copy(alpha = 0.25f), 18.dp, 10.dp)
                        .layout { measurable, _ ->
                            val p = measurable.measure(Constraints())
                            val k = targetPx / p.width
                            layout(targetPx.roundToInt(), (p.height * k).roundToInt()) {
                                p.placeWithLayer(0, 0) { scaleX = k; scaleY = k; transformOrigin = TransformOrigin(0f, 0f) }
                            }
                        },
                ) {
                    CompositionLocalProvider(LocalDensity provides Density(3f, 1f)) {
                        Box(Modifier.drawWithContent { layer.record { this@drawWithContent.drawContent() }; drawLayer(layer) }) { WeekShareCard(s) }
                    }
                }
            }
            Text(L("Show your friends how much food you rescued this week 🌍"), style = T.subheadline.color(NM.secondary), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
            Row(
                Modifier.padding(horizontal = 24.dp).widthIn(max = 480.dp).fillMaxWidth()
                    .pressable(0.97f, Haptic.LIGHT) {
                        scope.launch {
                            runCatching { shareImage(context, layer.toImageBitmap().asAndroidBitmap(), title) }
                                .onFailure { System.err.println("NutriMate share failed: $it") }
                        }
                    }
                    .background(NM.brand, Capsule).padding(vertical = 15.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically,
            ) {
                SfIcon("square.and.arrow.up", NM.cream, 18.dp)
                Text(L("Share"), style = T.headline.color(NM.cream))
            }
        }
    }
}
