package kz.innotech.nutrimate.droid.ui.nutrik

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kz.innotech.nutrimate.droid.data.ChatMessage
import kz.innotech.nutrimate.droid.data.NutrikAI
import kz.innotech.nutrimate.droid.data.NutrikBrain
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.recipes.RecipeDetailScreen
import kz.innotech.nutrimate.droid.ui.theme.ActionItem
import kz.innotech.nutrimate.droid.ui.theme.BarIcon
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Capsule
import kz.innotech.nutrimate.droid.ui.theme.Chip
import kz.innotech.nutrimate.droid.ui.theme.LiveBackground
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import kz.innotech.nutrimate.droid.ui.theme.softShadow
import kz.innotech.nutrimate.droid.ui.theme.swiftSpring
import kotlin.math.max
import kotlin.math.sin

/** Чат с Нутриком (ChatView.swift): история сохраняется, ответы с кнопкой рецепта. */
@Composable
fun ChatScreen(close: () -> Unit) {
    val store = LocalStore.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var input by rememberSaveable { mutableStateOf("") }
    var mood by remember { mutableStateOf(NutrikMood.WAVE) }
    val list = rememberLazyListState()
    // сообщения, которые уже были на экране, появляются без анимации
    val seen = remember { store.data.chat.map { it.id }.toHashSet() }
    BackHandler(open != null) { open = null }
    AnimatedContent(
        open,
        transitionSpec = {
            if (targetState != null) slideInHorizontally(swiftSpring(0.4, 1.0)) { it } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 }
            else slideInHorizontally(swiftSpring(0.4, 1.0)) { -it / 3 } togetherWith slideOutHorizontally(swiftSpring(0.4, 1.0)) { it }
        },
        label = "chatPush",
    ) { name ->
        if (name != null) RecipeDetailScreen(name, null, onBack = { open = null }, inSheet = true)
        else Chat(
            close, list, seen, mood, input, { input = it },
            send = { raw ->
                if (raw.isNotBlank() && !store.chatTyping) {
                    input = ""
                    store.sendChat(raw) { r -> mood = if (r.mood == NutrikMood.TALK) NutrikMood.HAPPY else r.mood }
                }
            },
            openRecipe = { open = it },
        )
    }
}

@Composable
private fun Chat(
    close: () -> Unit,
    list: LazyListState,
    seen: HashSet<String>,
    mood: NutrikMood,
    input: String,
    onInput: (String) -> Unit,
    send: (String) -> Unit,
    openRecipe: (String) -> Unit,
) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    val focus = LocalFocusManager.current
    val chat = store.data.chat
    val typing = store.chatTyping
    val greeting = ChatMessage(
        id = "greeting",
        text = L("Hi, {0}! I'm Nutrik 🐾 Ask me what to cook, what expires soon, how to store food — or tell me what you don't like.", store.data.profile.name),
        fromUser = false,
    )

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(chat.lastOrNull()?.id, typing) {
        if (!typing && chat.isEmpty()) return@LaunchedEffect
        delay(50)
        val last = chat.size + if (typing) 1 else 0 // 0 — приветствие
        if (appeared) list.animateScrollToItem(last, 10_000) else list.scrollToItem(last, 10_000)
        appeared = true
    }
    // .scrollDismissesKeyboard(.interactively): тянем список вниз — клавиатура прячется
    val hideKeyboard = remember(focus) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 12f) focus.clearFocus()
                return Offset.Zero
            }
        }
    }

    SheetScaffold(
        L("Chat with Nutrik"),
        leading = {
            BarIcon("ellipsis.circle", description = L("Clear chat")) {
                sheets.menu(null, listOf(ActionItem(L("Clear chat"), destructive = true, icon = "trash") { store.clearChat() }))
            }
        },
        trailing = { BarText(L("Done"), bold = true, onClick = close) },
        background = { LiveBackground() },
    ) {
        Column(Modifier.fillMaxSize()) {
            Header(typing, mood)
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().nestedScroll(hideKeyboard), state = list,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "greeting") { Bubble(greeting, openRecipe) }
                items(chat, key = { it.id }) { m ->
                    val appear = remember(m.id) { Animatable(if (m.id in seen) 1f else 0f) }
                    LaunchedEffect(m.id) {
                        seen.add(m.id)
                        appear.animateTo(1f, swiftSpring(0.4, 0.75))
                    }
                    Box(
                        Modifier.animateItem(fadeInSpec = null).graphicsLayer {
                            val p = appear.value
                            scaleX = 0.8f + 0.2f * p
                            scaleY = scaleX
                            alpha = p.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(if (m.fromUser) 1f else 0f, 1f)
                        },
                    ) { Bubble(m, openRecipe) }
                }
                if (typing) item(key = "typing") { Box(Modifier.animateItem()) { TypingDots() } }
            }
            Suggestions(typing, send)
            InputBar(input, onInput, typing, send)
        }
    }
}

