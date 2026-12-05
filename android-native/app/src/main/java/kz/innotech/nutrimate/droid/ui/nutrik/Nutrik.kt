package kz.innotech.nutrimate.droid.ui.nutrik

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Нутрик — маскот NutriMate: чиби-кошечка на коротких ножках, чёрное каре с ушками,
 * бежевая рубашка-оверсайз с красным бантом, хвост и листик-заколка (порт Nutrik.swift).
 * Рисуется целиком в Canvas.
 */
enum class NutrikMood { HAPPY, SAD, EATING, WAVE, SLEEPY, RUN, FALL, TALK, CHEER }

/** true — Нутрик замирает (например, пока список прокручивается). */
val LocalNutrikPaused = compositionLocalOf { false }

@Composable
fun NutrikView(
    mood: NutrikMood = NutrikMood.HAPPY,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    /** Эмодзи продукта в лапке (для EATING) */
    food: String? = null,
    /** Нутрик неуклюжий: по нажатию иногда спотыкается и падает. */
    clumsy: Boolean = true,
    /** false — нажатия проходят к родителю (Нутрик-помощник: нажатие = убежать). */
    tappable: Boolean = true,
) {
    var tripping by remember { mutableStateOf(false) }
    val tilt = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHaptics.current
    val shown = if (tripping) NutrikMood.FALL else mood
    val paused = LocalNutrikPaused.current

    // Время читается только в фазе рисования: каждый кадр перерисовывается Canvas, без рекомпозиции.
    val time = remember { mutableDoubleStateOf(System.nanoTime() / 1e9) }
    val fast = shown == NutrikMood.RUN || shown == NutrikMood.FALL || shown == NutrikMood.CHEER || shown == NutrikMood.EATING
    LaunchedEffect(fast, paused) {
        if (paused) return@LaunchedEffect
        // спокойные настроения — 30 кадров, бег/падение/радость/еда — 60
        val minStep = if (fast) 1.0 / 66.0 else 1.0 / 33.0
        while (true) {
            withFrameNanos { n ->
                val t = n / 1e9
                if (abs(t - time.doubleValue) >= minStep) time.doubleValue = t
            }
        }
    }

    val textPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }

    fun tap() {
        if (tripping) return
        if (clumsy && Random.nextInt(4) == 0) {
            haptics.play(Haptic.HEAVY)
            tripping = true
            scope.launch { tilt.animateTo(1f, swiftSpring(0.35, 0.5)) }
            scope.launch {
                delay(1400)
                haptics.play(Haptic.SOFT)
                tripping = false
                tilt.animateTo(0f, swiftSpring(0.5, 0.55))
            }
            return
        }
        haptics.play(Haptic.SOFT)
        scope.launch {
            val up = launch { hop.animateTo(1f, swiftSpring(0.18, 0.4)) }
            delay(150)
            up.cancel()
            hop.animateTo(0f, swiftSpring(0.4, 0.35))
        }
    }

    Canvas(
        modifier
            .size(size, size * 1.15f)
            .semantics { contentDescription = "Nutrik the mascot" }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1f)
                scaleX = 1f + 0.08f * hop.value
                scaleY = 1f - 0.10f * hop.value
            }
            .graphicsLayer {
                transformOrigin = TransformOrigin(0f, 1f)
                rotationZ = -78f * tilt.value
                translationY = size.toPx() * 0.08f * tilt.value
            }
            .then(if (tappable) Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { tap() } else Modifier),
    ) {
        NutrikPainter(time.doubleValue, shown, food, textPaint).run { draw() }
    }
}

private val Hair = Color(0xFF1E1A1D)
private val Skin = Color(0xFFFFE6D3)
private val Shirt = Color(0xFFE9D7B9)
private val ShirtDark = Color(0xFFC9B48F)
private val BowRed = Color(0xFFC8102E)
private val Leaf = Color(0xFF5DA34A)
private val Blush = Color(0xFFF4A3A8)
private val Shoe = Color(0xFF6A041C)
private val Crumb = Color(0xFFB07A3A)
private val BrowColor = Color(0xFF5A3A34)
private val MouthColor = Color(0xFF8B2635)

private class Brow(val inner: Double, val outer: Double, val arch: Double)

private class NutrikPainter(val t: Double, val mood: NutrikMood, val food: String?, val textPaint: Paint) {

