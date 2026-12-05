package kz.innotech.nutrimate.droid.ui.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.Challenge
import kz.innotech.nutrimate.droid.data.Challenges
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikSays
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.semibold

/** Кольцо «выполнено N из 3». */
@Composable
private fun ChallengeRing(done: Int, total: Int, diameter: Dp) {
    val track = NM.burgundy.copy(alpha = 0.12f)
    val brush = Brush.verticalGradient(listOf(NM.brandLight, NM.brand))
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width * 0.12f
            drawCircle(track, size.width / 2, style = Stroke(w))
            if (done > 0) drawArc(brush, -90f, 360f * done / maxOf(1, total), false, Offset.Zero, Size(size.width, size.height), style = Stroke(w, cap = StrokeCap.Round))
        }
        val fs = diameter.value * (if (done == total) 0.42f else 0.3f)
        Text(if (done == total) "🏆" else "$done/$total", style = T.style(fs, fs * 1.2f, FontWeight.Bold, color = NM.burgundy))
    }
}

/** Строка задания: эмодзи, название, полоска прогресса, галочка. */
@Composable
private fun ChallengeRow(c: Challenge) {
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(if (c.done) NM.freshGreen.copy(alpha = 0.18f) else NM.paper.copy(alpha = 0.7f), CircleShape), contentAlignment = Alignment.Center) {
            Emoji(c.emoji, 25.dp)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(c.title, style = T.subheadline.semibold().color(NM.burgundy).copy(textDecoration = if (c.done) TextDecoration.LineThrough else TextDecoration.None))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    c.done -> {
                        SfIcon("checkmark.circle.fill", NM.freshGreen, 14.dp)
                        Text(L("Done · +{0} XP", Challenges.XP_PER_QUEST), style = T.caption.bold().color(NM.freshGreen))
                    }
                    c.missed -> Text(L("Not this week — next week you've got it 💪"), style = T.caption.color(NM.secondary))
                    else -> {
                        ProgressBar(c.fraction, Modifier.width(140.dp))
                        Text("${c.progress}/${c.target}", style = T.caption.bold().color(NM.burgundy.copy(alpha = 0.75f)).copy(fontFeatureSettings = "tnum"))
                    }
                }
            }
            if (!c.done) Text(c.hint, style = T.caption.color(NM.secondary))
        }
    }
}

@Composable
private fun Reward(emoji: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(emoji, style = T.body)
        Text(text, style = T.subheadline.color(NM.primary.copy(alpha = 0.85f)))
    }
}

/** Лист с заданиями недели: прогресс, подсказки, награды и итоги за всё время. */
@Composable
fun ChallengesScreen(close: () -> Unit) {
    val store = LocalStore.current
    val w = store.challenges
    val (quests, weeks) = Challenges.history(store.data.questsDone)
    val headline = when {
        w.allDone -> L("You did all 3 this week! I'm so proud of you 🥹")
        w.doneCount > 0 -> L("{0} down, {1} to go — let's save some food together!", w.doneCount, w.items.size - w.doneCount)
        else -> L("Three little missions for this week. Every one keeps food out of the bin!")
    }
    SheetScaffold(L("Weekly challenges"), trailing = { BarText(L("Done"), true, close) }, background = { LiveBackground() }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 34.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            NutrikSays(text = headline, mood = if (w.allDone) NutrikMood.HAPPY else NutrikMood.WAVE, size = 76.dp)
            GlassCard(radius = 20.dp, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ChallengeRing(w.doneCount, w.items.size, 72.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${dayMonth(w.weekStart)} – ${dayMonth(w.weekStart.plusDays(6))}", style = T.caption.semibold().color(NM.burgundy.copy(alpha = 0.65f)))
                        Text(L("{0} of {1} done", w.doneCount, w.items.size), style = T.title3.bold().color(NM.burgundy))
                        Text(L("New challenges every Monday · {0} left", Lp(w.daysLeft, "day|days")), style = T.caption.color(NM.secondary))
                    }
                }
            }
            GlassCard(radius = 20.dp, padding = 14.dp, spacing = 14.dp) {
                w.items.forEachIndexed { i, c ->
                    ChallengeRow(c)
                    if (i != w.items.lastIndex) Box(Modifier.fillMaxWidth().height(0.5.dp).background(NM.separator.copy(alpha = NM.separator.alpha * 0.5f)))
                }
            }
            GlassCard(radius = 20.dp, padding = 14.dp, spacing = 8.dp) {
                Text(L("Rewards"), style = T.headline.color(NM.burgundy))
                Reward("🎯", L("Each challenge: +{0} XP", Challenges.XP_PER_QUEST))
                Reward("🏆", L("All 3 in a week: +{0} XP bonus and the “Weekly Champion” medal", Challenges.XP_BONUS_ALL))
                Reward("🌍", L("Every rescued product also counts for your Eco Impact"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("$quests", L("challenges done"), "🎯", Modifier.weight(1f))
                StatTile("$weeks", L("champion weeks"), "🏆", Modifier.weight(1f))
                StatTile("${Challenges.xp(store.data.questsDone)}", L("XP earned"), "⭐", Modifier.weight(1f))
            }
        }
    }
}
