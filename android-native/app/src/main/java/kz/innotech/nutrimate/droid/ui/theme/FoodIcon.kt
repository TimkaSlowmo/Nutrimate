package kz.innotech.nutrimate.droid.ui.theme

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.FoodDB
import java.util.concurrent.ConcurrentHashMap

private val iconIds = ConcurrentHashMap<String, Int>()

/** Своя нарисованная иконка продукта (те же SVG, что в iOS), иначе системный эмодзи. */
@SuppressLint("DiscouragedApi")
@Composable
fun FoodIcon(emoji: String, name: String? = null, size: Dp = 28.dp, modifier: Modifier = Modifier) {
    val slug = name?.let { FoodDB.shared.byName[it]?.icon }
    val context = LocalContext.current
    val id = if (slug.isNullOrEmpty()) 0 else iconIds.getOrPut(slug) { context.resources.getIdentifier("fi_$slug", "drawable", context.packageName) }
    if (id != 0) Image(painterResource(id), null, modifier.size(size))
    else Emoji(emoji, size * 0.82f, modifier.size(size))
}

/** Эмодзи заданной высоты (не зависит от системного масштаба шрифта). */
@Composable
fun Emoji(emoji: String, size: Dp, modifier: Modifier = Modifier) {
    val sp = with(LocalDensity.current) { size.toSp() }
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(emoji, style = TextStyle(fontSize = sp, lineHeight = sp * 1.18f), maxLines = 1, softWrap = false, modifier = Modifier.wrapContentSize(unbounded = true))
    }
}
