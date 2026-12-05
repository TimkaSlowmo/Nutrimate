package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.Haptic
import kotlin.math.roundToInt

/** Picker(.segmented) как в iOS. */
@Composable
fun <V> Segmented(options: List<Pair<V, String>>, selected: V, modifier: Modifier = Modifier, onSelect: (V) -> Unit) {
    val haptics = LocalHaptics.current
    val track = if (NM.dark) Color(0x3D767680) else Color(0x1F767680)
    BoxWithConstraints(modifier.fillMaxWidth().height(32.dp).background(track, rounded(9.dp)).padding(2.dp)) {
        val w = maxWidth / options.size
        val index = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        val x by animateDpAsState(w * index, swiftSpring(0.35, 0.85, Dp(0.5f)), label = "seg")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().softShadow(rounded(7.dp), Color.Black.copy(alpha = 0.12f), 3.dp, 2.dp)
                .background(if (NM.dark) Color(0xFF636366) else Color.White, rounded(7.dp)),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEach { (value, label) ->
                Box(
                    Modifier.width(w).fillMaxHeight().pointerInput(value) { detectTapGestures { haptics.play(Haptic.SELECTION); onSelect(value) } }.padding(horizontal = 3.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    FitText(label, T.footnote.copy(fontWeight = if (value == selected) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal), minScale = 0.7f, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Stepper как в iOS: капсула «− | +». */
@Composable
fun StepperButtons(value: Int, range: IntRange, step: Int = 1, onChange: (Int) -> Unit) {
    val track = if (NM.dark) Color(0x3D767680) else Color(0x1F767680)
    Row(Modifier.width(94.dp).height(32.dp).background(track, rounded(8.dp)), verticalAlignment = Alignment.CenterVertically) {
        for ((i, d) in listOf(-step, step).withIndex()) {
            val next = (value + d).coerceIn(range)
            Box(
                Modifier.weight(1f).fillMaxHeight().pressable(1f, Haptic.SELECTION, enabled = next != value) { onChange(next) },
                contentAlignment = Alignment.Center,
            ) { SfIcon(if (d < 0) "minus" else "plus", if (next != value) NM.primary else NM.tertiary, 17.dp) }
            if (i == 0) Box(Modifier.width(1.dp).height(18.dp).background(NM.separator))
        }
    }
}

/** Stepper с подписью слева. */
@Composable
fun Stepper(label: String, value: Int, range: IntRange, step: Int = 1, modifier: Modifier = Modifier, style: TextStyle = T.body, onChange: (Int) -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = style, modifier = Modifier.weight(1f))
        StepperButtons(value, range, step, onChange)
    }
}

/** Toggle как в iOS (51×31). */
@Composable
fun IosSwitch(checked: Boolean, modifier: Modifier = Modifier, tint: Color = NM.burgundy, onChange: (Boolean) -> Unit) {
    val haptics = LocalHaptics.current
    val bg by animateColorAsState(if (checked) tint else if (NM.dark) Color(0x52787880) else Color(0x29787880), label = "sw")
    val x by animateDpAsState(if (checked) 22.dp else 2.dp, swiftSpring(0.3, 0.75, Dp(0.5f)), label = "knob")
    Box(modifier.size(51.dp, 31.dp).clip(Capsule).background(bg).pointerInput(checked) { detectTapGestures { haptics.play(Haptic.LIGHT); onChange(!checked) } }) {
        Box(Modifier.offset(x = x, y = 2.dp).size(27.dp).softShadow(CircleShape, Color.Black.copy(alpha = 0.18f), 4.dp, 3.dp).background(Color.White, CircleShape))
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, modifier: Modifier = Modifier, style: TextStyle = T.body, onChange: (Boolean) -> Unit) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = style, modifier = Modifier.weight(1f))
        IosSwitch(checked, onChange = onChange)
    }
}

/** Slider как в iOS. */
@Composable
fun IosSlider(value: Float, range: ClosedFloatingPointRange<Float>, step: Float = 1f, modifier: Modifier = Modifier, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    val haptics = LocalHaptics.current
    val current by rememberUpdatedState(value)
    BoxWithConstraints(modifier.fillMaxWidth().height(32.dp)) {
        val full = maxWidth
        val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
        fun set(x: Float, width: Float, knob: Float) {
            val f = ((x - knob / 2) / (width - knob)).coerceIn(0f, 1f)
            val raw = range.start + f * (range.endInclusive - range.start)
            val v = (range.start + ((raw - range.start) / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)
            if (v != current) { haptics.play(Haptic.SELECTION); change(v) }
        }
        Box(
            Modifier.fillMaxWidth().fillMaxHeight()
                .pointerInput(range) { detectTapGestures { set(it.x, size.width.toFloat(), 28.dp.toPx()) } }
                .pointerInput(range) { detectHorizontalDragGestures { c, _ -> c.consume(); set(c.position.x, size.width.toFloat(), 28.dp.toPx()) } },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).background(if (NM.dark) Color(0x52787880) else Color(0x29787880), Capsule))
            Box(Modifier.width(14.dp + (full - 28.dp) * frac).height(4.dp).background(NM.burgundy, Capsule))
            Box(Modifier.offset(x = (full - 28.dp) * frac).size(28.dp).softShadow(CircleShape, Color.Black.copy(alpha = 0.18f), 4.dp, 3.dp).background(Color.White, CircleShape).border(0.5.dp, Color(0x14000000), CircleShape))
        }
    }
}

/** TextField без Material-оформления. */
@Composable
fun PlainField(
    value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, style: TextStyle = T.body,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default, singleLine: Boolean = true,
) {
    BasicTextField(
        value, onChange, modifier, textStyle = style, singleLine = singleLine, cursorBrush = SolidColor(NM.burgundy),
        keyboardOptions = keyboard, keyboardActions = actions,
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = style.color(NM.tertiary), maxLines = 1)
                inner()
            }
        },
    )
}

/** Секция Form / List(.insetGrouped): белый блок со скруглением и разделителями. */
@Composable
fun FormSection(modifier: Modifier = Modifier, header: String? = null, footer: String? = null, fill: Color = NM.cell, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 4.dp)) { // inset grouped на iPhone Pro Max — 20 pt от края
        if (header != null) Text(header.uppercase(), style = T.footnote.color(NM.secondary), modifier = Modifier.padding(start = 16.dp, bottom = 7.dp))
        Column(Modifier.fillMaxWidth().clip(rounded(11.dp)).background(fill), content = content)
        if (footer != null) Text(footer, style = T.caption.color(NM.secondary), modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp))
    }
}

/** Строка секции с отступами iOS. */
@Composable
fun FormRow(modifier: Modifier = Modifier, divider: Boolean = true, onClick: (() -> Unit)? = null, content: @Composable RowScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().then(if (onClick != null) Modifier.pressable(1f, onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = content,
        )
        if (divider) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.5.dp).background(NM.separator))
    }
}
