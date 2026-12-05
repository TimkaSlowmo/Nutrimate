package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import kz.innotech.nutrimate.droid.data.Haptic

fun rounded(r: Dp) = RoundedCornerShape(r)
val Capsule = RoundedCornerShape(percent = 50)

/** Мягкая цветная тень, как .shadow(color:radius:x:y:) в SwiftUI. */
fun Modifier.softShadow(shape: Shape, color: Color, radius: Dp, y: Dp = 0.dp): Modifier =
    dropShadow(shape, Shadow(radius = radius * 1.6f, color = color, offset = DpOffset(0.dp, y)))

/** Нажатие без Material-ряби: лёгкое «вдавливание» (spring response 0.3, damping 0.5), как стили кнопок iOS. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.pressable(
    scale: Float = 0.96f,
    haptic: Haptic? = null,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed && scale != 1f) scale else 1f, swiftSpring(0.3, 0.5), label = "press")
    val a by animateFloatAsState(if (pressed && scale == 1f) 0.6f else 1f, label = "dim")
    val haptics = LocalHaptics.current
    return this
        .graphicsLayer { scaleX = s; scaleY = s; alpha = a }
        .combinedClickable(
            interactionSource = source, indication = null, enabled = enabled, role = Role.Button,
            onLongClick = onLongClick?.let { l -> { haptics.play(Haptic.MEDIUM); l() } },
            onClick = { haptic?.let(haptics::play); onClick() },
        )
}

/** Стеклянная карточка (GlassCard в Theme.swift): полупрозрачная заливка, обводка-блик, тень. */
fun Modifier.glass(radius: Dp = 22.dp): Modifier {
    val shape = rounded(radius)
    return this
        .softShadow(shape, NM.brand.copy(alpha = 0.07f), 10.dp, 5.dp)
        .background(Brush.linearGradient(listOf(NM.paper.copy(alpha = 0.72f), NM.cardBottom().copy(alpha = 0.58f))), shape)
        .border(1.dp, Brush.linearGradient(listOf(NM.paper.copy(alpha = 0.9f), NM.paper.copy(alpha = 0.2f))), shape)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    padding: Dp = 16.dp,
    spacing: Dp = 0.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().glass(radius).padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing), horizontalAlignment = horizontalAlignment, content = content,
    )
}

/** Полоска свежести продукта. */
@Composable
fun FreshBar(fresh: Double, color: Color, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(6.dp)) {
        Box(Modifier.fillMaxWidth().fillMaxHeight().background(NM.burgundy.copy(alpha = 0.08f), Capsule))
        Box(
            Modifier.width(max(6.dp, maxWidth * fresh.toFloat())).fillMaxHeight()
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.75f), color)), Capsule),
        )
    }
}

/** Капсула-чип (фильтры, категории, подсказки). */
@Composable
fun Chip(text: String, selected: Boolean = false, modifier: Modifier = Modifier) {
    Box(
        modifier
            .background(if (selected) NM.brand else NM.glassFill, Capsule)
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.25f) else NM.paper.copy(alpha = 0.8f), Capsule)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = T.subheadline.semibold().color(if (selected) NM.cream else NM.burgundy), maxLines = 1)
    }
}

/** PrimaryButtonStyle */
@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val shape = rounded(18.dp)
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .pressable(0.96f, enabled = enabled, onClick = onClick)
            .softShadow(shape, NM.brand.copy(alpha = 0.3f), 10.dp, 5.dp)
            .background(Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), shape)
            .border(1.dp, Color.White.copy(alpha = 0.2f), shape)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(icon, null, Modifier.padding(end = 8.dp).size(20.dp), tint = NM.cream)
        }
        Text(text, style = T.headline.color(NM.cream), textAlign = TextAlign.Center)
    }
}

/** SoftButtonStyle */
@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Row(
        modifier.pressable(0.94f, onClick = onClick).background(NM.burgundy.copy(alpha = 0.09f), Capsule).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) androidx.compose.material3.Icon(icon, null, Modifier.padding(end = 6.dp).size(18.dp), tint = NM.burgundy)
        Text(text, style = T.subheadline.semibold().color(NM.burgundy), textAlign = TextAlign.Center)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = T.title3.bold().color(NM.burgundy), modifier = modifier)
}

/** Кружок с иконкой продукта. */
@Composable
fun EmojiBadge(emoji: String, name: String? = null, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).clip(CircleShape).background(NM.paper.copy(alpha = 0.65f)).border(1.dp, NM.paper, CircleShape),
        contentAlignment = Alignment.Center,
    ) { FoodIcon(emoji, name, size * 0.72f) }
}

/** Текст, который сжимается вместо обрезки (аналог .minimumScaleFactor). */
@Composable
fun FitText(text: String, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier, minScale: Float = 0.7f, textAlign: TextAlign? = null) {
    androidx.compose.foundation.text.BasicText(
        text = text, modifier = modifier, style = if (textAlign != null) style.copy(textAlign = textAlign) else style,
        maxLines = 1, overflow = TextOverflow.Ellipsis,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = style.fontSize * minScale, maxFontSize = style.fontSize),
    )
}
