package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.Haptic
import kotlin.math.abs
import kotlin.math.roundToInt

data class SwipeAction(val title: String, val icon: String, val color: Color, val action: () -> Unit)

/**
 * Строка со свайпами, как .swipeActions: протянуть немного — открываются кнопки, протянуть далеко —
 * срабатывает первая (allowsFullSwipe). `leading` — свайп вправо, `trailing` — влево.
 */
@Composable
fun SwipeRow(leading: List<SwipeAction> = emptyList(), trailing: List<SwipeAction> = emptyList(), modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    val haptics = LocalHaptics.current
    val density = LocalDensity.current
    val button = with(density) { 76.dp.toPx() }
    val widthHolder = remember { floatArrayOf(1f) }
    val armed = remember { booleanArrayOf(false) }
    fun settle(to: Float) = scope.launch { offset.animateTo(to, swiftSpring(0.35, 0.86, 0.5f)) }
    Box(modifier.fillMaxWidth().clipToBounds().onSizeChanged { widthHolder[0] = it.width.toFloat() }) {
        val v = offset.value
        if (abs(v) > 0.5f) {
            val actions = if (v > 0) leading else trailing
            Box(Modifier.matchParentSize(), contentAlignment = if (v > 0) Alignment.CenterStart else Alignment.CenterEnd) {
                val shown = with(density) { abs(v).toDp() }
                val full = abs(v) > widthHolder[0] * 0.55f
                Row(Modifier.width(shown).fillMaxHeight()) {
                    val list = if (v > 0) actions else actions.reversed()
                    list.forEach { a ->
                        if (full && a !== actions.first()) return@forEach
                        Column(
                            Modifier.weight(1f).fillMaxHeight().background(a.color).pressable(1f) { settle(0f); a.action() }.padding(horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            SfIcon(a.icon, Color.White, 20.dp)
                            Text(a.title, style = T.caption2.color(Color.White).semibold(), maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        Box(
            Modifier.offset { IntOffset(offset.value.roundToInt(), 0) }.draggable(
                rememberDraggableState { d ->
                    scope.launch {
                        val max = if (leading.isEmpty()) 0f else widthHolder[0]
                        val min = if (trailing.isEmpty()) 0f else -widthHolder[0]
                        val next = (offset.value + d).coerceIn(min, max)
                        offset.snapTo(next)
                        val far = abs(next) > widthHolder[0] * 0.55f
                        if (far != armed[0]) { armed[0] = far; haptics.play(Haptic.MEDIUM) }
                    }
                },
                Orientation.Horizontal,
                onDragStopped = { velocity ->
                    val x = offset.value
                    val actions = if (x > 0) leading else trailing
                    when {
                        actions.isEmpty() -> settle(0f)
                        abs(x) > widthHolder[0] * 0.55f -> { armed[0] = false; actions.first().action(); settle(0f) }
                        abs(x) > button * 0.7f || (abs(velocity) > 900f && velocity * x > 0) -> settle((if (x > 0) 1 else -1) * button * actions.size)
                        else -> settle(0f)
                    }
                },
            ),
        ) { content() }
    }
}
