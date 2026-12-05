package kz.innotech.nutrimate.droid.ui.nutrik

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.NutrikReaction
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

private val EaseOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
private val EaseIn = CubicBezierEasing(0.42f, 0f, 1f, 1f)

/**
 * Нутрик-помощник: на каждое важное действие выбегает снизу слева (над таб-баром),
 * ест продукт / спотыкается и грустит / радуется, говорит реплику и убегает обратно.
 * Нажатие — убежать сразу. Отключается в Profile → Nutrik.
 */
@Composable
fun NutrikBuddy(modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf<NutrikReaction?>(null) }
    var mood by remember { mutableStateOf(NutrikMood.RUN) }
    var showBubble by remember { mutableStateOf(false) }
    var facingLeft by remember { mutableStateOf(false) }
    val x = remember { Animatable(-200f) }
    val fall = remember { Animatable(0f) }
    val scene = remember { arrayOfNulls<Job>(1) }

    suspend fun leave() {
        showBubble = false
        facingLeft = true
        mood = NutrikMood.RUN
        x.animateTo(-200f, tween(650, easing = EaseIn))
        current = null
        store.reaction = null
    }

    suspend fun play(r: NutrikReaction) {
        // небольшая пауза — чтобы успел закрыться лист, из которого пришло действие
        delay(300)
        current = r
        showBubble = false
        fall.snapTo(0f)
        facingLeft = false
        mood = NutrikMood.RUN
        x.snapTo(-200f)
        x.animateTo(0f, tween(700, easing = EaseOut))
        when (r.kind) {
            NutrikReaction.Kind.SAD -> {
                // неуклюжий: спотыкается, падает, лежит со звёздочками, встаёт грустный
                mood = NutrikMood.FALL
                haptics.play(Haptic.HEAVY)
                kotlinx.coroutines.coroutineScope {
                    val down = launch { fall.animateTo(1f, swiftSpring(0.3, 0.55)) }
                    delay(300)
                    showBubble = true
                    delay(1000)
                    down.cancel()
                    launch { fall.animateTo(0f, swiftSpring(0.5, 0.6)) }
                    mood = NutrikMood.SAD
                    delay(1600)
                }
            }
            NutrikReaction.Kind.EAT -> {
                mood = NutrikMood.EATING
                showBubble = true
                delay(2600)
            }
            NutrikReaction.Kind.CHEER -> {
                mood = NutrikMood.CHEER
                haptics.play(Haptic.LIGHT)
                showBubble = true
                delay(2300)
            }
        }
        leave()
    }

    LaunchedEffect(Unit) {
        snapshotFlow { store.reaction }.filterNotNull().collect { r ->
            scene[0]?.cancel()
            scene[0] = scope.launch { play(r) }
        }
    }

    val c = current ?: return // пока сценки нет — Нутрик не рисуется вовсе
    Column(
        modifier
            .padding(start = 10.dp, bottom = 4.dp)
            .graphicsLayer { translationX = x.value.dp.toPx() }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                scene[0]?.cancel()
                scene[0] = scope.launch { leave() }
            },
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AnimatedVisibility(
            showBubble,
            enter = scaleIn(swiftSpring(0.4, 0.7), initialScale = 0.6f, transformOrigin = TransformOrigin(0f, 1f)) + fadeIn(swiftSpring(0.4, 1.0)),
            exit = fadeOut(tween(200, easing = EaseOut)),
        ) {
            val shape = rounded(16.dp)
            Box(
                Modifier
                    .padding(start = 30.dp)
                    .softShadow(shape, Color.Black.copy(alpha = 0.12f), 8.dp, 3.dp)
                    .background(NM.appBackground.copy(alpha = 0.94f), shape)
                    .background(NM.paper.copy(alpha = 0.55f), shape)
                    .border(1.dp, NM.paper.copy(alpha = 0.9f), shape)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .widthIn(max = 240.dp),
            ) { Text(c.text, style = T.subheadline.semibold().color(NM.burgundy)) }
        }
        NutrikView(
            mood,
            Modifier
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0f, 1f)
                    rotationZ = -82f * fall.value
                    translationY = 6.dp.toPx() * fall.value
                }
                .graphicsLayer { scaleX = if (facingLeft) -1f else 1f },
            size = 74.dp,
            food = c.emoji,
            clumsy = false,
            tappable = false,
        )
    }
}
