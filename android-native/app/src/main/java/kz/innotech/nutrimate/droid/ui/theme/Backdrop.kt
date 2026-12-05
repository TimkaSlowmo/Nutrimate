package kz.innotech.nutrimate.droid.ui.theme

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Слой с содержимым под стеклом (аналог .ultraThinMaterial: размывается то, что прокручивается под панелью). */
class Backdrop(val layer: GraphicsLayer)

@Composable
fun rememberBackdrop(): Backdrop {
    val layer = rememberGraphicsLayer()
    return remember(layer) { Backdrop(layer) }
}

/** Ставится на содержимое, которое должно просвечивать через стекло. */
fun Modifier.backdropSource(b: Backdrop): Modifier = drawWithContent {
    b.layer.record { this@drawWithContent.drawContent() }
    drawLayer(b.layer)
}

/** Размытая копия содержимого под этим элементом, обрезанная капсулой. На Android < 12 — без размытия. */
@Composable
fun Modifier.frosted(b: Backdrop, blur: Dp = 18.dp): Modifier {
    if (Build.VERSION.SDK_INT < 31) return this
    val blurred = rememberGraphicsLayer()
    var position by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .drawWithContent {
            val pad = blur.toPx() * 2
            val full = IntSize((size.width + pad * 2).roundToInt(), (size.height + pad * 2).roundToInt())
            blurred.record(full) { translate(pad - position.x, pad - position.y) { drawLayer(b.layer) } }
            blurred.renderEffect = BlurEffect(blur.toPx(), blur.toPx(), TileMode.Clamp)
            val capsule = Path().apply { addRoundRect(RoundRect(size.toRect(), CornerRadius(size.height / 2))) }
            clipPath(capsule) { translate(-pad, -pad) { drawLayer(blurred) } }
            drawContent()
        }
}
