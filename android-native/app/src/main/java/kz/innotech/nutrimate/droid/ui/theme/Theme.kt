package kz.innotech.nutrimate.droid.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kz.innotech.nutrimate.droid.R
import kotlin.math.PI

/** Фирменные цвета NutriMate — те же, что в Theme.swift. Не менять. */
object NM {
    var dark by mutableStateOf(false)

    private fun dyn(light: Long, night: Long) = Color(if (dark) 0xFF000000 or night else 0xFF000000 or light)

    /** Бордовый для текста, иконок и тонких оттенков (в тёмной теме — светлый розово-бордовый). */
    val burgundy get() = dyn(0x6A041C, 0xEDB3C0)
    /** Бордовый как заливка (кнопки, выбранные чипы) под кремовым текстом. */
    val brand get() = dyn(0x6A041C, 0x7A0824)
    val brandLight get() = dyn(0x8E1230, 0xA3183E)
    val cream = Color(0xFFF5F1E5)
    val appBackground get() = dyn(0xF5F1E5, 0x160A0D)
    val sand get() = dyn(0xEAE2CF, 0x2C1A1E)
    /** «Бумага» стеклянных карточек и обводок. */
    val paper get() = dyn(0xFFFFFF, 0x3A2228)
    val freshGreen get() = dyn(0x2E7D32, 0x6CC070)
    val warnOrange get() = dyn(0xE65100, 0xFF8F45)
    val badRed get() = dyn(0xC62828, 0xFF6B66)
    val glassFill get() = paper.copy(alpha = 0.62f)
    /** iOS .primary / .secondary / .tertiary */
    val primary get() = if (dark) Color.White else Color.Black
    val secondary get() = if (dark) Color(0x99EBEBF5) else Color(0x993C3C43)
    val tertiary get() = if (dark) Color(0x4DEBEBF5) else Color(0x4D3C3C43)
    val separator get() = if (dark) Color(0x99545458) else Color(0x4A3C3C43)
    /** iOS systemRed / systemBlue */
    val red get() = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val blue get() = if (dark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    /** фон ячеек Form / List */
    val cell get() = if (dark) Color(0xFF2C1A1E) else Color.White
    fun blobPeach() = dyn(0xE9B8A8, 0x5C2232)
    fun blobGreen() = dyn(0xC9D8B6, 0x24331F)
    fun cardBottom() = dyn(0xFBF8F1, 0x2A171C)

    fun freshness(daysLeft: Int) = if (daysLeft < 0) badRed else if (daysLeft <= 2) warnOrange else freshGreen
}

/** iOS .fontDesign(.serif) → Source Serif 4 (OFL, assets/fonts); системные заголовки SF → Inter (OFL). */
val Serif = FontFamily(
    Font(R.font.source_serif_regular, FontWeight.Normal),
    Font(R.font.source_serif_semibold, FontWeight.Medium),
    Font(R.font.source_serif_semibold, FontWeight.SemiBold),
    Font(R.font.source_serif_bold, FontWeight.Bold),
    Font(R.font.source_serif_bold, FontWeight.ExtraBold),
)
val Sans = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_bold, FontWeight.ExtraBold),
)

/** Текстовые стили iOS (pt → sp) с теми же интерлиньяжами. */
object T {
    fun style(size: Float, line: Float, weight: FontWeight = FontWeight.Normal, family: FontFamily = Serif, color: Color = NM.primary) =
        TextStyle(
            fontFamily = family, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, color = color,
            // New York (serif в iOS) чуть шире Source Serif — добираем разрядкой, чтобы строки переносились так же
            letterSpacing = if (family == Serif) 0.02.em else TextUnit.Unspecified,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        )

    val largeTitle get() = style(34f, 41f)
    val title get() = style(28f, 34f)
    val title2 get() = style(22f, 28f)
    val title3 get() = style(20f, 25f)
    val headline get() = style(17f, 22f, FontWeight.SemiBold)
    val body get() = style(17f, 22f)
    val callout get() = style(16f, 21f)
    val subheadline get() = style(15f, 20f)
    val footnote get() = style(13f, 18f)
    val caption get() = style(12f, 16f)
    val caption2 get() = style(11f, 13f)
}

fun TextStyle.bold() = copy(fontWeight = FontWeight.Bold)
fun TextStyle.semibold() = copy(fontWeight = FontWeight.SemiBold)
fun TextStyle.heavy() = copy(fontWeight = FontWeight.ExtraBold)
fun TextStyle.color(c: Color) = copy(color = c)
fun TextStyle.size(s: TextUnit) = copy(fontSize = s, lineHeight = s * 1.22f)

/** SwiftUI .spring(response:dampingFraction:) → Compose spring (масса 1): stiffness = (2π/response)². */
fun <V> swiftSpring(response: Double = 0.5, damping: Double = 0.825, visibilityThreshold: V? = null): FiniteAnimationSpec<V> =
    spring(dampingRatio = damping.toFloat(), stiffness = ((2 * PI / response) * (2 * PI / response)).toFloat(), visibilityThreshold = visibilityThreshold)
