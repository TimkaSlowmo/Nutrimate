package kz.innotech.nutrimate.droid.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.Medal
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.nutrik.NutrikBuddy
import kz.innotech.nutrimate.droid.ui.onboarding.OnboardingScreen
import kz.innotech.nutrimate.droid.ui.onboarding.TutorialOverlay
import kz.innotech.nutrimate.droid.ui.profile.ProfileScreen
import kz.innotech.nutrimate.droid.ui.recipes.CookModeScreen
import kz.innotech.nutrimate.droid.ui.recipes.RecipeDetailScreen
import kz.innotech.nutrimate.droid.ui.recipes.RecipesScreen
import kz.innotech.nutrimate.droid.ui.screens.FridgeScreen
import kz.innotech.nutrimate.droid.ui.screens.HomeScreen
import kz.innotech.nutrimate.droid.ui.screens.SearchScreen
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Detent
import kz.innotech.nutrimate.droid.ui.theme.Emoji
import kz.innotech.nutrimate.droid.ui.theme.FitText
import kz.innotech.nutrimate.droid.ui.theme.LocalBottomBarPadding
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetController
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.backdropSource
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.frosted
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rememberBackdrop
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring

/** Что открыть сразу при запуске в режиме скриншотов (только debug-сборка). */
data class ShotRoute(
    val tab: AppTab = AppTab.HOME, val sheet: String? = null, val item: String? = null, val place: String? = null,
    val serves: Int? = null, val cookPage: Int = 2, val cookTimer: Boolean = false,
)

@Composable
fun Root(shot: ShotRoute = ShotRoute()) {
    val store = LocalStore.current
    val sheets = remember { SheetController() }
    CompositionLocalProvider(LocalSheets provides sheets) {
        // смена языка — сразу: экраны пересоздаются с новыми строками
        Box(Modifier.fillMaxSize().background(NM.appBackground)) {
            AnimatedContent(
                targetState = store.data.profile.registered,
                transitionSpec = { (fadeIn(swiftSpring(0.5, 0.9)) + scaleIn(swiftSpring(0.5, 0.9), initialScale = 1.03f)) togetherWith fadeOut(swiftSpring(0.4, 1.0)) },
                label = "registered",
            ) { registered ->
                if (registered) key(store.data.language) { MainTabs(shot) } else OnboardingScreen()
            }
            // на главном экране листы рисует MainTabs (им нужна навигация), здесь — только при регистрации
            if (!store.data.profile.registered) key(store.data.language) { sheets.Host() }
            Toast()
            val medal = store.newMedal
            LaunchedEffect(medal) {
                if (medal != null) {
                    sheets.show(Detent.Medium) { close -> MedalUnlocked(medal, close) }
                    store.newMedal = null
                }
            }
        }
    }
}

