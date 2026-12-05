package kz.innotech.nutrimate.droid.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.WeightEntry
import kz.innotech.nutrimate.droid.data.localDate
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import java.time.format.TextStyle as DateTextStyle

/** «Круглый» шаг оси: 1, 2, 5 × 10ⁿ. */
internal fun niceStep(raw: Double): Double {
    if (raw <= 0) return 1.0
    val p = 10.0.pow(floor(log10(raw)))
    val m = raw / p
    return (if (m <= 1) 1.0 else if (m <= 2) 2.0 else if (m <= 5) 5.0 else 10.0) * p
}

private fun grouped(v: Int) = String.format(AppLang.current.locale, "%,d", v)

private fun gridColor() = NM.separator.copy(alpha = 0.18f)

private fun DrawScope.text(m: TextMeasurer, s: String, style: TextStyle, x: Float, y: Float) {
    drawText(m.measure(s, style, softWrap = false, maxLines = 1), topLeft = Offset(x, y))
}

/** Значение оси справа, по центру линии сетки. */
private fun DrawScope.axisValue(m: TextMeasurer, s: String, style: TextStyle, x: Float, centerY: Float) {
    val r = m.measure(s, style, softWrap = false, maxLines = 1)
    drawText(r, topLeft = Offset(x, centerY - r.size.height / 2f))
}

private fun DrawScope.bar(color: Color, x: Float, y: Float, w: Float, h: Float) {
    if (h <= 0f) return
    val r = min(5.dp.toPx(), min(w, h) / 2)
    drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.18f), color), startY = y, endY = y + h), Offset(x, y), Size(w, h), CornerRadius(r, r))
}

/** Калории за 7 дней со линией цели. */
@Composable
fun WeekCaloriesChart(modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val days = store.caloriesByDay(7)
    val target = store.targetCalories
    val logged = days.filter { it.value > 0 }
    val avg = if (logged.isEmpty()) 0 else logged.sumOf { it.value } / logged.size
    val m = rememberTextMeasurer()
    val axis = T.caption2.color(NM.secondary)
    val goalStyle = T.caption2.bold().color(NM.freshGreen)
    val goalText = L("goal {0}", target)
    val barColor = NM.burgundy
    val overColor = NM.warnOrange
    val goalColor = NM.freshGreen
    val grid = gridColor()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Last 7 days"), style = T.headline.color(NM.burgundy), modifier = Modifier.weight(1f))
            Text(if (avg > 0) L("avg {0} kcal", avg) else L("no data yet"), style = T.caption.bold().color(NM.secondary))
        }
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val maxV = max(days.maxOfOrNull { it.value } ?: 0, target).coerceAtLeast(1)
            val step = niceStep(maxV / 3.0)
            val top = ceil(maxV / step) * step
            val ticks = (0..(top / step).roundToInt()).map { (it * step).roundToInt() }
            val axisW = m.measure(grouped(top.roundToInt()), axis).size.width + 4.dp.toPx()
            val plotW = size.width - axisW
            val y0 = 7.dp.toPx()
            val plotH = size.height - y0 - 18.dp.toPx()
            fun y(v: Double) = y0 + plotH * (1 - v / top).toFloat()
            for (t in ticks) {
                drawLine(grid, Offset(0f, y(t.toDouble())), Offset(plotW, y(t.toDouble())), 1.dp.toPx())
                axisValue(m, grouped(t), axis, plotW + 4.dp.toPx(), y(t.toDouble()))
            }
            val slot = plotW / max(1, days.size)
            days.forEachIndexed { i, d ->
                val w = slot * 0.7f
                bar(if (d.value > target) overColor else barColor, i * slot + (slot - w) / 2, y(d.value.toDouble()), w, y(0.0) - y(d.value.toDouble()))
                val weekday = localDate(d.day).dayOfWeek.getDisplayName(DateTextStyle.NARROW_STANDALONE, AppLang.current.locale).uppercase(AppLang.current.locale)
                text(m, weekday, axis, i * slot + 7.dp.toPx(), y(0.0) + 4.dp.toPx())
            }
            val gy = y(target.toDouble())
            drawLine(goalColor, Offset(0f, gy), Offset(plotW, gy), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())))
            val r = m.measure(goalText, goalStyle)
            drawText(r, topLeft = Offset(0f, gy - r.size.height - 3.dp.toPx()))
        }
    }
}

/** Гладкая кривая Catmull–Rom через все точки. */
private fun smoothPath(pts: List<Offset>): Path {
    val p = Path()
    if (pts.isEmpty()) return p
    p.moveTo(pts[0].x, pts[0].y)
    for (i in 0 until pts.size - 1) {
        val a = pts[max(0, i - 1)]
        val b = pts[i]
        val c = pts[i + 1]
        val d = pts[min(pts.size - 1, i + 2)]
        p.cubicTo(b.x + (c.x - a.x) / 6, b.y + (c.y - a.y) / 6, c.x - (d.x - b.x) / 6, c.y - (d.y - b.y) / 6, c.x, c.y)
    }
    return p
}

