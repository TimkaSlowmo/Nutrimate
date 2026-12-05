package kz.innotech.nutrimate.droid.ui.profile

import android.text.format.DateFormat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.window.Dialog
import kz.innotech.nutrimate.droid.data.BMICategory
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.localDate
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.IosSwitch
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.Serif
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.glass
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** «Nov 2» / «2 нояб.» — как .dateTime.day().month(.abbreviated) в iOS. */
internal fun dayMonth(d: LocalDate): String {
    val locale = AppLang.current.locale
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale).format(d)
}

internal fun dayMonth(t: Long): String = dayMonth(localDate(t))

internal fun f1(v: Double): String = String.format(Locale.US, "%.1f", v)

/** Цвета зон ИМТ. */
fun BMICategory.zoneColor(): Color = when (this) {
    BMICategory.UNDER -> Color(0xFF7CC4FF)
    BMICategory.NORMAL -> Color(0xFF3CCB6C)
    BMICategory.OVER -> Color(0xFFFFB020)
    BMICategory.OBESE -> Color(0xFFFF4D4D)
}

/** Свои значки для строк профиля (по образу SF Symbols, пути собственные). */
internal object Pi {
    private fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0,1 0,${2 * r},0a$r,$r 0,1 0,${-2 * r},0z"

    private fun make(name: String, fill: String? = null, line: String? = null, width: Float = 2f): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        if (fill != null) b.addPath(addPathNodes(fill), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd)
        if (line != null) b.addPath(addPathNodes(line), stroke = SolidColor(Color.Black), strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        return b.build()
    }

    val gauge by lazy { make("gauge", line = circle(12f, 12f, 9.5f) + "M12,13 L16.5,8.5 M6,13 L7,13 M7.8,8.2 L8.6,9 M12,6 L12,7", width = 2f) }
    val chart by lazy { make("chart", line = "M3,21 L21,21 M6.5,17 L6.5,11 M12,17 L12,4 M17.5,17 L17.5,8", width = 2.8f) }
    val target by lazy { make("target", fill = circle(12f, 12f, 2f), line = circle(12f, 12f, 9.5f) + circle(12f, 12f, 5.4f), width = 1.8f) }
    val leaf by lazy { make("leaf", fill = "M21,3 C10,3 4,8 4,14.5 C4,16.5 4.8,18 5.8,19 C7,13 11,10 16,8.5 C11,11.5 8,15 6.8,19.8 L6,22 L7.8,22 L8.8,20 C16,21.5 21,15 21,3 Z") }
    val medal by lazy { make("medal", fill = "M5,2 L9.5,2 L12,7.5 L14.5,2 L19,2 L15,9.4 L9,9.4 Z " + circle(12f, 15.5f, 6.5f)) }
    val paw by lazy { make("paw", fill = circle(4.8f, 10f, 2.3f) + circle(9.2f, 5.4f, 2.3f) + circle(14.8f, 5.4f, 2.3f) + circle(19.2f, 10f, 2.3f) + "M12,11 C15.2,11 18.7,16 17.7,19.3 C16.7,22.4 14.1,20.3 12,20.3 C9.9,20.3 7.3,22.4 6.3,19.3 C5.3,16 8.8,11 12,11 Z") }
    val thumbDown by lazy { make("thumbdown", fill = "M2.5,3 L6,3 L6,14 L2.5,14 Z M7.5,3 L17.5,3 C19,3 20,4 20.3,5.4 L21.8,11.5 C22.1,13 21,14.4 19.4,14.4 L14.4,14.4 L15.4,18.6 C15.9,21 14,22.4 12.6,21.4 L7.5,13.6 Z") }
    val brain by lazy { make("brain", line = "M7,21 L7,17 C4.5,15.5 3,13 3,10 C3,5.5 7,2.5 12,2.5 C16.5,2.5 20,5.5 20,9.5 L22,13 L20,14 L20,16.5 C20,18 18.5,18.5 16,18 L16,21 " + circle(11.5f, 9.5f, 3f), width = 1.8f) }
    val cap by lazy { make("cap", fill = "M12,3.5 L23,9 L12,14.5 L1,9 Z M5,12.5 L12,16 L19,12.5 L19,17.5 C15,21 9,21 5,17.5 Z M20.5,10.5 L22,10 L22,17 L20.5,17 Z") }
    val banknote by lazy { make("banknote", fill = "M2,6 L22,6 L22,18 L2,18 Z M4,8 L4,16 L20,16 L20,8 Z " + circle(12f, 12f, 2.8f)) }
    val basket by lazy { make("basket", fill = "M2,10 L22,10 L19.5,20 C19.2,21 18.5,21.4 17.6,21.4 L6.4,21.4 C5.5,21.4 4.8,21 4.5,20 Z", line = "M7,10 L11,3.5 M17,10 L13,3.5", width = 2f) }
    val trashFill by lazy { make("trashfill", fill = "M9,2.5 L15,2.5 L15.8,4.5 L20.5,4.5 L20.5,6.8 L3.5,6.8 L3.5,4.5 L8.2,4.5 Z M5,8.2 L19,8.2 L18,20 C17.9,21 17,21.6 16,21.6 L8,21.6 C7,21.6 6.1,21 6,20 Z") }
    val upDown by lazy { make("updown", line = "M7,9 L12,4 L17,9 M7,15 L12,20 L17,15", width = 2.8f) }
    val seal by lazy { make("seal", fill = "M12,1 L14.8,3.4 L18.4,3.2 L19.4,6.7 L22.4,8.7 L21,12 L22.4,15.3 L19.4,17.3 L18.4,20.8 L14.8,20.6 L12,23 L9.2,20.6 L5.6,20.8 L4.6,17.3 L1.6,15.3 L3,12 L1.6,8.7 L4.6,6.7 L5.6,3.2 L9.2,3.4 Z M16,8 L10.6,13.6 L8,11.1 L6.6,12.6 L10.6,16.5 L17.5,9.4 Z") }
}

