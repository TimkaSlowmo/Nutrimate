package kz.innotech.nutrimate.droid.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.l10n.L

/** Размер листа, как presentationDetents. */
sealed class Detent {
    data object Large : Detent()
    data object Medium : Detent()
    data class Height(val dp: Dp) : Detent()
}

class SheetEntry(val id: Int, val detent: Detent, val content: @Composable (close: () -> Unit) -> Unit) {
    var closing by mutableStateOf(false)
}

data class ActionItem(val title: String, val destructive: Boolean = false, val icon: String? = null, val action: () -> Unit)

private class DialogSpec(val title: String?, val items: List<ActionItem>, val menu: Boolean)

/** Стопка листов поверх приложения: sheet(item:), confirmationDialog и contextMenu из iOS. */
class SheetController {
    val sheets = mutableStateListOf<SheetEntry>()
    private var dialog by mutableStateOf<Any?>(null)
    private var nextId = 0

    fun show(detent: Detent = Detent.Large, content: @Composable (close: () -> Unit) -> Unit) {
        sheets.add(SheetEntry(nextId++, detent, content))
    }

    fun closeTop() {
        sheets.lastOrNull { !it.closing }?.closing = true
    }

    fun closeAll() = sheets.forEach { it.closing = true }

    /** confirmationDialog: кнопки снизу + «Отмена». */
    fun actions(title: String?, items: List<ActionItem>) { dialog = DialogSpec(title, items, false) }

    /** contextMenu по долгому нажатию. */
    fun menu(title: String?, items: List<ActionItem>) { dialog = DialogSpec(title, items, true) }

    @Composable
    fun Host() {
        sheets.forEach { entry -> key(entry.id) { SheetView(entry) { sheets.remove(entry) } } }
        val spec = dialog as DialogSpec?
        if (spec != null) DialogView(spec) { dialog = null }
    }

    @Composable
    private fun DialogView(spec: DialogSpec, dismiss: () -> Unit) {
        BackHandler { dismiss() }
        val anim = remember(spec) { Animatable(0f) }
        LaunchedEffect(spec) { anim.animateTo(1f, swiftSpring(0.32, 0.86)) }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = anim.value.coerceIn(0f, 1f) }
                .background(Color.Black.copy(alpha = 0.28f)).pointerInput(Unit) { detectTapGestures { dismiss() } },
            contentAlignment = if (spec.menu) Alignment.Center else Alignment.BottomCenter,
        ) {
            Column(
                Modifier.navigationBarsPadding().padding(horizontal = if (spec.menu) 48.dp else 10.dp, vertical = 10.dp).widthIn(max = 420.dp)
                    .graphicsLayer {
                        if (spec.menu) { scaleX = 0.85f + 0.15f * anim.value; scaleY = scaleX }
                        else translationY = (1f - anim.value) * 220.dp.toPx()
                    }
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                val block = rounded(16.dp)
                Column(Modifier.fillMaxWidth().clip(block).background(NM.cell.copy(alpha = 0.97f))) {
                    if (spec.title != null) {
                        Text(spec.title, style = T.footnote.semibold().color(NM.secondary), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                    spec.items.forEachIndexed { i, item ->
                        if (i > 0 || spec.title != null) Box(Modifier.fillMaxWidth().height(0.5.dp).background(NM.separator))
                        androidx.compose.foundation.layout.Row(
                            Modifier.fillMaxWidth().pressable(1f) { dismiss(); item.action() }.padding(horizontal = 18.dp, vertical = if (spec.menu) 13.dp else 17.dp),
                            horizontalArrangement = if (spec.menu) androidx.compose.foundation.layout.Arrangement.SpaceBetween else androidx.compose.foundation.layout.Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val color = if (item.destructive) NM.red else if (spec.menu) NM.primary else NM.burgundy
                            Text(item.title, style = (if (spec.menu) T.body else T.title3).color(color), textAlign = TextAlign.Center)
                            if (spec.menu && item.icon != null) SfIcon(item.icon, color, 20.dp)
                        }
                    }
                }
                if (!spec.menu) {
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().clip(block).background(NM.cell).pressable(1f) { dismiss() }.padding(17.dp), contentAlignment = Alignment.Center) {
                        Text(L("Cancel"), style = T.title3.semibold().color(NM.burgundy))
                    }
                }
            }
        }
    }
}

val LocalSheets = staticCompositionLocalOf { SheetController() }

@Composable
private fun SheetView(entry: SheetEntry, remove: () -> Unit) {
    val scope = rememberCoroutineScope()
    BackHandler(enabled = !entry.closing) { entry.closing = true }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val full = maxHeight
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 10.dp
        val height = when (val d = entry.detent) {
            Detent.Large -> full - top
            Detent.Medium -> full * 0.54f
            is Detent.Height -> d.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        }
        val ime = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
        val panel = if (entry.detent == Detent.Large) height else minOf(height + ime, full - top)
        val heightPx = with(LocalDensity.current) { panel.toPx() }
        val offset = remember { Animatable(1f) } // доля высоты: 1 — внизу, 0 — открыт
        LaunchedEffect(entry.closing) {
            if (entry.closing) { offset.animateTo(1f, swiftSpring(0.35, 1.0, 0.002f)); remove() }
            else offset.animateTo(0f, swiftSpring(0.45, 0.92, 0.0005f))
        }
        fun drag(dy: Float) = scope.launch { offset.snapTo((offset.value + dy / heightPx).coerceIn(0f, 1f)) }
        fun release(velocity: Float) = scope.launch {
            if (offset.value > 0.3f || (velocity > 1400f && offset.value > 0.02f)) entry.closing = true
            else offset.animateTo(0f, swiftSpring(0.35, 0.86, 0.0005f))
        }
        val nested = remember(heightPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < 0 && offset.value > 0f && source == NestedScrollSource.UserInput) { drag(available.y); return Offset(0f, available.y) }
                    return Offset.Zero
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y > 0 && source == NestedScrollSource.UserInput) { drag(available.y); return Offset(0f, available.y) }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (offset.value > 0f) { release(available.y); return available }
                    return Velocity.Zero
                }
            }
        }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = 1f - offset.value }.background(Color.Black.copy(alpha = if (NM.dark) 0.45f else 0.2f))
                .pointerInput(Unit) { detectTapGestures { entry.closing = true } },
        )
        val shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(panel)
                .graphicsLayer { translationY = offset.value * heightPx }
                .softShadow(shape, Color.Black.copy(alpha = 0.18f), 14.dp, (-2).dp)
                .clip(shape).background(NM.appBackground)
                .pointerInput(Unit) { detectTapGestures { } }
                .nestedScroll(nested),
        ) {
            Box(Modifier.fillMaxSize().imePadding()) { entry.content { entry.closing = true } }
            // зона у верхнего края: тянуть вниз, чтобы закрыть
            Box(
                Modifier.align(Alignment.TopCenter).width(120.dp).height(24.dp)
                    .draggable(rememberDraggableState { drag(it) }, Orientation.Vertical, onDragStopped = { release(it) }),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(Modifier.padding(top = 5.dp).size(36.dp, 5.dp).background(NM.tertiary, Capsule))
            }
        }
    }
}
