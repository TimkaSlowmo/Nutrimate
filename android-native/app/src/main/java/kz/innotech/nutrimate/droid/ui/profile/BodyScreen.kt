package kz.innotech.nutrimate.droid.ui.profile

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.BMICategory
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.SectionTitle
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Зона шкалы: от и до (в единицах шкалы) и цвет. */
internal data class GaugeZone(val from: Double, val to: Double, val color: Color)

private val bmiZones by lazy {
    listOf(
        GaugeZone(14.0, 18.5, BMICategory.UNDER.zoneColor()),
        GaugeZone(18.5, 25.0, BMICategory.NORMAL.zoneColor()),
        GaugeZone(25.0, 30.0, BMICategory.OVER.zoneColor()),
        GaugeZone(30.0, 40.0, BMICategory.OBESE.zoneColor()),
    )
}

/** Полукруглый прибор «как в машине»: цветные зоны, деления, подписи и стрелка с пружиной. */
@Composable
internal fun DialGauge(
    value: Double, from: Double, to: Double, zones: List<GaugeZone>, modifier: Modifier = Modifier,
    labels: List<Pair<Double, String>> = emptyList(), minorStep: Double = 1.0, lineWidth: Float = 16f,
) {
    fun frac(v: Double) = ((v - from) / (to - from)).toFloat()
    val target = frac(value.coerceIn(from, to))
    val shown = remember { Animatable(0f) }
    var awake by remember { mutableStateOf(false) }
    // стрелка «просыпается» как в машине: до упора и обратно на значение
    LaunchedEffect(target) {
        if (!awake) {
            val sweep = launch { shown.animateTo(1f, tween(450, easing = EaseOut)) }
            delay(500)
            sweep.cancel()
            awake = true
            shown.animateTo(target, swiftSpring(1.1, 0.45, 0.0005f))
        } else shown.animateTo(target, swiftSpring(0.9, 0.5, 0.0005f))
    }
    val m = rememberTextMeasurer()
    val labelStyle = T.style(11f, 13f, FontWeight.Bold, color = NM.cream.copy(alpha = 0.85f))
    val cream = NM.cream
    val hub = NM.brand
    val spoken = f1(value)
    Canvas(modifier.semantics { contentDescription = spoken }) {
        val radius = max(10.dp.toPx(), min(size.width / 2 - 14.dp.toPx(), size.height - 22.dp.toPx()))
        val c = Offset(size.width / 2, 12.dp.toPx() + radius)
        val lw = lineWidth.dp.toPx()
        fun point(a: Double, r: Float) = Offset(c.x + r * cos(a).toFloat(), c.y - r * sin(a).toFloat())
        fun angle(f: Float) = PI * (1 - f)
        val oval = Rect(c.x - radius, c.y - radius, c.x + radius, c.y + radius)
        fun arc(f0: Float, f1: Float) = Path().apply { arcTo(oval, 180f + 180f * f0, 180f * (f1 - f0), true) }
        drawPath(arc(0f, 1f), Color.White.copy(alpha = 0.08f), style = Stroke(lw + 8.dp.toPx(), cap = StrokeCap.Round))
        for (z in zones) {
            val p = arc(frac(z.from), frac(z.to))
            // «свечение» зоны
            drawIntoCanvas { canvas ->
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = lw
                    color = z.color.copy(alpha = 0.55f).toArgb()
                    maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.nativeCanvas.drawPath(p.asAndroidPath(), paint)
            }
            drawPath(p, z.color, style = Stroke(lw, cap = StrokeCap.Butt))
        }
        var v = from
        while (v <= to + 0.0001) {
            val a = angle(frac(v))
            drawLine(Color.White.copy(alpha = 0.35f), point(a, radius - lw / 2 - 4.dp.toPx()), point(a, radius - lw / 2 - 9.dp.toPx()), 1.dp.toPx())
            v += minorStep
        }
        for ((lv, text) in labels) {
            val a = angle(frac(lv))
            drawLine(Color.White.copy(alpha = 0.9f), point(a, radius + lw / 2 + 1.dp.toPx()), point(a, radius - lw / 2 - 13.dp.toPx()), 2.dp.toPx())
            val r = m.measure(text, labelStyle)
            val at = point(a, radius - lw / 2 - 26.dp.toPx())
            drawText(r, topLeft = Offset(at.x - r.size.width / 2f, at.y - r.size.height / 2f))
        }
        // стрелка со свечением
        val a = angle(shown.value.coerceIn(-0.04f, 1.04f))
        val tip = point(a, radius - 14.dp.toPx())
        val left = point(a + PI / 2, 5.dp.toPx())
        val back = point(a + PI, 14.dp.toPx())
        val right = point(a - PI / 2, 5.dp.toPx())
        val needle = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(back.x, back.y)
            lineTo(right.x, right.y)
            close()
        }
        drawIntoCanvas { canvas ->
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = Color(0xFFFF6B3D).copy(alpha = 0.8f).toArgb()
                maskFilter = BlurMaskFilter(6.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.nativeCanvas.drawPath(needle.asAndroidPath(), paint)
        }
        val b = needle.getBounds()
        drawPath(needle, Brush.verticalGradient(listOf(Color(0xFFFFE7A3), Color(0xFFFF6B3D)), startY = b.top, endY = max(b.bottom, b.top + 1f)))
        // ступица
        drawCircle(Color.Black.copy(alpha = 0.25f), 12.dp.toPx(), c + Offset(0f, 2.dp.toPx()))
        drawCircle(Brush.radialGradient(listOf(cream, Color(0xFF9C8E7A)), center = c - Offset(11.dp.toPx(), 11.dp.toPx()), radius = 22.dp.toPx()), 11.dp.toPx(), c)
        drawCircle(hub, 4.dp.toPx(), c)
    }
}