@Composable
private fun Header(typing: Boolean, mood: NutrikMood) {
    val store = LocalStore.current
    val aiOn = store.data.smartNutrik && NutrikAI.isConfigured
    val status = if (typing) L("typing…") else if (aiOn) L("Smart AI · online ✨") else L("Your zero-waste buddy · works offline")
    Column(Modifier.fillMaxWidth().background(NM.paper.copy(alpha = 0.35f))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NutrikView(if (typing) NutrikMood.TALK else mood, size = 58.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(L("Nutrik"), style = T.headline.color(NM.burgundy))
                Crossfade(status, label = "status") { Text(it, style = T.caption.color(NM.secondary)) }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(NM.paper.copy(alpha = 0.7f)))
    }
}

@Composable
private fun Bubble(m: ChatMessage, openRecipe: (String) -> Unit) {
    val store = LocalStore.current
    val shape = rounded(18.dp)
    val fill: Brush = if (m.fromUser) Brush.verticalGradient(listOf(NM.brandLight, NM.brand)) else SolidColor(NM.paper.copy(alpha = 0.82f))
    Row(
        Modifier.fillMaxWidth().padding(start = if (m.fromUser) 50.dp else 0.dp, end = if (m.fromUser) 0.dp else 50.dp),
        horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            Modifier.background(fill, shape)
                .border(1.dp, if (m.fromUser) Color.White.copy(alpha = 0.25f) else NM.paper.copy(alpha = 0.9f), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SelectionContainer { Text(m.text, style = T.callout.color(if (m.fromUser) NM.cream else NM.burgundy)) }
            if (m.ai == true) {
                Text(L("✨ AI · can be wrong"), style = T.caption2.semibold().color(NM.burgundy.copy(alpha = 0.45f)))
            }
            val recipe = m.recipe?.let { store.db.recipeByName[it] }
            if (recipe != null) {
                Row(
                    Modifier.pressable(1f) { openRecipe(recipe.name) }.background(NM.burgundy.copy(alpha = 0.1f), Capsule)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    SfIcon("book.fill", NM.burgundy, 13.dp)
                    Text(L("Open recipe"), style = T.caption.bold().color(NM.burgundy))
                }
            }
        }
    }
}

/** Три прыгающие точки «Нутрик печатает». */
@Composable
private fun TypingDots() {
    val time = remember { mutableDoubleStateOf(System.nanoTime() / 1e9) }
    LaunchedEffect(Unit) {
        while (true) withFrameNanos { time.doubleValue = it / 1e9 }
    }
    val shape = rounded(18.dp)
    Row(
        Modifier.background(NM.paper.copy(alpha = 0.82f), shape).border(1.dp, NM.paper.copy(alpha = 0.9f), shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) { i ->
            Box(
                Modifier.size(8.dp)
                    .graphicsLayer { translationY = (-4.dp.toPx() * max(0.0, sin(time.doubleValue * 7 - i * 0.8))).toFloat() }
                    .background(NM.burgundy.copy(alpha = 0.7f), CircleShape),
            )
        }
    }
}

@Composable
private fun Suggestions(typing: Boolean, send: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().graphicsLayer { alpha = if (typing) 0.5f else 1f }.horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (s in NutrikBrain.suggestions) {
            val text = L(s)
            Chip(text, modifier = Modifier.pressable(1f, enabled = !typing) { send(text) })
        }
    }
}

@Composable
private fun InputBar(input: String, onInput: (String) -> Unit, typing: Boolean, send: (String) -> Unit) {
    val blank = input.isBlank()
    val shape = rounded(20.dp)
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BasicTextField(
            input, onInput,
            Modifier.weight(1f).background(NM.paper.copy(alpha = 0.75f), shape).border(1.dp, NM.paper.copy(alpha = 0.9f), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            textStyle = T.body, maxLines = 4, cursorBrush = SolidColor(NM.burgundy),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send(input) }),
            decorationBox = { inner ->
                Box {
                    if (input.isEmpty()) Text(L("Ask Nutrik…"), style = T.body.color(NM.tertiary), maxLines = 1)
                    inner()
                }
            },
        )
        Box(
            Modifier.graphicsLayer { alpha = if (blank) 0.5f else 1f }
                .pressable(1f, enabled = !blank && !typing) { send(input) }
                .size(40.dp)
                .softShadow(CircleShape, NM.brand.copy(alpha = 0.3f), 6.dp, 3.dp)
                .background(Brush.verticalGradient(listOf(NM.brandLight, NM.brand)), CircleShape),
            contentAlignment = Alignment.Center,
        ) { SfIcon("arrow.up", NM.cream, 19.dp, description = L("Ask Nutrik")) }
    }
}
