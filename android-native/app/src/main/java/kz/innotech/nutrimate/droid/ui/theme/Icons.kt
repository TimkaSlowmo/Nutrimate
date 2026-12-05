package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

/**
 * Собственные векторные значки интерфейса, нарисованные по образу тех, что использует iOS-версия
 * (SF Symbols копировать нельзя — это рисунки Apple, поэтому пути свои). Сетка 24×24.
 * `fill` — заливка (fillType evenOdd: внутренние контуры вырезаются), `line` — обводка.
 */
object Sf {
    private class Def(val fill: String? = null, val line: String? = null, val width: Float = 2f)

    private fun circle(cx: Float, cy: Float, r: Float) = "M${cx - r},${cy}a$r,$r 0,1 0,${2 * r},0a$r,$r 0,1 0,${-2 * r},0z"

    private val defs: Map<String, Def> by lazy {
        mapOf(
            "house.fill" to Def(fill = "M12,2.6 L22.4,11.4 C23,12 22.6,13 21.8,13 L20,13 L20,20 C20,20.8 19.4,21.4 18.6,21.4 L14.4,21.4 L14.4,15.2 L9.6,15.2 L9.6,21.4 L5.4,21.4 C4.6,21.4 4,20.8 4,20 L4,13 L2.2,13 C1.4,13 1,12 1.6,11.4 Z M17,3.6 L19.4,3.6 L19.4,7.2 L17,5.2 Z"),
            "refrigerator.fill" to Def(fill = "M7.5,1.8 L16.5,1.8 C17.9,1.8 19,2.9 19,4.3 L19,8.4 L5,8.4 L5,4.3 C5,2.9 6.1,1.8 7.5,1.8 Z M7,3.8 L7,6.6 L8.4,6.6 L8.4,3.8 Z M5,9.8 L19,9.8 L19,15.4 L5,15.4 Z M7,10.9 L7,13.6 L8.4,13.6 L8.4,10.9 Z M5,16.8 L19,16.8 L19,19.4 C19,20.4 18.4,21.2 17.4,21.4 L17.4,22.4 L15.6,22.4 L15.6,21.5 L8.4,21.5 L8.4,22.4 L6.6,22.4 L6.6,21.4 C5.6,21.2 5,20.4 5,19.4 Z"),
            "plus" to Def(line = "M12,4 L12,20 M4,12 L20,12", width = 2.6f),
            "minus" to Def(line = "M4.5,12 L19.5,12", width = 2.6f),
            "fork.knife" to Def(
                fill = "M16.6,2.2 C18.8,3 20,6.4 19.8,10.2 C19.7,12.2 19,13.2 17.9,13.7 L18.3,21 C18.4,22.6 15.9,22.6 16,21 Z",
                line = "M5,2.6 L5,8 M7.8,2.6 L7.8,8 M10.6,2.6 L10.6,8 M5,8 C5,12 10.6,12 10.6,8 M7.8,11 L7.8,21.2", width = 1.8f,
            ),
            "person.crop.circle.fill" to Def(fill = circle(12f, 12f, 10.5f) + circle(12f, 9.4f, 3.7f) + "M5.6,18 C7,15.4 9.3,14.2 12,14.2 C14.7,14.2 17,15.4 18.4,18 C16.8,19.7 14.5,20.7 12,20.7 C9.5,20.7 7.2,19.7 5.6,18 Z"),
            "person.fill" to Def(fill = circle(12f, 7.4f, 4.6f) + "M3.4,20.6 C3.8,15.8 7.4,13.6 12,13.6 C16.6,13.6 20.2,15.8 20.6,20.6 C20.6,21.4 20,21.8 19.2,21.8 L4.8,21.8 C4,21.8 3.4,21.4 3.4,20.6 Z"),
            "envelope.fill" to Def(fill = "M4,5 L20,5 C21,5 21.6,5.4 21.8,6.2 L12,13 L2.2,6.2 C2.4,5.4 3,5 4,5 Z M2,8.4 L12,15.3 L22,8.4 L22,17.4 C22,18.4 21.2,19 20.2,19 L3.8,19 C2.8,19 2,18.4 2,17.4 Z"),
            "magnifyingglass" to Def(line = circle(10f, 10f, 6.6f) + "M15,15 L21,21", width = 2f),
            "xmark" to Def(line = "M5.5,5.5 L18.5,18.5 M18.5,5.5 L5.5,18.5", width = 2.4f),
            "xmark.circle.fill" to Def(fill = circle(12f, 12f, 10.5f) + "M8.9,7.4 L12,10.5 L15.1,7.4 L16.6,8.9 L13.5,12 L16.6,15.1 L15.1,16.6 L12,13.5 L8.9,16.6 L7.4,15.1 L10.5,12 L7.4,8.9 Z"),
            "checkmark" to Def(line = "M4.5,12.8 L9.8,18 L19.5,6.5", width = 2.6f),
            "checkmark.circle.fill" to Def(fill = circle(12f, 12f, 10.5f) + "M16.4,7.6 L18,9 L10.8,17 L6.3,12.6 L7.8,11.1 L10.7,14 Z"),
            "circle" to Def(line = circle(12f, 12f, 9.6f), width = 1.8f),
            "chevron.right" to Def(line = "M8.8,4.5 L16.2,12 L8.8,19.5", width = 2.8f),
            "chevron.left" to Def(line = "M15.2,4.5 L7.8,12 L15.2,19.5", width = 2.8f),
            "chevron.down" to Def(line = "M4.5,8.8 L12,16.2 L19.5,8.8", width = 2.8f),
            "doc.text.viewfinder" to Def(line = "M2.5,7 L2.5,5 C2.5,3.5 3.5,2.5 5,2.5 L7,2.5 M17,2.5 L19,2.5 C20.5,2.5 21.5,3.5 21.5,5 L21.5,7 M21.5,17 L21.5,19 C21.5,20.5 20.5,21.5 19,21.5 L17,21.5 M7,21.5 L5,21.5 C3.5,21.5 2.5,20.5 2.5,19 L2.5,17 M8,6.8 L13,6.8 L16.4,10.2 L16.4,17.2 L8,17.2 Z M12.8,7 L12.8,10.4 L16.2,10.4", width = 1.7f),
            "plus.circle.fill" to Def(fill = circle(12f, 12f, 10.8f) + "M10.8,6.4 L13.2,6.4 L13.2,10.8 L17.6,10.8 L17.6,13.2 L13.2,13.2 L13.2,17.6 L10.8,17.6 L10.8,13.2 L6.4,13.2 L6.4,10.8 L10.8,10.8 Z"),
            "cart.fill" to Def(fill = "M6.2,6 L22,6 L19.8,14.2 L8.2,14.2 Z " + circle(9.6f, 19.8f, 1.9f) + circle(18f, 19.8f, 1.9f), line = "M1.8,3 L4.8,3 L8.2,16.4 L20,16.4", width = 1.8f),
            "cart.badge.plus" to Def(line = "M1.8,3 L4.8,3 L8.2,16 L19,16 L21,9 M7,9 L11,9 M17,1.8 L17,9 M13.4,5.4 L20.6,5.4 " + circle(9.5f, 19.8f, 1.3f) + circle(17.5f, 19.8f, 1.3f), width = 1.9f),
            "trash" to Def(line = "M4,6.4 L20,6.4 M9,6 L9,3.6 L15,3.6 L15,6 M6,6.6 L7,20.8 L17,20.8 L18,6.6 M9.6,10 L10,17.4 M14.4,10 L14,17.4", width = 1.7f),
            "trash.slash" to Def(line = "M4,6.4 L20,6.4 M9,6 L9,3.6 L15,3.6 L15,6 M6,6.6 L7,20.8 L17,20.8 L18,6.6 M2.5,2.5 L21.5,21.5", width = 1.7f),
            "xmark.bin.fill" to Def(fill = "M2.5,3.5 L21.5,3.5 L21.5,8 L2.5,8 Z M4,9.4 L20,9.4 L19,19.6 C18.9,20.8 18,21.4 17,21.4 L7,21.4 C6,21.4 5.1,20.8 5,19.6 Z M9.2,11.6 L12,14.2 L14.8,11.6 L16,12.8 L13.3,15.4 L16,18 L14.8,19.2 L12,16.6 L9.2,19.2 L8,18 L10.7,15.4 L8,12.8 Z"),
            "snowflake" to Def(line = "M12,2.5 L12,21.5 M3.8,7.2 L20.2,16.8 M3.8,16.8 L20.2,7.2 M9.4,3.8 L12,6.2 L14.6,3.8 M9.4,20.2 L12,17.8 L14.6,20.2 M3.4,10.6 L6.6,8.9 L6.6,5.3 M20.6,13.4 L17.4,15.1 L17.4,18.7 M3.4,13.4 L6.6,15.1 L6.6,18.7 M20.6,10.6 L17.4,8.9 L17.4,5.3", width = 1.6f),
            "hand.raised.fill" to Def(fill = "M8,3.8 C8,2.6 9.8,2.6 9.8,3.8 L9.8,11 L10.6,11 L10.6,2.6 C10.6,1.4 12.5,1.4 12.5,2.6 L12.5,11 L13.3,11 L13.3,3.6 C13.3,2.4 15.2,2.4 15.2,3.6 L15.2,12 L16,12 L16,6.2 C16,5 17.9,5 17.9,6.2 L17.9,15 C17.9,19.2 15.4,22.4 11.8,22.4 C9,22.4 7.4,21.2 6,19 L2.8,13.6 C2,12.2 3.8,11 4.9,12.3 L7.2,15 L7.2,5.2 Z"),
            "fork.knife.circle" to Def(line = circle(12f, 12f, 10f) + "M9,6.5 L9,17.5 M7,6.5 L7,9.5 C7,11.5 11,11.5 11,9.5 L11,6.5 M16,6.5 C14,8 14,12 16,13 L16,17.5", width = 1.5f),
            "lock.open" to Def(line = "M7,11 L7,7 C7,2.4 14,2.4 14,7 M5.5,11 L18.5,11 L18.5,21 L5.5,21 Z", width = 1.8f),
            "lock.open.fill" to Def(fill = "M5.5,10.6 L18.5,10.6 C19.3,10.6 20,11.2 20,12 L20,20 C20,20.8 19.3,21.4 18.5,21.4 L5.5,21.4 C4.7,21.4 4,20.8 4,20 L4,12 C4,11.2 4.7,10.6 5.5,10.6 Z", line = "M7.5,11 L7.5,6.8 C7.5,2.4 14.5,2.4 14.5,6.8", width = 2.2f),
            "scalemass" to Def(line = circle(12f, 6f, 2.8f) + "M7,9.5 L17,9.5 L20.5,20.5 L3.5,20.5 Z", width = 1.8f),
            "frying.pan" to Def(line = circle(9.5f, 14.5f, 7f) + "M14.5,9.5 L21,3", width = 2f),
            "arrow.uturn.backward" to Def(line = "M8,5 L3.5,9.5 L8,14 M3.5,9.5 L15,9.5 C22.5,9.5 22.5,20 15,20 L10,20", width = 2.2f),
            "bell.fill" to Def(fill = "M12,2.2 C16.2,2.2 18.4,5.4 18.4,9.4 C18.4,14.4 19.4,15.6 20.8,16.8 C21.4,17.4 21,18.4 20,18.4 L4,18.4 C3,18.4 2.6,17.4 3.2,16.8 C4.6,15.6 5.6,14.4 5.6,9.4 C5.6,5.4 7.8,2.2 12,2.2 Z M9.4,19.8 L14.6,19.8 C14.2,22.8 9.8,22.8 9.4,19.8 Z"),
            "bell.badge.fill" to Def(fill = "M10.8,2.6 C11.8,2.6 12.8,2.8 13.6,3.2 C12.2,5.8 13.4,9.2 16.4,10.2 C16.7,10.3 17,10.4 17.3,10.4 C17.4,14.6 18.4,15.7 19.8,16.9 C20.4,17.5 20,18.5 19,18.5 L2.8,18.5 C1.8,18.5 1.4,17.5 2,16.9 C3.4,15.7 4.4,14.5 4.4,9.8 C4.4,5.8 6.6,2.6 10.8,2.6 Z M8.4,19.9 L13.4,19.9 C13,22.8 8.8,22.8 8.4,19.9 Z " + circle(18f, 5.6f, 3.6f)),
            "star.fill" to Def(fill = "M12,2.4 L14.9,8.7 L21.8,9.5 L16.7,14.2 L18.1,21 L12,17.6 L5.9,21 L7.3,14.2 L2.2,9.5 L9.1,8.7 Z"),
            "flame.fill" to Def(fill = "M12.6,1.8 C13.4,6.4 19.4,8.8 19.4,14.8 C19.4,19 16.2,22.2 12,22.2 C7.8,22.2 4.6,19 4.6,14.8 C4.6,11.8 6,9.4 8,8 C8,10 8.8,11.4 10,12 C9.4,8 10,4.2 12.6,1.8 Z"),
            "square.and.pencil" to Def(line = "M11,5 L5.5,5 C4.4,5 3.5,5.9 3.5,7 L3.5,18.5 C3.5,19.6 4.4,20.5 5.5,20.5 L17,20.5 C18.1,20.5 19,19.6 19,18.5 L19,13 M9,15 L9.6,11.8 L18.6,2.8 C19.4,2 21.8,4.4 21,5.2 L12,14.2 Z", width = 1.7f),
            "pencil" to Def(fill = "M3.5,20.5 L4.5,15.8 L15.8,4.5 L19.5,8.2 L8.2,19.5 Z M17,3.4 L18,2.4 C19,1.4 22.6,5 21.6,6 L20.6,7 Z"),
            "timer" to Def(line = circle(12f, 13.5f, 8f) + "M9,2.5 L15,2.5 M12,13.5 L12,8.8", width = 1.8f),
            "gauge" to Def(line = circle(12f, 12f, 9.5f) + "M12,12 L16,8", width = 2f),
            "scale.mass.fill" to Def(fill = circle(12f, 5.4f, 3.4f) + "M7,8.8 L17,8.8 L21,21 L3,21 Z"),
            "figure" to Def(fill = circle(12f, 4.2f, 2.6f) + "M6,8 L18,8 L18,10 L14,10.4 L15.8,22 L13.6,22 L12,15 L10.4,22 L8.2,22 L10,10.4 L6,10 Z"),
            "heart.fill" to Def(fill = "M12,21 C6,17 2.2,13.4 2.2,8.8 C2.2,3.4 9.2,1.8 12,6.4 C14.8,1.8 21.8,3.4 21.8,8.8 C21.8,13.4 18,17 12,21 Z"),
            "globe" to Def(line = circle(12f, 12f, 9.5f) + "M2.5,12 L21.5,12 M12,2.5 C6.5,8 6.5,16 12,21.5 C17.5,16 17.5,8 12,2.5", width = 1.6f),
            "moon.stars.fill" to Def(fill = "M14,3 C9,4 6,8 6,12.5 C6,18 10.5,21.5 15,21.5 C18,21.5 20,20.5 21.5,18.5 C15,19.5 10.5,13 14,3 Z M19,3 L20,6 L23,7 L20,8 L19,11 L18,8 L15,7 L18,6 Z"),
            "sun.max.fill" to Def(fill = circle(12f, 12f, 5f), line = "M12,1.8 L12,4 M12,20 L12,22.2 M1.8,12 L4,12 M20,12 L22.2,12 M4.8,4.8 L6.4,6.4 M17.6,17.6 L19.2,19.2 M4.8,19.2 L6.4,17.6 M17.6,6.4 L19.2,4.8", width = 2f),
            "iphone" to Def(line = "M8,2.5 L16,2.5 C17,2.5 17.8,3.3 17.8,4.3 L17.8,19.7 C17.8,20.7 17,21.5 16,21.5 L8,21.5 C7,21.5 6.2,20.7 6.2,19.7 L6.2,4.3 C6.2,3.3 7,2.5 8,2.5 Z M10.5,4.8 L13.5,4.8", width = 1.7f),
            "info.circle" to Def(line = circle(12f, 12f, 9.8f) + "M12,10.5 L12,17 M12,7 L12,7.4", width = 2f),
            "camera.fill" to Def(fill = "M8.5,4 L15.5,4 L17,6.5 L20,6.5 C21.2,6.5 22,7.4 22,8.5 L22,18 C22,19.2 21.2,20 20,20 L4,20 C2.8,20 2,19.2 2,18 L2,8.5 C2,7.4 2.8,6.5 4,6.5 L7,6.5 Z " + circle(12f, 13f, 4f)),
            "photo" to Def(line = "M3,5 L21,5 L21,19 L3,19 Z M3,17 L9,11 L13,15 L16,12 L21,17 " + circle(15.5f, 9f, 1.4f), width = 1.7f),
            "chart.bar" to Def(line = "M4,20 L4,12 M10,20 L10,6 M16,20 L16,9 M21,20 L21,4", width = 2.6f),
            "bubble.left.and.bubble.right.fill" to Def(fill = "M3,3 L14,3 C15.2,3 16,3.8 16,5 L16,11 C16,12.2 15.2,13 14,13 L8,13 L4,16.5 L4.6,13 L3,13 C1.8,13 1,12.2 1,11 L1,5 C1,3.8 1.8,3 3,3 Z M17.4,8 L21,8 C22.2,8 23,8.8 23,10 L23,15.5 C23,16.7 22.2,17.5 21,17.5 L19.6,17.5 L20.2,21 L16,17.5 L10.5,17.5 C9.6,17.5 8.9,16.9 8.7,16.2 L10,14.6 L14,14.6 C16.2,14.6 17.4,13.2 17.4,11.4 Z"),
            "ellipsis.circle" to Def(fill = circle(7.2f, 12f, 1.5f) + circle(12f, 12f, 1.5f) + circle(16.8f, 12f, 1.5f), line = circle(12f, 12f, 10f), width = 1.7f),
            "book.fill" to Def(fill = "M2,4.6 C5,3.2 8.6,3.4 11.2,5.2 L11.2,20.6 C8.6,19 5,18.8 2,20 Z M12.8,5.2 C15.4,3.4 19,3.2 22,4.6 L22,20 C19,18.8 15.4,19 12.8,20.6 Z"),
            "sparkles" to Def(fill = "M9.5,4.5 C10.4,10 12,11.6 17.5,12.5 C12,13.4 10.4,15 9.5,20.5 C8.6,15 7,13.4 1.5,12.5 C7,11.6 8.6,10 9.5,4.5 Z M18,1.5 C18.4,4.4 19.1,5.1 22,5.5 C19.1,5.9 18.4,6.6 18,9.5 C17.6,6.6 16.9,5.9 14,5.5 C16.9,5.1 17.6,4.4 18,1.5 Z M18,15.5 C18.4,17.9 19.1,18.6 21.5,19 C19.1,19.4 18.4,20.1 18,22.5 C17.6,20.1 16.9,19.4 14.5,19 C16.9,18.6 17.6,17.9 18,15.5 Z"),
            "arrow.up" to Def(line = "M12,20 L12,4.5 M5.5,11 L12,4.5 L18.5,11", width = 2.8f),
            "arrow.clockwise" to Def(line = "M19.5,12 C19.5,16.2 16.2,19.5 12,19.5 C7.8,19.5 4.5,16.2 4.5,12 C4.5,7.8 7.8,4.5 12,4.5 C15,4.5 17.2,6 18.6,8.4 M19,3.8 L19,8.8 L14,8.8", width = 2f),
            "calendar" to Def(line = "M4,5.5 L20,5.5 L20,20.5 L4,20.5 Z M4,10 L20,10 M8,3 L8,7 M16,3 L16,7", width = 1.8f),
            "list.bullet" to Def(line = "M9,6 L21,6 M9,12 L21,12 M9,18 L21,18 M3.5,6 L4,6 M3.5,12 L4,12 M3.5,18 L4,18", width = 2.4f),
            "ellipsis" to Def(fill = circle(5f, 12f, 2f) + circle(12f, 12f, 2f) + circle(19f, 12f, 2f)),
            "play.fill" to Def(fill = "M6,3.5 L21,12 L6,20.5 Z"),
            "pause.fill" to Def(fill = "M6,4 L10,4 L10,20 L6,20 Z M14,4 L18,4 L18,20 L14,20 Z"),
            "square.and.arrow.up" to Def(line = "M8,9 L5.5,9 L5.5,21 L18.5,21 L18.5,9 L16,9 M12,15 L12,2.8 M8,6.4 L12,2.6 L16,6.4", width = 1.8f),
        )
    }

    private val cache = ConcurrentHashMap<String, ImageVector>()

    fun icon(name: String): ImageVector = cache.getOrPut(name) {
        val d = defs[name] ?: defs.getValue("circle")
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        d.fill?.let { b.addPath(addPathNodes(it), fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) }
        d.line?.let {
            b.addPath(addPathNodes(it), stroke = SolidColor(Color.Black), strokeLineWidth = d.width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        }
        b.build()
    }
}

@Composable
fun SfIcon(name: String, tint: Color = NM.burgundy, size: Dp = 20.dp, modifier: Modifier = Modifier, description: String? = null) {
    Icon(Sf.icon(name), description, modifier.size(size), tint = tint)
}