/** Тёмная «приборная панель» в фирменном бордовом. */
@Composable
private fun DashboardPanel(content: @Composable ColumnScope.() -> Unit) {
    val shape = rounded(26.dp)
    Column(
        Modifier.fillMaxWidth()
            .softShadow(shape, NM.burgundy.copy(alpha = 0.35f), 16.dp, 8.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF4A0314), Color(0xFF22010A))), shape)
            .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.12f), 0.5f to Color.Transparent, 1f to Color.Transparent), shape)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.05f))), shape)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, content = content,
    )
}

private fun panelCaps() = T.style(12f, 15f, FontWeight.ExtraBold, color = NM.cream.copy(alpha = 0.7f)).copy(letterSpacing = 1.5.sp)

@Composable
private fun BmiPanel(p: Profile) {
    val cat = p.bmiCategory
    DashboardPanel {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                FitText(L("BODY MASS INDEX"), panelCaps(), Modifier.weight(1f), minScale = 0.7f)
                Text(L("{0} cm · {1} kg", p.height.toInt(), f1(p.weight)), style = T.style(12f, 15f, FontWeight.SemiBold, color = NM.cream.copy(alpha = 0.7f)))
            }
            DialGauge(p.bmi, 14.0, 40.0, bmiZones, Modifier.fillMaxWidth().height(180.dp), listOf(14.0 to "14", 18.5 to "18.5", 25.0 to "25", 30.0 to "30", 40.0 to "40"))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val c = cat.zoneColor()
                Text(f1(p.bmi), style = T.style(44f, 52f, FontWeight.Bold, color = NM.cream).copy(shadow = Shadow(c.copy(alpha = 0.6f), blurRadius = 28f), fontFeatureSettings = "tnum"))
                Box(Modifier.background(c.copy(alpha = 0.22f), Capsule).border(1.dp, c.copy(alpha = 0.8f), Capsule).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text("${cat.emoji} ${cat.title}", style = T.subheadline.bold().color(c))
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                val legend = listOf(L("Under") to BMICategory.UNDER, L("Healthy") to BMICategory.NORMAL, L("Over") to BMICategory.OVER, L("Obesity") to BMICategory.OBESE)
                for ((t, zone) in legend) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(zone.zoneColor(), CircleShape))
                        Text(t, style = T.style(11f, 13f, FontWeight.SemiBold, color = NM.cream.copy(alpha = 0.8f)), maxLines = 1)
                    }
                }
            }
            RangeBar(p, Modifier.padding(top = 10.dp))
        }
    }
}

