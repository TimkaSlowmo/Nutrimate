package kz.innotech.nutrimate.droid

import android.app.Application
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kz.innotech.nutrimate.droid.data.AppAppearance
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.DemoData
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Repository
import kz.innotech.nutrimate.droid.data.UndoInfo
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.L10n
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.notify.AndroidReminders
import kz.innotech.nutrimate.droid.notify.Reminders
import kz.innotech.nutrimate.droid.ui.AppTab
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.Root
import kz.innotech.nutrimate.droid.ui.ShotRoute
import kz.innotech.nutrimate.droid.ui.onboarding.OnboardingShot
import kz.innotech.nutrimate.droid.ui.profile.ProfileShot
import kz.innotech.nutrimate.droid.ui.theme.Haptics
import kz.innotech.nutrimate.droid.ui.theme.LocalHaptics
import kz.innotech.nutrimate.droid.ui.theme.NM
import java.io.File

class NutriMateApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // База продуктов и переводы — те же файлы, что у iOS
        FoodDB.load(assets.open("foods.json").bufferedReader().use { it.readText() })
        L10n.load(assets.open("strings.json").bufferedReader().use { it.readText() })
    }
}

class AppViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    private var created: AppStore? = null

    /** `shot` — режим скриншотов CI (только debug): демо-данные в отдельном файле, настоящие не трогаются. */
    fun store(shot: Intent?): AppStore = created ?: run {
        val dir = getApplication<Application>().filesDir
        val s = if (shot == null) AppStore(Repository(Reminders.dataFile(getApplication())), viewModelScope).also {
            it.reminders = AndroidReminders(getApplication())
            Reminders.live = it
        }
        else {
            val demo = DemoData.make(
                DemoData.Options(
                    onboarding = shot.getBooleanExtra("onboarding", false), tutorial = shot.getBooleanExtra("tutorial", false),
                    lang = AppLang.entries.firstOrNull { it.code == shot.getStringExtra("lang") } ?: AppLang.EN,
                    dark = shot.getBooleanExtra("dark", false), empty = shot.getBooleanExtra("empty", false),
                    notifyAsk = shot.getBooleanExtra("notifyAsk", false),
                ),
            )
            AppStore(Repository(File(dir, "nutrimate-uishot.json")), viewModelScope, initial = demo, demoMode = true).also { st ->
                val first = st.data.pantry.firstOrNull()
                if (shot.getBooleanExtra("undo", false) && first != null) st.undo = UndoInfo("trash", L("Thrown away: {0}", "${first.emoji} ${N(first.name)}"))
            }
        }
        created = s
        s
    }

    fun save() { created?.saveNow() }

    fun refreshReminders() { created?.refreshReminders() }

    /** Нажатие на уведомление или «Готовить»: убрать его и открыть рецепт. */
    fun openNotification(intent: Intent) {
        val store = created ?: return
        val id = intent.getStringExtra(Reminders.EXTRA_ID) ?: return
        Reminders.dismiss(getApplication(), id)
        intent.getStringExtra(Reminders.EXTRA_RECIPE)?.let { FoodDB.shared.recipeByName[it] }?.let { store.cookRequest = it }
    }

    override fun onCleared() {
        if (Reminders.live === created) Reminders.live = null
    }
}

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val shot = intent.takeIf { BuildConfig.DEBUG && it.getBooleanExtra("uiShot", false) }
        val store = model.store(shot)
        val haptics = Haptics(applicationContext)
        store.feedback = haptics::play
        // после пересоздания и из списка недавних приходит тот же старый intent — второй раз не открываем
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) model.openNotification(intent)
        OnboardingShot.step = shot?.getIntExtra("obStep", 0)?.coerceIn(0, 4) ?: 0
        if (savedInstanceState == null) {
            ProfileShot.push = shot?.getStringExtra("push")
            ProfileShot.scrollBottom = shot?.getBooleanExtra("scrollBottom", false) == true
        }
        val route = ShotRoute(
            tab = AppTab.of(shot?.getStringExtra("tab")) ?: AppTab.HOME, sheet = shot?.getStringExtra("sheet"),
            item = shot?.getStringExtra("item"), place = shot?.getStringExtra("place"),
            serves = shot?.getIntExtra("serves", 0)?.takeIf { it > 0 }, cookPage = shot?.getIntExtra("cookPage", 2) ?: 2,
            cookTimer = shot?.getBooleanExtra("cookTimer", false) == true,
        )
        setContent {
            val system = isSystemInDarkTheme()
            val dark = when (store.data.appearance) { AppAppearance.LIGHT -> false; AppAppearance.DARK -> true; AppAppearance.SYSTEM -> system }
            remember(dark) { NM.dark = dark; dark }
            SideEffect {
                val style = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(style, style)
            }
            val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
                primary = NM.burgundy, onPrimary = NM.cream, background = NM.appBackground, surface = NM.cell,
                onSurface = NM.primary, surfaceContainerHigh = NM.cell, secondaryContainer = NM.sand, onSecondaryContainer = NM.burgundy,
            )
            // размеры как на iPhone: системное увеличение шрифта ограничиваем, чтобы раскладка не ломалась
            val density = LocalDensity.current
            val capped = Density(density.density, density.fontScale.coerceIn(0.85f, 1.3f))
            MaterialTheme(colorScheme = scheme) {
                CompositionLocalProvider(
                    LocalStore provides store, LocalHaptics provides haptics, LocalDensity provides capped,
                    LocalTextSelectionColors provides TextSelectionColors(NM.burgundy, NM.burgundy.copy(alpha = 0.3f)),
                ) { Root(route) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        model.openNotification(intent)
    }

    override fun onStart() {
        super.onStart()
        model.refreshReminders()
    }

    override fun onStop() {
        super.onStop()
        model.refreshReminders() // отложенное перепланирование могло не успеть
        model.save() // гарантированно сохраняем при сворачивании
    }
}