@Composable
internal fun PiIcon(icon: ImageVector, tint: Color, size: Dp, modifier: Modifier = Modifier) = Icon(icon, null, modifier.size(size), tint = tint)

@Composable
internal fun AvatarView(size: Dp) {
    val store = LocalStore.current
    val a = store.data.profile.avatar
    val top = if (NM.dark) Color(0xFF4A2A31) else Color(0xFFFFF7EA)
    Box(
        Modifier.size(size)
            .softShadow(CircleShape, NM.burgundy.copy(alpha = 0.18f), 8.dp, 4.dp)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(top, NM.sand)))
            .border(3.dp, Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            a.isEmpty() -> NutrikView(NutrikMood.WAVE, Modifier.offset(y = size * 0.04f), size = size * 0.92f, clumsy = false)
            a == "initials" -> {
                val s = store.data.profile.name.split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1) }.uppercase()
                val fs = size.value * 0.38f
                Text(s.ifEmpty { "?" }, style = T.style(fs, fs * 1.2f, FontWeight.Bold, Serif, NM.burgundy))
            }
            else -> Emoji(a, size * 0.56f)
        }
    }
}

private val avatarEmojis = listOf("🦊", "🐼", "🐱", "🐸", "🦁", "🐻", "🐨", "🐯", "🐰", "🐧", "🥑", "🍓", "🍋", "🥕", "🌱", "🍕")