/** Полоса «здоровый вес для твоего роста» с маркером текущего веса. */
@Composable
private fun RangeBar(p: Profile, modifier: Modifier) {
    val r = p.healthyRange
    val lo = r.start - 12
    val hi = r.endInclusive + 12
    val f by animateFloatAsState(((p.weight - lo) / (hi - lo)).coerceIn(0.0, 1.0).toFloat(), swiftSpring(0.6, 0.8), label = "weightMark")
    val f0 = ((r.start - lo) / (hi - lo)).toFloat()
    val fEnd = ((r.endInclusive - lo) / (hi - lo)).toFloat()
    val distance = when {
        p.weight < r.start -> L("You're {0} kg below the healthy range.", f1(r.start - p.weight))
        p.weight > r.endInclusive -> L("You're {0} kg above the healthy range.", f1(p.weight - r.endInclusive))
        else -> L("You're inside the healthy range 🎉")
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(L("Healthy weight for {0} cm: {1}–{2} kg", p.height.toInt(), r.start.roundToInt(), r.endInclusive.roundToInt()), style = T.footnote.semibold().color(NM.cream))
        BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp)) {
            val w = maxWidth
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.1f), Capsule))
            Box(Modifier.offset(x = w * f0).width(w * (fEnd - f0)).height(16.dp).background(BMICategory.NORMAL.zoneColor().copy(alpha = 0.85f), Capsule))
            Box(
                Modifier.offset(x = w * f - 8.dp).size(16.dp).softShadow(CircleShape, Color.Black.copy(alpha = 0.4f), 2.dp)
                    .background(NM.cream, CircleShape).border(3.dp, p.bmiCategory.zoneColor(), CircleShape),
            )
        }
        Text(distance, style = T.caption.color(NM.cream.copy(alpha = 0.75f)))
    }
}

private fun advice(p: Profile): Pair<String, NutrikMood> = when (p.bmiCategory) {
    BMICategory.UNDER ->
        if (p.goal > 0) L("Great plan! Add an extra snack: nuts, kurt, yogurt, peanut butter toast 🥜 Small steps every day.") to NutrikMood.EATING
        else L("You're a bit light. Try the \"Gain\" goal — I'll add ~300 kcal a day with tasty, filling food 🍲") to NutrikMood.HAPPY
    BMICategory.NORMAL -> L("Your weight is in the healthy zone! Keep eating well and wasting nothing 💚") to NutrikMood.CHEER
    BMICategory.OVER ->
        if (p.goal < 0) L("Nice! Fill half the plate with veggies, drink water, and keep moving 🥗 No crash diets.") to NutrikMood.HAPPY
        else L("A little above the healthy zone. A gentle \"Lose\" goal and more walks can help 🚶") to NutrikMood.HAPPY
    BMICategory.OBESE -> L("Let's take care of you step by step 🤝 A gentle \"Lose\" goal and a chat with a doctor are a great start.") to NutrikMood.HAPPY
}

/** «Топливо» на сегодня. */
@Composable
private fun FuelPanel(eaten: Int, goal: Int) {
    val target = max(1, goal)
    val f = eaten.toDouble() / target
    val status = if (f < 0.25) L("Tank almost empty ⛽ — time to eat") else if (f < 0.85) L("Refuel during the day 🍽️") else if (f <= 1.1) L("Tank full — goal reached 🎯") else L("Over the goal today 🛑")
    val zones = remember {
        listOf(GaugeZone(0.0, 0.25, Color(0xFFFF4D4D)), GaugeZone(0.25, 0.85, Color(0xFFFFB020)), GaugeZone(0.85, 1.1, Color(0xFF3CCB6C)), GaugeZone(1.1, 1.3, Color(0xFFFF6B3D)))
    }
    DashboardPanel {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DialGauge(min(1.3, f), 0.0, 1.3, zones, Modifier.size(150.dp, 95.dp), listOf(0.0 to "E", 0.5 to "½", 1.0 to "F"), minorStep = 0.1, lineWidth = 10f)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FitText(L("FUEL TODAY"), panelCaps(), minScale = 0.7f)
                val loc = AppLang.current.locale
                FitText("${String.format(loc, "%,d", eaten)} / ${String.format(loc, "%,d", target)}", T.style(24f, 29f, FontWeight.Bold, color = NM.cream).copy(fontFeatureSettings = "tnum"))
                Text(L("kcal"), style = T.caption.color(NM.cream.copy(alpha = 0.7f)))
                Text(status, style = T.caption.semibold().color(NM.cream.copy(alpha = 0.9f)))
            }
        }
    }
}

@Composable
private fun PlanRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = T.subheadline, modifier = Modifier.weight(1f))
        Text(value, style = T.subheadline.semibold().color(NM.burgundy).copy(fontFeatureSettings = "tnum"))
    }
}