/** График веса. */
@Composable
fun WeightChart(entries: List<WeightEntry>, modifier: Modifier = Modifier) {
    val sorted = entries.sortedBy { it.date }
    val lo = (sorted.minOfOrNull { it.kg } ?: 60.0) - 2
    val hi = (sorted.maxOfOrNull { it.kg } ?: 80.0) + 2
    val m = rememberTextMeasurer()
    val axis = T.caption2.color(NM.secondary)
    val line = NM.burgundy
    val grid = gridColor()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (sorted.size > 1) {
            val first = sorted.first()
            val diff = sorted.last().kg - first.kg
            Text(
                L("{0} kg since {1}", (if (diff > 0) "+" else "") + f1(diff), dayMonth(first.date)),
                style = T.caption.bold().color(if (abs(diff) < 0.05) NM.secondary else NM.burgundy),
            )
        }
        // даты подписей считаются вне Canvas: форматирование зависит от языка
        val t0 = sorted.firstOrNull()?.date ?: 0L
        val span = ((sorted.lastOrNull()?.date ?: 0L) - t0).coerceAtLeast(1)
        val count = min(4, sorted.size)
        val dates = (0 until count).map { k -> val t = if (count == 1) t0 else t0 + span * k / (count - 1); t to dayMonth(t) }
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            if (sorted.isEmpty()) return@Canvas
            val step = niceStep((hi - lo) / 4)
            val ticks = generateSequence(ceil(lo / step) * step) { it + step }.takeWhile { it <= hi + 1e-9 }.toList()
            fun tickText(v: Double) = if (step < 1) f1(v) else v.roundToInt().toString()
            val axisW = m.measure(tickText(hi), axis).size.width + 6.dp.toPx()
            val plotW = size.width - axisW
            val y0 = 6.dp.toPx()
            val plotH = size.height - y0 - 18.dp.toPx()
            fun y(v: Double) = y0 + plotH * (1 - (v - lo) / (hi - lo)).toFloat()
            val inset = 4.dp.toPx()
            fun x(t: Long) = if (sorted.size == 1) plotW / 2 else inset + (plotW - inset * 2) * ((t - t0).toDouble() / span).toFloat()
            for (t in ticks) {
                drawLine(grid, Offset(0f, y(t)), Offset(plotW, y(t)), 1.dp.toPx())
                axisValue(m, tickText(t), axis, plotW + 6.dp.toPx(), y(t))
            }
            val pts = sorted.map { Offset(x(it.date), y(it.kg)) }
            val curve = smoothPath(pts)
            val area = Path().apply {
                addPath(curve)
                lineTo(pts.last().x, y(lo))
                lineTo(pts.first().x, y(lo))
                close()
            }
            clipRect(0f, 0f, plotW, y(lo)) {
                drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.25f), line.copy(alpha = 0.02f)), startY = pts.minOf { it.y }, endY = y(lo)))
            }
            drawPath(curve, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            for (p in pts) drawCircle(line, 3.2.dp.toPx(), p)
            // до четырёх подписей дат, без наложений
            var right = -1f
            for ((t, label) in dates) {
                val r = m.measure(label, axis)
                val px = (x(t) - r.size.width / 2f).coerceIn(0f, max(0f, plotW - r.size.width))
                if (px > right) {
                    drawText(r, topLeft = Offset(px, y(lo) + 4.dp.toPx()))
                    right = px + r.size.width + 6.dp.toPx()
                }
            }
        }
        if (sorted.size < 2) Text(L("Log your weight a few times to see the trend 📈"), style = T.caption.color(NM.secondary))
    }
}

/** Столбики «спасено / выброшено» по неделям. */
@Composable
internal fun EcoWeeksChart(modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val weeks = store.ecoByWeek(6)
    val labels = weeks.map { dayMonth(it.week) }
    val m = rememberTextMeasurer()
    val axis = T.caption2.color(NM.secondary)
    val saved = NM.freshGreen
    val wasted = NM.badRed
    val grid = gridColor()
    Canvas(modifier.fillMaxWidth().height(172.dp)) {
        val maxV = max(1, weeks.maxOfOrNull { max(it.saved, it.wasted) } ?: 1)
        val step = max(1.0, niceStep(maxV / 4.0))
        val top = ceil(maxV / step) * step
        val axisW = m.measure(top.roundToInt().toString(), axis).size.width + 8.dp.toPx()
        val plotW = size.width - axisW
        val y0 = 7.dp.toPx()
        val plotH = size.height - y0 - 18.dp.toPx()
        fun y(v: Double) = y0 + plotH * (1 - v / top).toFloat()
        var t = 0.0
        while (t <= top + 1e-9) {
            drawLine(grid, Offset(0f, y(t)), Offset(plotW, y(t)), 1.dp.toPx())
            axisValue(m, t.roundToInt().toString(), axis, plotW + 8.dp.toPx(), y(t))
            t += step
        }
        val slot = plotW / max(1, weeks.size)
        val w = slot * 0.25f
        weeks.forEachIndexed { i, wk ->
            bar(saved, i * slot + slot * 0.17f, y(wk.saved.toDouble()), w, y(0.0) - y(wk.saved.toDouble()))
            bar(wasted, i * slot + slot * 0.52f, y(wk.wasted.toDouble()), w, y(0.0) - y(wk.wasted.toDouble()))
            text(m, labels[i], axis, i * slot + 4.dp.toPx(), y(0.0) + 4.dp.toPx())
        }
    }
}

/** Кольцевая диаграмма причин. */
@Composable
internal fun Donut(values: List<Int>, colors: List<Color>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val total = values.sum().coerceAtLeast(1)
        val outer = size.minDimension / 2
        val thick = outer * (1 - 0.58f)
        val mid = outer - thick / 2
        val gap = if (values.size > 1) Math.toDegrees((2.dp.toPx() / mid).toDouble()).toFloat() else 0f
        var start = -90f
        values.forEachIndexed { i, v ->
            val sweep = 360f * v / total
            drawArc(colors[i % colors.size], start + gap / 2, max(0.5f, sweep - gap), false, Offset(center.x - mid, center.y - mid), Size(mid * 2, mid * 2), style = Stroke(thick))
            start += sweep
        }
    }
}
