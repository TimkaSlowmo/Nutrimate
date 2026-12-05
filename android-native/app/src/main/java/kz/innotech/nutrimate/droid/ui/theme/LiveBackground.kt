package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

private class Blob(val color: () -> Color, val x: Float, val y: Float, val size: Float, val dx: Float, val dy: Float, val scale: Float, val seconds: Int)

private val blobs = listOf(
    Blob({ NM.burgundy.copy(alpha = 0.11f) }, 0.20f, 0.15f, 0.95f, 0.10f, 0.06f, 1.10f, 9),
    Blob({ NM.sand }, 0.85f, 0.30f, 1.05f, -0.09f, 0.07f, 0.92f, 13),
    Blob({ NM.blobPeach().copy(alpha = 0.38f) }, 0.30f, 0.75f, 1.00f, 0.09f, -0.06f, 1.08f, 11),
    Blob({ NM.blobGreen().copy(alpha = 0.42f) }, 0.80f, 0.85f, 0.90f, -0.08f, -0.05f, 1.12f, 15),
)

/** Живой фон: медленно плывущие мягкие пятна. Градиенты уже «размытые» — без blur, рисуется только фаза draw. */
@Composable
fun LiveBackground(modifier: Modifier = Modifier.fillMaxSize()) {
    val transition = rememberInfiniteTransition(label = "bg")
    val easeInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)
    val phases = blobs.map { b ->
        transition.animateFloat(0f, 1f, infiniteRepeatable(tween(b.seconds * 1000, easing = easeInOut), RepeatMode.Reverse), label = "blob")
    }
    Canvas(modifier) {
        drawRect(NM.appBackground)
        val w = size.width
        val h = size.height
        blobs.forEachIndexed { i, b ->
            val p by phases[i]
            val d = w * b.size * (1f + (b.scale - 1f) * p)
            val c = Offset(w * b.x + w * b.dx * p, h * b.y + h * b.dy * p)
            val color = b.color()
            drawCircle(Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center = c, radius = d / 2), radius = d / 2, center = c)
        }
    }
}