/** Как считается цель. */
@Composable
private fun PlanCard() {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val p = store.data.profile
    val a = p.activity.coerceIn(0, 4)
    GlassCard(spacing = 12.dp) {
        SectionTitle(L("Your daily plan"))
        Text(L("Goal"), style = T.subheadline.semibold().color(NM.burgundy))
        Segmented(listOf(-1 to L("📉 Lose"), 0 to L("⚖️ Keep"), 1 to L("📈 Gain")), p.goal) { v -> store.updateProfile { it.copy(goal = v) } }
        Text(L("Activity"), style = T.subheadline.semibold().color(NM.burgundy))
        Row(
            Modifier.fillMaxWidth().pressable(0.98f) {
                sheets.menu(L("Activity"), Profile.activityTitles.mapIndexed { i, t -> ActionItem(L(t), icon = if (i == a) "checkmark" else null) { store.updateProfile { it.copy(activity = i) } } })
            }.background(NM.burgundy.copy(alpha = 0.07f), rounded(14.dp)).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(L(Profile.activityTitles[a]), style = T.body.color(NM.burgundy), modifier = Modifier.weight(1f))
            PiIcon(Pi.upDown, NM.burgundy.copy(alpha = 0.6f), 14.dp)
        }
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(NM.separator))
        PlanRow(L("🔥 Body at rest (BMR)"), L("{0} kcal", p.bmr))
        PlanRow(L("🏃 × activity {0}", Profile.activityFactor[a]), L("{0} kcal", p.maintenance))
        if (p.goalAdjust != 0) PlanRow(if (p.goalAdjust > 0) L("📈 + for gaining") else L("📉 − for losing"), L("{0} kcal", (if (p.goalAdjust > 0) "+" else "") + p.goalAdjust))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Daily goal"), style = T.headline.color(NM.burgundy), modifier = Modifier.weight(1f))
            val k by animateIntAsState(store.targetCalories, swiftSpring(0.5, 0.8), label = "target")
            Text(L("{0} kcal", k), style = T.title3.bold().color(NM.burgundy))
        }
        Text(L("Keeping your weight needs about {0} kcal a day. The rest-only number ({1}) is what your body burns lying in bed.", p.maintenance, p.bmr), style = T.caption.color(NM.secondary))
    }
}

@Composable
private fun WeightCard() {
    val store = LocalStore.current
    val focus = LocalFocusManager.current
    val p = store.data.profile
    var newWeight by rememberSaveable { mutableStateOf("") }
    fun log() {
        val kg = parseWeight(newWeight) ?: return
        store.addWeight(kg)
        newWeight = ""
        focus.clearFocus()
        store.say(L("⚖️ {0} kg logged", f1(kg)))
    }
    GlassCard(spacing = 12.dp) {
        SectionTitle(L("Weight tracker"))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.weight(1f).background(NM.burgundy.copy(alpha = 0.07f), rounded(14.dp)).padding(12.dp)) {
                PlainField(
                    newWeight, { newWeight = it }, L("Today's weight, kg"), Modifier.fillMaxWidth(),
                    keyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    actions = KeyboardActions(onDone = { if (parseWeight(newWeight) != null) log() else focus.clearFocus() }),
                )
            }
            SoftButton(L("Log"), Modifier.alpha(if (newWeight.isEmpty()) 0.5f else 1f)) { log() }
        }
        Stepper(L("Height: {0} cm", p.height.toInt()), p.height.toInt(), 120..220) { v -> store.updateProfile { it.copy(height = v.toDouble()) } }
        Stepper(L("Age: {0}", p.age), p.age, 10..100) { v -> store.updateProfile { it.copy(age = v) } }
        WeightChart(store.data.weights)
    }
}

/** Экран «Body»: прибор ИМТ, «топливо», план калорий и вес. */
@Composable
fun BodyScreen(close: () -> Unit) {
    val store = LocalStore.current
    SheetScaffold(L("Body dashboard"), trailing = { BarText(L("Done"), true, close) }, background = { LiveBackground() }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val p = store.data.profile
            BmiPanel(p)
            val (text, mood) = advice(p)
            NutrikSays(text = text, mood = mood, size = 70.dp)
            FuelPanel(store.eatenToday, store.targetCalories)
            PlanCard()
            WeightCard()
            Text(
                L("BMI is a quick screening number for adults 18+. It doesn't see muscles or body shape — this isn't medical advice. If you're worried about your weight, talk to a doctor."),
                style = T.caption2.color(NM.secondary), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp).padding(bottom = 30.dp),
            )
        }
    }
}
