package kz.innotech.nutrimate.droid.ui.nutrik

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import kotlin.math.min

/** Нутрик с облачком реплики. Когда реплика меняется, Нутрик «говорит» (рот двигается). */
@Composable
fun NutrikSays(
    text: String,
    mood: NutrikMood = NutrikMood.HAPPY,
    modifier: Modifier = Modifier,
    size: Dp = 86.dp,
    food: String? = null,
    /** Нажатие на облачко (например, следующий совет) */
    onTap: (() -> Unit)? = null,
) {
    var talking by remember { mutableStateOf(true) }
    LaunchedEffect(text) {
        talking = true
        delay((min(3.0, 0.6 + text.length * 0.035) * 1000).toLong())
        talking = false
    }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NutrikView(if (talking) NutrikMood.TALK else mood, size = size, food = food)
        AnimatedContent(
            targetState = text,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                (scaleIn(swiftSpring(0.45, 0.7), initialScale = 0.85f, transformOrigin = TransformOrigin(0f, 0.5f)) + fadeIn(swiftSpring(0.45, 1.0)))
                    .togetherWith(fadeOut(swiftSpring(0.25, 1.0)))
                    .using(SizeTransform(clip = false) { _, _ -> swiftSpring(0.45, 0.8) })
            },
            contentAlignment = Alignment.CenterStart,
            label = "says",
        ) { line ->
            Box(
                Modifier
                    .background(NM.paper.copy(alpha = 0.8f), BubbleShape)
                    .border(1.dp, NM.paper.copy(alpha = 0.9f), BubbleShape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = onTap != null) { onTap?.invoke() }
                    .padding(12.dp),
            ) { Text(line, style = T.callout.color(NM.burgundy)) }
        }
    }
}

/** Облачко с хвостиком слева. */
object BubbleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(16.dp.toPx()))) }
        val mid = size.height / 2
        val tail = Path().apply {
            moveTo(1.dp.toPx(), mid - 6.dp.toPx())
            lineTo(-8.dp.toPx(), mid)
            lineTo(1.dp.toPx(), mid + 6.dp.toPx())
            close()
        }
        Outline.Generic(Path.combine(PathOperation.Union, body, tail))
    }
}
