package kz.innotech.nutrimate.droid.ui.onboarding

import android.Manifest
import android.app.NotificationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.LK
import kz.innotech.nutrimate.droid.ui.AppTab
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

private class TutorialStep(val tab: AppTab, val title: String, val text: String, val mood: NutrikMood)

private val steps = listOf(
    TutorialStep(AppTab.HOME, LK("Home"), LK("Hi again! This is Home: what to eat first, the recipe of the day and your calories today."), NutrikMood.WAVE),
    TutorialStep(AppTab.FRIDGE, LK("Fridge"), LK("Your fridge! Every product has a freshness bar. Swipe right if you ate it, left to delete, bin or freeze it."), NutrikMood.HAPPY),
    TutorialStep(AppTab.SEARCH, LK("Add"), LK("The big ＋ button: {0} foods, search, camera and lists. Tap ＋ on a product to put it away, long-press to log what you ate."), NutrikMood.EATING),
    TutorialStep(AppTab.RECIPES, LK("Recipes"), LK("Recipes made from what you already have — food that expires soonest goes on top. Missing items go to the shopping list."), NutrikMood.HAPPY),
    TutorialStep(AppTab.PROFILE, LK("Profile"), LK("Your weight, daily goal, Eco Impact and medals live here. I can also remind you what to cook before food spoils!"), NutrikMood.WAVE),
    TutorialStep(AppTab.HOME, LK("Ready!"), LK("That's all! Let's eat well and waste nothing together 🌱"), NutrikMood.HAPPY),
)

private val EaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

/** Кнопка «Включить напоминания»: спрашивает разрешение и запоминает выбор. */
@Composable
private fun remindersRequest(store: AppStore): () -> Unit {
    val context = LocalContext.current
    fun finish(granted: Boolean) {
        store.update { it.copy(notifications = granted, notifyAsked = true) }
        store.say(if (granted) L("🔔 Nutrik will suggest what to cook at the right time") else L("Notifications are off in iPhone Settings"))
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { finish(it) }
    return {
        val enabled = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        if (enabled || Build.VERSION.SDK_INT < 33) finish(enabled) else launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

/**
 * Туториал: Нутрик проводит по всем вкладкам. Показывается один раз после регистрации
 * (повторить — Profile → «Replay tutorial»). Шаг сам переключает вкладку; таб-бар рисуется поверх затемнения.
 */
@Composable
fun TutorialOverlay(step: Int, onStep: (Int) -> Unit, tab: AppTab, onTab: (AppTab) -> Unit) {
    val store = LocalStore.current
    val haptics = LocalHaptics.current
    val scope = rememberCoroutineScope()
    val index = step.coerceIn(0, steps.lastIndex)
    val current = steps[index]
    val isLast = index >= steps.lastIndex
    val appear = remember { Animatable(0f) }
    var talking by remember { mutableStateOf(true) }
    val askReminders = remindersRequest(store)
    val goTab by rememberUpdatedState(onTab)

    LaunchedEffect(Unit) {
        if (tab != current.tab) goTab(current.tab)
        appear.animateTo(1f, tween(400, easing = EaseInOut))
    }
    // Нутрик «говорит», пока появляется текст шага
    LaunchedEffect(index) {
        talking = true
        delay(1800)
        talking = false
    }

    fun finish() {
        onTab(AppTab.HOME)
        scope.launch {
            appear.animateTo(0f, tween(400, easing = EaseInOut))
            onStep(0)
            store.finishTutorial()
        }
    }

    fun next() {
        haptics.play(Haptic.LIGHT)
        if (isLast) {
            finish()
            return
        }
        onStep(index + 1)
        onTab(steps[index + 1].tab)
    }

    val nextNow by rememberUpdatedState(::next)

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = appear.value }) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)).pointerInput(Unit) { detectTapGestures { nextNow() } })
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = LocalBottomBarPadding.current),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // карточка
            val shape = rounded(24.dp)
            Column(
                Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth()
                    .softShadow(shape, Color.Black.copy(alpha = 0.18f), 20.dp, 8.dp)
                    .background(NM.appBackground.copy(alpha = 0.97f), shape)
                    .background(NM.paper.copy(alpha = 0.4f), shape)
                    .border(1.dp, NM.paper.copy(alpha = 0.9f), shape)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimatedContent(
                    targetState = index,
                    transitionSpec = {
                        (slideInHorizontally(swiftSpring(0.45, 0.75)) { -it / 4 } + scaleIn(swiftSpring(0.45, 0.75), 0.96f, TransformOrigin(0f, 0.5f)) + fadeIn(swiftSpring(0.45, 1.0)))
                            .togetherWith(fadeOut(swiftSpring(0.2, 1.0)))
                            .using(SizeTransform(clip = false) { _, _ -> swiftSpring(0.45, 0.75) })
                    },
                    label = "tutorial",
                ) { i ->
                    val s = steps[i]
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NutrikView(if (talking && i == index) NutrikMood.TALK else s.mood, size = 78.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(L(s.title), style = T.title3.bold().color(NM.burgundy))
                            Text(L(s.text, FoodDB.shared.foods.size), style = T.callout.color(NM.burgundy.copy(alpha = 0.9f)))
                        }
                    }
                }
                if (current.tab == AppTab.PROFILE && !store.data.notifications) {
                    SoftButton(L("🔔 Turn on reminders"), onClick = askReminders)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (i in steps.indices) {
                            val w by animateDpAsState(if (i == index) 18.dp else 7.dp, swiftSpring(0.45, 0.75, Dp(0.5f)), label = "dot")
                            Box(Modifier.width(w).height(7.dp).background(if (i == index) NM.burgundy else NM.burgundy.copy(alpha = 0.2f), Capsule))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (!isLast) {
                        Box(Modifier.pressable(1f) { finish() }.padding(end = 8.dp, top = 8.dp, bottom = 8.dp)) {
                            Text(L("Skip"), style = T.subheadline.semibold().color(NM.burgundy.copy(alpha = 0.6f)), maxLines = 1)
                        }
                    }
                    Box(
                        Modifier.widthIn(max = 190.dp).pressable(1f) { next() }
                            .background(Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), Capsule)
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                    ) { FitText(if (isLast) L("Let's go! 🌱") else L("Next"), T.headline.color(NM.cream), minScale = 0.75f) }
                }
            }
            if (!isLast) TabArrow(AppTab.entries.indexOf(current.tab))
        }
    }
}