@Composable
private fun MainTabs(shot: ShotRoute) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val controller = rememberNavController()
    val entry by controller.currentBackStackEntryAsState()
    var tab by rememberSaveable { androidx.compose.runtime.mutableStateOf(shot.tab) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    val backdrop = rememberBackdrop()

    val nav = remember(controller) {
        object : AppNav {
            override fun tab(t: AppTab) {
                sheets.closeAll()
                tab = t
                if (!controller.popBackStack("tabs", false)) controller.navigate("tabs")
            }

            override fun openRecipe(name: String, serves: Int?) {
                sheets.closeAll()
                controller.navigate("recipe/${Uri.encode(name)}?serves=${serves ?: 0}")
            }
        }
    }

    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barBottom: Dp = max(navInset + 8.dp, 30.dp)

    LaunchedEffect(Unit) { if (shot.sheet != null) ShotSheets.open(shot, store, sheets) }
    // «Готовить» в уведомлении — режим готовки этого рецепта листом поверх любого экрана
    val cook = store.cookRequest
    LaunchedEffect(cook) {
        if (cook != null) {
            sheets.show { c -> CookModeScreen(cook, inSheet = true, close = c) }
            store.cookRequest = null
        }
    }

    CompositionLocalProvider(LocalNav provides nav, LocalBottomBarPadding provides barBottom + 70.dp) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().backdropSource(backdrop)) {
                NavHost(
                    controller, startDestination = "tabs",
                    enterTransition = { slideInHorizontally(swiftSpring(0.4, 1.0)) { it } },
                    exitTransition = { slideOutHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 } },
                    popEnterTransition = { slideInHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 } },
                    popExitTransition = { slideOutHorizontally(swiftSpring(0.4, 1.0)) { it } },
                ) {
                    composable("tabs") {
                        val holder = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
                        AnimatedContent(
                            targetState = tab,
                            transitionSpec = { fadeIn(swiftSpring(0.28, 1.0)) togetherWith fadeOut(swiftSpring(0.18, 1.0)) },
                            label = "tab",
                        ) { t ->
                            holder.SaveableStateProvider(t.route) {
                                when (t) {
                                    AppTab.HOME -> HomeScreen()
                                    AppTab.FRIDGE -> FridgeScreen()
                                    AppTab.SEARCH -> SearchScreen()
                                    AppTab.RECIPES -> RecipesScreen()
                                    AppTab.PROFILE -> ProfileScreen()
                                }
                            }
                        }
                    }
                    composable(
                        "recipe/{name}?serves={serves}",
                        arguments = listOf(navArgument("name") { type = NavType.StringType }, navArgument("serves") { type = NavType.IntType; defaultValue = 0 }),
                    ) { e ->
                        RecipeDetailScreen(
                            e.arguments?.getString("name").orEmpty(),
                            e.arguments?.getInt("serves")?.takeIf { it > 0 },
                            onBack = { controller.popBackStack() },
                        )
                    }
                }
            }

            if (store.data.profile.tutorialDone && store.data.nutrikBuddy) {
                NutrikBuddy(Modifier.align(Alignment.BottomStart).padding(bottom = barBottom + 70.dp))
            }

            UndoPill(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = barBottom + 76.dp))

            if (!store.data.profile.tutorialDone) {
                TutorialOverlay(tutorialStep, { tutorialStep = it }, tab) { nav.tab(it) }
            }

            val shownTab = if (entry?.destination?.route?.startsWith("recipe") == true) AppTab.RECIPES.takeIf { tab == AppTab.RECIPES } ?: tab else tab
            GlassTabBar(
                shownTab, backdrop,
                Modifier.align(Alignment.BottomCenter).padding(start = 14.dp, end = 14.dp, bottom = barBottom),
            ) { t -> nav.tab(t) }

            key(store.data.language) { sheets.Host() }
        }
    }
}