    fun DrawScope.draw() {
        // Логические координаты 100 × 115
        val s = min(size.width / 100.0, size.height / 115.0)
        val ox = (size.width - 100 * s) / 2
        val oy = (size.height - 115 * s) / 2
        val bob = when (mood) {
            NutrikMood.SLEEPY -> sin(t * 1.2) * 0.8
            NutrikMood.RUN -> abs(sin(t * 9)) * -3.5
            NutrikMood.CHEER -> abs(sin(t * 5)) * -6
            NutrikMood.FALL -> 0.0
            else -> (sin(t * 2.2) + 1) * -0.7   // спокойное дыхание без рывков
        }
        fun p(x: Double, y: Double) = Offset((ox + x * s).toFloat(), (oy + (y + bob) * s).toFloat())
        fun pf(x: Double, y: Double) = Offset((ox + x * s).toFloat(), (oy + y * s).toFloat()) // без подпрыгивания
        fun u(v: Double) = (v * s).toFloat()
        fun abs0(x: Double, y: Double, w: Double, h: Double) =
            Rect(Offset((ox + x * s).toFloat(), (oy + y * s).toFloat()), Size(u(w), u(h)))
        fun r(x: Double, y: Double, w: Double, h: Double) = Rect(p(x, y), Size(u(w), u(h)))
        fun oval(rect: Rect, color: Color) = drawOval(color, rect.topLeft, rect.size)
        fun round(rect: Rect, radius: Double, color: Color) = drawRoundRect(color, rect.topLeft, rect.size, CornerRadius(u(radius)))
        fun line(width: Double) = Stroke(u(width), cap = StrokeCap.Round)
        fun path(block: Path.() -> Unit) = Path().apply(block)
        fun Path.move(a: Offset) = moveTo(a.x, a.y)
        fun Path.lineP(a: Offset) = lineTo(a.x, a.y)
        fun Path.quad(to: Offset, c: Offset) = quadraticTo(c.x, c.y, to.x, to.y)

        // Тень
        val shadowW = 44 - bob * 2
        oval(abs0(50 - shadowW / 2, 108.0, shadowW, 6.0), Color.Black.copy(alpha = 0.10f))

        // Пыль из-под ножек при беге
        if (mood == NutrikMood.RUN) {
            for (k in 0..2) {
                val ph = (t * 2.2 + k / 3.0) % 1.0
                val d = 4 + ph * 7
                oval(abs0(30 - ph * 22 - d / 2, 104 - ph * 6 - d / 2, d, d), ShirtDark.copy(alpha = (0.45 * (1 - ph)).toFloat()))
            }
        }

        // Хвост (виляет)
        val wag = sin(t * (if (mood == NutrikMood.RUN) 9.0 else 3.2)) * 6
        drawPath(
            path {
                move(p(66.0, 92.0))
                val c1 = p(82.0, 96.0); val c2 = p(90.0, 84.0); val to = p(86 + wag, 70.0)
                cubicTo(c1.x, c1.y, c2.x, c2.y, to.x, to.y)
            },
            Hair, style = line(4.5),
        )

        // Ножки — короткие, переступают
        val running = mood == NutrikMood.RUN
        val step = if (mood == NutrikMood.SLEEPY || mood == NutrikMood.FALL) 0.0 else sin(t * (if (running) 18.0 else 5.2)) * (if (running) 4.0 else 1.3)
        for ((x, ph) in listOf(40.0 to step, 54.0 to -step)) {
            val dx = if (running) ph else 0.0
            val lift = if (running) max(0.0, ph) * 0.9 else 0.0
            round(abs0(x + dx, 98 + ph * 0.5 + bob * 0.4 - lift, 7.0, 10.0), 3.0, Skin)
            oval(abs0(x - 1.5 + dx, 105 + ph * 0.5 - lift, 10.0, 5.0), Shoe)
        }

        // Рубашка-оверсайз (трапеция со скруглением), чуть мятая
        val body = path {
            move(p(36.0, 64.0))
            quad(p(64.0, 64.0), p(50.0, 60.0))
            quad(p(72.0, 100.0), p(71.0, 80.0))
            quad(p(28.0, 100.0), p(50.0, 104.0))
            quad(p(36.0, 64.0), p(29.0, 80.0))
        }
        drawPath(body, Brush.linearGradient(listOf(Shirt, ShirtDark), start = p(50.0, 62.0), end = p(50.0, 102.0)))
        drawPath(body, ShirtDark.copy(alpha = 0.9f), style = Stroke(u(0.8)))
        // складки и пуговицы
        drawPath(
            path {
                move(p(44.0, 80.0)); quad(p(42.0, 96.0), p(41.0, 88.0))
                move(p(58.0, 82.0)); quad(p(60.0, 95.0), p(61.0, 88.0))
            },
            ShirtDark, style = Stroke(u(0.7)),
        )
        for (y in listOf(76.0, 84.0, 92.0)) oval(r(49.2, y, 1.8, 1.8), ShirtDark)
        // крошка на рубашке (неряшливость)
        oval(r(55.0, 88.0, 1.6, 1.3), Crumb)

        // Ручки: wave — машет, run — размахивает, cheer — обе вверх, eating — подносит еду ко рту
        val sway = sin(t * 2.6) * 3
        var handL = p(27.0, 87 + sway * 0.2); var ctrlL = p(28.0, 76.0)
        var handR = p(73.0, 86 + sway * 0.2); var ctrlR = p(72.0, 76.0)
        val bite = (sin(t * 4) + 1) / 2 // 0 — лапка внизу, 1 — у рта
        when (mood) {
            NutrikMood.WAVE -> {
                val w = sin(t * 9) * 14
                handR = p(80 + w * 0.3, 52 - abs(w) * 0.2); ctrlR = p(76.0, 66.0)
            }
            NutrikMood.RUN -> {
                val sw = sin(t * 18) * 7
                handL = p(28 + sw, 84 - abs(sw) * 0.3); handR = p(72 - sw, 84 - abs(sw) * 0.3)
            }
            NutrikMood.CHEER -> {
                val w = sin(t * 10) * 5
                handL = p(20 - w * 0.4, 50 + w * 0.3); ctrlL = p(24.0, 64.0)
                handR = p(80 + w * 0.4, 50 - w * 0.3); ctrlR = p(76.0, 64.0)
            }
            NutrikMood.FALL -> {
                handL = p(22.0, 78.0); ctrlL = p(26.0, 70.0)
                handR = p(78.0, 78.0); ctrlR = p(74.0, 70.0)
            }
            NutrikMood.EATING -> if (food != null) {
                handR = p(73 - 17 * bite, 86 - 30 * bite); ctrlR = p(70.0, 72 - 6 * bite)
            }
            else -> {}
        }
        for ((start, ctrl, hand) in listOf(Triple(p(36.0, 70.0), ctrlL, handL), Triple(p(64.0, 70.0), ctrlR, handR))) {
            drawPath(path { move(start); quad(hand, ctrl) }, Shirt, style = line(7.0))
            drawCircle(Skin, u(3.0), hand)
        }

        // Бант (чуть набок)
        drawPath(
            path {
                move(p(50.0, 66.0)); lineP(p(42.0, 61.0)); lineP(p(42.5, 70.0)); close()
                move(p(50.0, 66.0)); lineP(p(58.5, 62.5)); lineP(p(57.0, 71.0)); close()
            },
            BowRed,
        )
        oval(r(47.8, 63.8, 4.6, 4.6), Color(0xFF9E0B24))

        // Голова
        val headTilt = sin(t * 1.4) * 2.5
        rotate(headTilt.toFloat(), p(50.0, 40.0)) {
            // Ушки (кончики чуть подрагивают)
            val twitch = sin(t * 4) * 0.8
            fun triangle(a: Offset, b: Offset, c: Offset, color: Color) =
                drawPath(path { move(a); lineP(b); lineP(c); close() }, color)
            triangle(p(23.0, 30.0), p(29.0, 5 + twitch), p(43.0, 19.0), Hair)
            triangle(p(27.5, 25.0), p(30.0, 11.0), p(38.0, 20.0), Blush.copy(alpha = 0.9f))
            triangle(p(77.0, 30.0), p(71.0, 5 - twitch), p(57.0, 19.0), Hair)
            triangle(p(72.5, 25.0), p(70.0, 11.0), p(62.0, 20.0), Blush.copy(alpha = 0.9f))

            // Затылок / каре
            round(r(22.0, 16.0, 56.0, 50.0), 22.0, Hair)
            // Лицо
            oval(r(27.0, 22.0, 46.0, 42.0), Skin)
            // Чёлка
            drawPath(
                path {
                    move(p(25.0, 36.0))
                    quad(p(50.0, 16.0), p(26.0, 15.0))
                    quad(p(75.0, 36.0), p(74.0, 15.0))
                    lineP(p(70.0, 28.0)); lineP(p(65.0, 31.5)); lineP(p(59.0, 26.0))
                    lineP(p(52.0, 31.0)); lineP(p(45.0, 25.5)); lineP(p(38.0, 31.0))
                    lineP(p(32.0, 27.0)); close()
                },
                Hair,
            )
            // Пряди каре по бокам
            round(r(22.0, 30.0, 9.0, 32.0), 4.5, Hair)
            round(r(69.0, 30.0, 9.0, 32.0), 4.5, Hair)
            // Торчащая прядка (неряшливость)
            drawPath(path { move(p(52.0, 17.0)); quad(p(60.0, 8 + sin(t * 3) * 1.2), p(52.0, 9.0)) }, Hair, style = line(1.8))
            // Листик-заколка
            drawPath(path { move(p(64.0, 24.0)); quad(p(76.0, 16.0), p(66.0, 14.0)); quad(p(64.0, 24.0), p(75.0, 26.0)) }, Leaf)
            drawLine(Color.White.copy(alpha = 0.6f), p(65.0, 23.0), p(74.0, 17.5), u(0.6))

            // Глаза (моргают)
            val cycle = t % 3.6
            val blink = if (mood == NutrikMood.SLEEPY) 0.12 else if (cycle < 0.14) 0.1 else 1.0
            val look = if (mood == NutrikMood.RUN) 1.8 else sin(t * 0.7) * 1.2
            for (x in listOf(39.0, 61.0)) {
                val eh = 9 * blink
                if (mood == NutrikMood.FALL) {
                    // глазки-крестики после падения
                    drawPath(
                        path {
                            move(p(x - 3, 41.0)); lineP(p(x + 3, 47.0))
                            move(p(x + 3, 41.0)); lineP(p(x - 3, 47.0))
                        },
                        Hair, style = line(1.8),
                    )
                } else if (mood == NutrikMood.CHEER || (mood == NutrikMood.HAPPY && blink > 0.5 && cycle > 1.8 && cycle < 2.6)) {
                    // счастливые глазки-дуги
                    drawPath(path { move(p(x - 4, 44.0)); quad(p(x + 4, 44.0), p(x, 38.0)) }, Hair, style = line(1.8))
                } else {
                    oval(r(x - 3.6 + look, 44 - eh / 2, 7.2, max(0.8, eh)), Hair)
                    if (blink > 0.5) {
                        oval(r(x - 1.8 + look, 41.0, 2.6, 2.6), Color.White)
                        oval(r(x + 0.8 + look, 45.5, 1.2, 1.2), Color.White.copy(alpha = 0.8f))
                    }
                }
            }
            // Брови: выражение лица зависит от настроения (внутренний край, внешний край, выгиб)
            val raise = sin(t * 1.7) * 0.35
            val brow = when (mood) {
                NutrikMood.SAD -> Brow(33.4, 36.8, 0.2)                          // домиком
                NutrikMood.CHEER -> Brow(33.2, 34.0, -2.4)                       // высоко и дугой
                NutrikMood.WAVE -> Brow(34.0 + raise, 34.6 + raise, -2.0)
                NutrikMood.TALK -> Brow(34.6 + sin(t * 5) * 0.7, 35.0 + sin(t * 5) * 0.7, -1.6)
                NutrikMood.EATING -> Brow(34.8, 35.0, -2.2)                      // довольный
                NutrikMood.RUN -> Brow(36.6, 34.2, -0.6)                         // сосредоточен
                NutrikMood.FALL -> Brow(33.0, 36.0, -0.8)
                NutrikMood.SLEEPY -> Brow(36.8, 37.2, -0.5)
                NutrikMood.HAPPY -> Brow(35.0 + raise, 35.6 + raise, -1.5)
            }
            for ((x, side) in listOf(39.0 to -1.0, 61.0 to 1.0)) {
                // у упавшего одна бровь выше другой — растерянность
                val lift = if (mood == NutrikMood.FALL && side > 0) -2.0 else 0.0
                val inner = p(x - side * 3.4, brow.inner + lift)
                val outer = p(x + side * 3.8, brow.outer + lift)
                drawPath(path { move(inner); quad(outer, p(x + side * 0.4, (brow.inner + brow.outer) / 2 + brow.arch + lift)) }, BrowColor, style = line(1.5))
            }
            // Носик
            drawPath(path { move(p(49.2, 50.2)); quad(p(50.8, 50.2), p(50.0, 51.4)) }, Color(0xFFC98B7A), style = line(1.0))

            // Румянец
            val blushA = if (mood == NutrikMood.CHEER) 0.95f else 0.7f
            oval(r(29.0, 50.0, 8.0, 4.5), Blush.copy(alpha = blushA))
            oval(r(63.0, 50.0, 8.0, 4.5), Blush.copy(alpha = blushA))
            // Рот
            when (mood) {
                NutrikMood.SAD -> drawPath(path { move(p(46.0, 56.0)); quad(p(54.0, 56.0), p(50.0, 52.5)) }, Hair, style = line(1.4))
                NutrikMood.EATING -> {
                    val open = if (food != null) 1 + bite * 4 else 1.5 + abs(sin(t * 10)) * 3
                    oval(r(47.0, 53.0, 6.0, open), MouthColor)
                }
                NutrikMood.TALK -> {
                    val open = 0.8 + abs(sin(t * 11)) * abs(sin(t * 3.1)) * 4
                    oval(r(46.8, 53.0, 6.4, open), MouthColor)
                }
                NutrikMood.RUN -> oval(r(47.5, 53.5, 5.0, 2.5 + abs(sin(t * 9))), MouthColor)
                NutrikMood.FALL -> r(48.0, 53.0, 4.0, 4.0).let { drawOval(Hair, it.topLeft, it.size, style = Stroke(u(1.3))) }
                NutrikMood.CHEER -> drawPath(path { move(p(45.0, 53.0)); lineP(p(55.0, 53.0)); quad(p(45.0, 53.0), p(50.0, 61.0)) }, MouthColor)
                NutrikMood.SLEEPY -> oval(r(48.5, 54.0, 3.0, 2.4), MouthColor)
                else -> drawPath(
                    path { move(p(46.0, 53.5)); quad(p(50.0, 55.5), p(48.0, 56.0)); quad(p(54.0, 53.5), p(52.0, 56.0)) },
                    Hair, style = line(1.3),
                )
            }
        }

        // Капелька пота при беге
        if (mood == NutrikMood.RUN) {
            val dy = (t * 1.5) % 1.0 * 6
            drawPath(
                path { move(p(76.0, 28 + dy)); quad(p(76.0, 35 + dy), p(72.0, 33 + dy)); quad(p(76.0, 28 + dy), p(80.0, 33 + dy)) },
                Color(0xFF8FD3F4).copy(alpha = 0.9f),
            )
        }
        // Звёздочки над головой после падения
        if (mood == NutrikMood.FALL) {
            for (k in 0..2) {
                val a = t * 3 + k * 2.094
                emoji("⭐️", p(50 + cos(a) * 22, 12 + sin(a) * 5), u(7.0))
            }
        }
        // Искорки радости
        if (mood == NutrikMood.CHEER) {
            val xs = listOf(14.0, 86.0, 22.0, 80.0)
            for (k in 0..3) {
                val ph = (t * 0.9 + k / 4.0) % 1.0
                emoji("✨", pf(xs[k], 40 - ph * 30), u(5 + ph * 4))
            }
        }
        // Еда в лапке
        if (mood == NutrikMood.EATING && food != null) {
            emoji(food, Offset(handR.x, handR.y - u(4.0)), u(13.0))
            if (bite > 0.92) {
                oval(r(44.0, 60.0, 1.6, 1.4), Crumb)
                oval(r(57.0, 62.0, 1.3, 1.2), Crumb)
            }
        }
    }

    /** Системный эмодзи по центру точки, кегль ≈ [px]. */
    private fun DrawScope.emoji(text: String, c: Offset, px: Float) {
        textPaint.textSize = px
        val m = textPaint.fontMetrics
        drawIntoCanvas { it.nativeCanvas.drawText(text, c.x, c.y - (m.ascent + m.descent) / 2, textPaint) }
    }
}