/** Стрелка над нужной вкладкой: таб-бар имеет отступ 14 + 6 по бокам и 5 равных кнопок. */
@Composable
private fun TabArrow(tabIndex: Int) {
    val bounce by rememberInfiniteTransition(label = "arrow")
        .animateFloat(4f, -4f, infiniteRepeatable(tween(600, easing = EaseInOut), RepeatMode.Reverse), label = "bounce")
    BoxWithConstraints(Modifier.fillMaxWidth().height(28.dp)) {
        val bar = minOf(maxWidth - 28.dp, 520.dp)
        val left = (maxWidth - bar) / 2 + 6.dp
        val item = (bar - 12.dp) / AppTab.entries.size
        val x by animateDpAsState(left + item * (tabIndex + 0.5f) - 11.dp, swiftSpring(0.45, 0.7, Dp(0.5f)), label = "arrowX")
        Canvas(Modifier.offset(x = x, y = 4.dp).size(22.dp, 19.dp).graphicsLayer { translationY = bounce.dp.toPx() }) {
            val triangle = Path().apply {
                moveTo(1.dp.toPx(), 1.dp.toPx())
                lineTo(size.width - 1.dp.toPx(), 1.dp.toPx())
                lineTo(size.width / 2, size.height - 1.dp.toPx())
                close()
            }
            val shadow = Path().apply { addPath(triangle, androidx.compose.ui.geometry.Offset(0f, 2.dp.toPx())) }
            drawPath(shadow, Color.Black.copy(alpha = 0.22f))
            drawPath(triangle, NM.cream)
        }
    }
}