/** Стеклянная нижняя панель: 4 вкладки и крупная «＋ Добавить» в центре. «Капля» плавно перетекает. */
@Composable
fun GlassTabBar(selection: AppTab, backdrop: kz.innotech.nutrimate.droid.ui.theme.Backdrop, modifier: Modifier = Modifier, onSelect: (AppTab) -> Unit) {
    val haptics = LocalHaptics.current
    fun tap(t: AppTab) {
        haptics.play(Haptic.SOFT)
        onSelect(t)
    }
    BoxWithConstraints(
        modifier.widthIn(max = 520.dp).fillMaxWidth().height(66.dp)
            .softShadow(Capsule, Color.Black.copy(alpha = if (NM.dark) 0.35f else 0.14f), 18.dp, 8.dp)
            .frosted(backdrop)
            .background(NM.appBackground.copy(alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 0.55f else 0.94f), Capsule)
            .background(Brush.verticalGradient(listOf(NM.paper.copy(alpha = 0.28f), NM.appBackground.copy(alpha = 0.08f))), Capsule)
            .border(1.dp, Brush.verticalGradient(listOf(NM.paper, NM.paper.copy(alpha = 0.2f), NM.paper.copy(alpha = 0.6f))), Capsule)
            .pointerInput(Unit) { detectDragGestures { _, _ -> } }
            .padding(6.dp),
    ) {
        val slot = maxWidth / 5
        val index = AppTab.entries.indexOf(selection)
        val x by animateDpAsState(slot * index, swiftSpring(0.32, 0.86, Dp(0.5f)), label = "pill")
        val pill by animateFloatAsState(if (selection == AppTab.SEARCH) 0f else 1f, swiftSpring(0.32, 0.86), label = "pillA")
        Box(
            Modifier.offset(x = x).width(slot).height(54.dp).graphicsLayer { alpha = pill.coerceIn(0f, 1f) }
                .background(NM.burgundy.copy(alpha = 0.12f), Capsule).border(1.dp, NM.paper.copy(alpha = 0.9f), Capsule),
        )
        Row(Modifier.fillMaxWidth().height(54.dp)) {
            for (t in AppTab.entries) {
                val sel = selection == t
                val tint = if (sel || t == AppTab.SEARCH) NM.burgundy else NM.burgundy.copy(alpha = 0.6f)
                Column(
                    Modifier.width(slot).height(54.dp)
                        .pressable(if (t == AppTab.SEARCH) 0.94f else 1f) { if (selection != t) tap(t) else if (t != AppTab.SEARCH) tap(t) }
                        .semantics(mergeDescendants = true) { contentDescription = t.title; selected = sel },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    if (t == AppTab.SEARCH) {
                        Box(
                            Modifier.size(52.dp, 38.dp).background(Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), Capsule)
                                .border(if (sel) 2.dp else 1.dp, Color.White.copy(alpha = if (sel) 0.7f else 0.25f), Capsule),
                            contentAlignment = Alignment.Center,
                        ) { SfIcon("plus", NM.cream, 24.dp) }
                        Spacer(Modifier.height(1.dp))
                    } else {
                        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) { SfIcon(t.icon, tint, 23.dp) }
                        Spacer(Modifier.height(3.dp))
                    }
                    FitText(
                        t.title, T.style(12f, 14f, FontWeight.Bold, color = tint),
                        Modifier.padding(horizontal = 4.dp), minScale = 0.6f, textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/** Плашка «Съел: 🥚 Яйца · Отменить» — 6 секунд после действия, свайп вниз — скрыть. */
@Composable
private fun UndoPill(modifier: Modifier) {
    val store = LocalStore.current
    val current = store.undo
    var shown by remember { androidx.compose.runtime.mutableStateOf(current) }
    if (current != null) shown = current
    AnimatedVisibility(
        current != null, modifier.padding(start = 96.dp),
        enter = slideInVertically(swiftSpring(0.4, 0.75)) { it } + fadeIn(),
        exit = slideOutVertically(swiftSpring(0.3, 1.0)) { it } + fadeOut(),
    ) {
        val u = shown ?: return@AnimatedVisibility
        Row(
            Modifier.widthIn(max = 340.dp).softShadow(Capsule, Color.Black.copy(alpha = 0.14f), 12.dp, 5.dp)
                .background(NM.paper, Capsule).border(1.dp, NM.burgundy.copy(alpha = 0.12f), Capsule)
                .pointerInput(Unit) { detectDragGestures { c, d -> c.consume(); if (d.y > 6 || kotlin.math.abs(d.x) > 18) store.dismissUndo() } }
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(28.dp).background(NM.brand, CircleShape), contentAlignment = Alignment.Center) { SfIcon(u.icon, NM.cream, 15.dp) }
            FitText(u.text, T.subheadline.semibold().color(NM.burgundy), Modifier.weight(1f, fill = false), minScale = 0.8f)
            Box(Modifier.pressable(0.94f) { store.performUndo() }.background(NM.brand, Capsule).padding(horizontal = 14.dp, vertical = 7.dp)) {
                Text(L("Undo"), style = T.subheadline.bold().color(NM.cream), maxLines = 1)
            }
        }
    }
}

@Composable
private fun Toast() {
    val store = LocalStore.current
    val current = store.toast
    var shown by remember { androidx.compose.runtime.mutableStateOf(current) }
    if (current != null) shown = current
    val top = kz.innotech.nutrimate.droid.ui.theme.statusBarTop()
    Box(Modifier.fillMaxWidth().padding(top = top + 6.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            current != null,
            enter = slideInVertically(swiftSpring(0.4, 0.7)) { -it * 2 } + fadeIn(),
            exit = slideOutVertically(swiftSpring(0.3, 1.0)) { -it * 2 } + fadeOut(),
        ) {
            Box(
                Modifier.softShadow(Capsule, Color.Black.copy(alpha = 0.12f), 10.dp, 4.dp)
                    .background(NM.paper.copy(alpha = 0.96f), Capsule).border(1.dp, NM.paper.copy(alpha = 0.9f), Capsule)
                    .pressable(1f) { store.toast = null }.padding(horizontal = 16.dp, vertical = 10.dp),
            ) { Text(shown.orEmpty(), style = T.subheadline.semibold().color(NM.burgundy), textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun MedalUnlocked(medal: Medal, close: () -> Unit) {
    var pop by remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(Unit) { pop = true }
    val s by animateFloatAsState(if (pop) 1f else 0.3f, swiftSpring(0.5, 0.45), label = "medal")
    val r by animateFloatAsState(if (pop) 0f else -25f, swiftSpring(0.5, 0.45), label = "medalR")
    Column(
        Modifier.fillMaxWidth().padding(24.dp).padding(top = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(L("New medal!"), style = T.title2.bold().color(NM.burgundy))
        Emoji(medal.emoji, 84.dp, Modifier.graphicsLayer { scaleX = s; scaleY = s; rotationZ = r })
        Text(L(medal.title), style = T.title3.bold())
        Text(L(medal.desc), style = T.body.color(NM.secondary), textAlign = TextAlign.Center)
        PrimaryButton(L("Yay! 🎉"), Modifier.padding(top = 6.dp), onClick = close)
    }
}
