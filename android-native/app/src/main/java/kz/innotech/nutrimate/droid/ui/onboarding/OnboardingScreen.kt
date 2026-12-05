package kz.innotech.nutrimate.droid.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.BMICategory
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Profile
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikMood
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikView
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.IosSlider
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PlainField
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.Sans
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.Serif
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.ToggleRow
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import java.util.Locale
import kotlin.math.roundToInt

private const val LAST_STEP = 4

/** Только для снимков экрана (debug): с какого шага начать регистрацию. */
object OnboardingShot {
    var step: Int = 0
}

private fun bmiColor(c: BMICategory) = when (c) {
    BMICategory.UNDER -> Color(0xFF7CC4FF)
    BMICategory.NORMAL -> Color(0xFF3CCB6C)
    BMICategory.OVER -> Color(0xFFFFB020)
    BMICategory.OBESE -> Color(0xFFFF4D4D)
}

/** Знакомство с Нутриком и регистрация (данные хранятся только на телефоне). */
@Composable
fun OnboardingScreen() {
    val store = LocalStore.current
    val haptics = LocalHaptics.current
    val focus = LocalFocusManager.current
    /* 0 язык · 1 знакомство · 2 имя · 3 параметры · 4 активность и цель */
    var step by rememberSaveable { mutableIntStateOf(OnboardingShot.step.coerceIn(0, LAST_STEP)) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var isMan by rememberSaveable { mutableStateOf(true) }
    var age by rememberSaveable { mutableIntStateOf(20) }
    var weight by rememberSaveable { mutableFloatStateOf(70f) }
    var height by rememberSaveable { mutableFloatStateOf(175f) }
    var demo by rememberSaveable { mutableStateOf(true) }
    var activity by rememberSaveable { mutableIntStateOf(1) }
    var goal by rememberSaveable { mutableIntStateOf(0) }
    var goalTouched by rememberSaveable { mutableStateOf(false) }

    // временный профиль для живого расчёта цели калорий
    val preview = Profile(isMan = isMan, age = age, weight = weight.toDouble(), height = height.toDouble(), activity = activity, goal = goal)
    // недовесу не даём выбрать похудение
    val finalGoal = if (preview.bmiCategory == BMICategory.UNDER && goal < 0) 0 else goal
    val lang = store.data.language
    val line = when (step) {
        0 -> lang.hello
        1 -> L("Hi! I'm Nutrik 🐾 I help people stop wasting food. Nice to meet you!")
        2 -> L("What should I call you?")
        3 -> L("A few numbers so I can count your daily calories 📏")
        else -> when (preview.bmiCategory) {
            BMICategory.UNDER -> L("How active are you? You're a bit light — I'd suggest \"Gain\" 🍝")
            BMICategory.OVER, BMICategory.OBESE -> L("How active are you? A gentle \"Lose\" goal works best — no strict diets! 🥗")
            BMICategory.NORMAL -> L("How active are you, and what's your goal? 🎯")
        }
    }
    val blocked = step == 2 && name.isBlank()

    fun next() {
        if (blocked) return
        haptics.play(Haptic.LIGHT)
        focus.clearFocus()
        if (step < LAST_STEP) step++
        else store.register(
            name = name.trim(), email = email, isMan = isMan, age = age,
            weight = weight.toDouble(), height = height.toDouble(), activity = activity, goal = finalGoal, demo = demo,
        )
    }

    BackHandler(step > 0) { step-- }

    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { if (scroll.isScrollInProgress) focus.clearFocus() }

    Box(Modifier.fillMaxSize()) {
        LiveBackground()
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(scroll)
                .padding(start = 22.dp, end = 22.dp, bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Spacer(Modifier.height(30.dp))
            Text("NutriMate", style = T.style(40f, 48f, FontWeight.Bold, Serif, NM.burgundy))
            key(lang) { Text(L("Eat well · waste less · save the planet"), style = T.subheadline.color(NM.burgundy.copy(alpha = 0.7f)), textAlign = TextAlign.Center) }
            NutrikView(if (step <= 1) NutrikMood.WAVE else NutrikMood.HAPPY, size = 150.dp)
            AnimatedContent(
                targetState = line,
                transitionSpec = {
                    (scaleIn(swiftSpring(0.5, 0.8), initialScale = 0.9f) + fadeIn(swiftSpring(0.5, 1.0)))
                        .togetherWith(fadeOut(swiftSpring(0.25, 1.0)))
                        .using(SizeTransform(clip = false) { _, _ -> swiftSpring(0.5, 0.8) })
                },
                label = "line",
            ) { text ->
                Box(Modifier.fillMaxWidth().background(NM.paper.copy(alpha = 0.72f), rounded(18.dp)).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(text, style = T.body.color(NM.burgundy), textAlign = TextAlign.Center)
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    (slideInHorizontally(swiftSpring(0.5, 0.8)) { it } + fadeIn(swiftSpring(0.5, 1.0)))
                        .togetherWith(slideOutHorizontally(swiftSpring(0.5, 0.8)) { it } + fadeOut(swiftSpring(0.3, 1.0)))
                        .using(SizeTransform(clip = false) { _, _ -> swiftSpring(0.5, 0.8) })
                },
                label = "step",
            ) { s ->
                Box(Modifier.fillMaxWidth()) {
                    when (s) {
                        0 -> LanguagePicker(store.data.language) { l -> store.update { it.copy(language = l) } }
                        2 -> key(store.data.language) {
                            GlassCard(spacing = 12.dp) {
                                Field(
                                    L("Your name"), name, "person.fill",
                                    KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                ) { name = it }
                                Field(
                                    L("Email (optional)"), email, "envelope.fill",
                                    KeyboardOptions(keyboardType = KeyboardType.Email, autoCorrectEnabled = false, capitalization = KeyboardCapitalization.None),
                                ) { email = it }
                            }
                        }
                        3 -> key(store.data.language) {
                            val label = T.body.color(NM.burgundy)
                            GlassCard(spacing = 14.dp) {
                                Segmented(listOf(true to L("Male"), false to L("Female")), isMan) { isMan = it }
                                Stepper(L("Age: {0}", age), age, 10..100, style = label) { age = it }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(L("Weight: {0} kg", weight.roundToInt()), style = label)
                                    IosSlider(weight, 35f..180f, 1f) { weight = it }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(L("Height: {0} cm", height.roundToInt()), style = label)
                                    IosSlider(height, 120f..220f, 1f) { height = it }
                                }
                                ToggleRow(L("Fill my fridge with demo products"), demo, style = label) { demo = it }
                            }
                        }
                        4 -> key(store.data.language) {
                            LaunchedEffect(Unit) {
                                if (!goalTouched) goal = when (preview.bmiCategory) {
                                    BMICategory.UNDER -> 1
                                    BMICategory.OVER, BMICategory.OBESE -> -1
                                    BMICategory.NORMAL -> 0
                                }
                            }
                            ActivityGoal(
                                preview, activity, goal, preview.copy(goal = finalGoal).targetCalories,
                                onActivity = { activity = it },
                                onGoal = { goal = it; goalTouched = true },
                            )
                        }
                    }
                }
            }

            key(lang) {
                PrimaryButton(if (step == LAST_STEP) L("Start saving food 🌱") else L("Next"), enabled = !blocked) { next() }
                if (step > 0) {
                    Box(Modifier.pressable(1f) { step-- }.padding(horizontal = 12.dp, vertical = 2.dp)) {
                        Text(L("Back"), style = T.body.color(NM.burgundy))
                    }
                }
                Text(L("Your data stays on this iPhone."), style = T.caption.color(NM.secondary), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Шаг 0: выбор языка — крупные карточки, смена сразу (Нутрик здоровается на выбранном языке). */
@Composable
private fun LanguagePicker(current: AppLang, onPick: (AppLang) -> Unit) {
    val haptics = LocalHaptics.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (lang in AppLang.entries) {
            val on = current == lang
            val scale by animateFloatAsState(if (on) 1.02f else 1f, swiftSpring(0.35, 0.75), label = "lang")
            val shape = rounded(18.dp)
            Row(
                Modifier.fillMaxWidth()
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .pressable(1f) { haptics.play(Haptic.SELECTION); onPick(lang) }
                    .semantics(mergeDescendants = true) { selected = on }
                    .background(if (on) NM.burgundy.copy(alpha = 0.10f) else NM.paper.copy(alpha = 0.7f), shape)
                    .border(if (on) 1.5.dp else 1.dp, if (on) NM.burgundy.copy(alpha = 0.55f) else NM.paper.copy(alpha = 0.9f), shape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Emoji(lang.flag, 28.dp)
                Text(lang.native, style = T.title3.semibold().color(NM.burgundy), modifier = Modifier.weight(1f))
                SfIcon(if (on) "checkmark.circle.fill" else "circle", if (on) NM.burgundy else NM.burgundy.copy(alpha = 0.3f), 25.dp)
            }
        }
    }
}

@Composable
private fun Field(title: String, value: String, icon: String, keyboard: KeyboardOptions, onChange: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(NM.sand.copy(alpha = 0.8f), rounded(14.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SfIcon(icon, NM.burgundy, 19.dp)
        PlainField(value, onChange, title, Modifier.weight(1f), keyboard = keyboard)
    }
}

@Composable
private fun ActivityGoal(p: Profile, activity: Int, goal: Int, target: Int, onActivity: (Int) -> Unit, onGoal: (Int) -> Unit) {
    val haptics = LocalHaptics.current
    val underweight = p.bmiCategory == BMICategory.UNDER
    val headline = T.headline.color(NM.burgundy)
    GlassCard(spacing = 14.dp) {
        Text(L("Activity"), style = headline)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Profile.activityTitles.forEachIndexed { i, title ->
                val on = activity == i
                val shape = rounded(12.dp)
                Row(
                    Modifier.fillMaxWidth()
                        .pressable(1f) { haptics.play(Haptic.SELECTION); onActivity(i) }
                        .background(if (on) NM.burgundy.copy(alpha = 0.10f) else NM.sand.copy(alpha = 0.6f), shape)
                        .border(1.dp, if (on) NM.burgundy.copy(alpha = 0.5f) else Color.Transparent, shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(L(title), style = T.subheadline.color(NM.burgundy), modifier = Modifier.weight(1f))
                    SfIcon(if (on) "checkmark.circle.fill" else "circle", if (on) NM.burgundy else NM.burgundy.copy(alpha = 0.3f), 20.dp)
                }
            }
        }
        Text(L("Goal"), style = headline)
        Segmented(listOf(-1 to L("📉 Lose"), 0 to L("⚖️ Keep"), 1 to L("📈 Gain")), goal) { onGoal(it) }
        if (underweight && goal < 0) {
            Text(L("Your weight is already below the healthy range, so I'll plan for keeping it instead 💛"), style = T.caption.color(NM.warnOrange))
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(L("Your daily goal"), style = T.caption.bold().color(NM.burgundy.copy(alpha = 0.7f)))
                AnimatedContent(
                    targetState = target,
                    transitionSpec = {
                        val up = if (targetState > initialState) 1 else -1
                        (slideInVertically(swiftSpring(0.4, 0.9)) { it * up / 2 } + fadeIn())
                            .togetherWith(slideOutVertically(swiftSpring(0.4, 0.9)) { -it * up / 2 } + fadeOut())
                    },
                    label = "target",
                ) { kcal -> Text(L("{0} kcal", kcal), style = T.style(30f, 36f, FontWeight.Bold, color = NM.burgundy)) }
            }
            Box(Modifier.background(bmiColor(p.bmiCategory).copy(alpha = 0.18f), Capsule).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text(L("BMI {0}", String.format(Locale.US, "%.1f", p.bmi)), style = T.caption.bold().color(NM.burgundy))
            }
        }
        Text(
            L(
                "Base metabolism {0} × activity, {1}. You can change it later in Profile.", p.bmr,
                if (goal < 0 && !underweight) L("−400 to lose gently") else if (goal > 0) L("+300 to gain") else L("to keep your weight"),
            ),
            style = T.caption.color(NM.secondary),
        )
    }
}
