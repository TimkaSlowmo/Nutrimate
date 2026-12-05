package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Сколько места снизу занимает нижняя панель (контент прокручивается под стеклом, но низ не перекрыт). */
val LocalBottomBarPadding = compositionLocalOf { 0.dp }

@Composable
fun statusBarTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

/** Кнопка-значок в «навигационной панели». */
@Composable
fun BarIcon(name: String, size: Dp = 24.dp, description: String? = null, onClick: () -> Unit) {
    Box(Modifier.pressable(0.9f, onClick = onClick).padding(8.dp)) { SfIcon(name, NM.burgundy, size, description = description) }
}

/** Текстовая кнопка панели («Готово», «Отмена»). */
@Composable
fun BarText(text: String, bold: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.pressable(1f, onClick = onClick).padding(horizontal = 4.dp, vertical = 10.dp)) {
        Text(text, style = T.style(17f, 22f, if (bold) FontWeight.SemiBold else FontWeight.Normal, Sans, NM.burgundy), maxLines = 1)
    }
}

/**
 * Экран с большим заголовком, как NavigationStack + .navigationTitle в iOS: сверху ряд кнопок,
 * большой заголовок прокручивается, потом в верхней панели появляется маленький.
 * `inSheet` — внутри листа (без статус-бара).
 */
@Composable
fun LargeTitleScreen(
    title: String,
    modifier: Modifier = Modifier,
    inSheet: Boolean = false,
    leading: (@Composable RowScope.() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    spacing: Dp = 14.dp,
    horizontal: Dp = 16.dp,
    background: @Composable () -> Unit = { LiveBackground() },
    content: LazyListScope.() -> Unit,
) {
    val top = if (inSheet) 10.dp else statusBarTop()
    val barHeight = 44.dp
    val hasBar = leading != null || actions != null
    val density = LocalDensity.current
    val threshold = with(density) { 40.dp.toPx() }
    val collapsed by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > threshold } }
    val barAlpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "bar")
    Box(modifier.fillMaxSize()) {
        background()
        LazyColumn(
            Modifier.fillMaxSize(), state = state,
            contentPadding = PaddingValues(start = horizontal, end = horizontal, top = top + if (hasBar || inSheet) barHeight else 4.dp, bottom = LocalBottomBarPadding.current + 20.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
        ) {
            item(key = "large-title") {
                Text(
                    title, style = T.style(34f, 41f, FontWeight.Bold, Sans), maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = if (horizontal < 16.dp) 16.dp - horizontal else 0.dp).padding(top = 4.dp),
                )
            }
            content()
        }
        Box(Modifier.fillMaxWidth().height(top + barHeight)) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = barAlpha }.background(NM.appBackground.copy(alpha = 0.94f))) {
                Text(
                    title, style = T.style(17f, 22f, FontWeight.SemiBold, Sans), maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 11.dp, start = 80.dp, end = 80.dp),
                )
            }
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHeight).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                leading?.invoke(this)
                Spacer(Modifier.weight(1f))
                actions?.invoke(this)
            }
        }
    }
}

/** Лист с маленьким заголовком по центру (.navigationBarTitleDisplayMode(.inline)). */
@Composable
fun SheetScaffold(
    title: String = "",
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    background: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        background()
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(48.dp).padding(horizontal = 12.dp)) {
                Box(Modifier.align(Alignment.CenterStart)) { leading?.invoke() }
                Text(title, style = T.style(17f, 22f, FontWeight.SemiBold, Sans), maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.align(Alignment.Center).padding(horizontal = 84.dp))
                Box(Modifier.align(Alignment.CenterEnd)) { trailing?.invoke() }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        }
    }
}