@Composable
internal fun AvatarPicker(close: () -> Unit) {
    val store = LocalStore.current
    val options = listOf("", "initials") + avatarEmojis
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(L("Choose your avatar"), style = T.headline.color(NM.burgundy), modifier = Modifier.padding(top = 20.dp))
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 2.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(options.size, key = { "a" + options[it] }) { i ->
                val id = options[i]
                val sel = store.data.profile.avatar == id
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(66.dp).pressable(1f, Haptic.SELECTION) { store.updateProfile { it.copy(avatar = id) }; close() }
                            .clip(CircleShape).background(NM.paper.copy(alpha = 0.8f))
                            .border(if (sel) 3.dp else 1.dp, if (sel) NM.burgundy else NM.paper, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (id) {
                            "" -> NutrikView(NutrikMood.HAPPY, size = 56.dp, clumsy = false)
                            "initials" -> Text(store.data.profile.name.take(1).uppercase(), style = T.style(28f, 34f, FontWeight.Bold, Serif, NM.burgundy))
                            else -> Emoji(id, 38.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileBadge(text: String, icon: String, tint: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.background(tint.copy(alpha = 0.1f), Capsule).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SfIcon(icon, tint, 13.dp)
        Text(text, style = T.caption.bold().color(tint), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ProgressBar(value: Double, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(8.dp)) {
        Box(Modifier.fillMaxWidth().fillMaxHeight().background(NM.burgundy.copy(alpha = 0.1f), Capsule))
        Box(
            Modifier.width(max(8.dp, maxWidth * value.coerceIn(0.0, 1.0).toFloat())).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(NM.brandLight, NM.brand)), Capsule),
        )
    }
}

@Composable
internal fun StatTile(value: String, label: String, emoji: String, modifier: Modifier = Modifier) {
    GlassCard(modifier, radius = 20.dp, padding = 12.dp, spacing = 4.dp, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, style = T.title3)
        FitText(value, T.title2.bold().color(NM.burgundy), minScale = 0.6f, textAlign = TextAlign.Center)
        Text(label, style = T.caption2.color(NM.secondary), textAlign = TextAlign.Center, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Группа строк как в «Настройках» iOS: заголовок, карточка, подпись. */
@Composable
internal fun SettingsGroup(title: String, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title.uppercase(), style = T.caption.semibold().color(NM.secondary), modifier = Modifier.padding(start = 16.dp))
        Column(Modifier.fillMaxWidth().glass(18.dp).clip(rounded(18.dp)), content = content)
        if (footer != null) Text(footer, style = T.caption.color(NM.secondary), modifier = Modifier.padding(horizontal = 16.dp))
    }
}

@Composable
internal fun SettingsIcon(icon: ImageVector, tint: Color) {
    Box(
        Modifier.size(30.dp).background(Brush.verticalGradient(listOf(lerp(tint, Color.White, 0.18f), tint)), rounded(8.dp)),
        contentAlignment = Alignment.Center,
    ) { PiIcon(icon, Color.White, 18.dp) }
}

/** RowPressStyle: лёгкая бордовая подсветка при нажатии. */
@Composable
internal fun PressRow(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val a by animateFloatAsState(if (pressed) 0.07f else 0f, label = "row")
    Row(
        modifier.fillMaxWidth().background(NM.burgundy.copy(alpha = a)).clickable(source, null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content,
    )
}

@Composable
internal fun SettingsRow(
    icon: ImageVector, tint: Color, title: String, value: String? = null, valueColor: Color = NM.secondary,
    titleColor: Color = NM.primary, chevron: Boolean = true, onClick: () -> Unit,
) {
    PressRow(onClick) {
        SettingsIcon(icon, tint)
        FitText(title, T.body.color(titleColor), Modifier.weight(1f), minScale = 0.8f)
        if (value != null) Text(value, style = T.subheadline.color(valueColor), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 170.dp))
        if (chevron) SfIcon("chevron.right", NM.tertiary, 13.dp)
    }
}

@Composable
internal fun SettingsToggle(icon: ImageVector, tint: Color, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsIcon(icon, tint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = T.body)
            if (subtitle != null) Text(subtitle, style = T.caption.color(NM.secondary))
        }
        IosSwitch(checked, onChange = onChange)
    }
}

@Composable
internal fun RowDivider() {
    Box(Modifier.padding(start = 56.dp).fillMaxWidth().height(0.5.dp).background(NM.separator.copy(alpha = NM.separator.alpha * 0.6f)))
}

/** Системное предупреждение iOS (.alert): заголовок, пояснение, «Отмена» и красная кнопка. */
@Composable
internal fun IosAlert(title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.widthIn(max = 300.dp).fillMaxWidth().clip(rounded(24.dp)).background(NM.cell), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = T.headline, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 20.dp))
            Text(message, style = T.footnote, textAlign = TextAlign.Center, modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 18.dp))
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(NM.separator))
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight().pressable(1f, onClick = onDismiss), contentAlignment = Alignment.Center) {
                    Text(L("Cancel"), style = T.body.semibold().color(NM.burgundy), textAlign = TextAlign.Center)
                }
                Box(Modifier.width(0.5.dp).fillMaxHeight().background(NM.separator))
                Box(Modifier.weight(1f).fillMaxHeight().pressable(1f, Haptic.MEDIUM) { onDismiss(); onConfirm() }, contentAlignment = Alignment.Center) {
                    FitText(confirm, T.body.color(NM.red), Modifier.padding(horizontal = 6.dp), minScale = 0.7f, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
