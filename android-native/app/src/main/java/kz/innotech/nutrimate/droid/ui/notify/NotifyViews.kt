package kz.innotech.nutrimate.droid.ui.notify

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import kz.innotech.nutrimate.droid.data.NotifySettings
import kz.innotech.nutrimate.droid.data.SmartNotify
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.profile.InlineScreen
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.FormRow
import kz.innotech.nutrimate.droid.ui.theme.FormSection
import kz.innotech.nutrimate.droid.ui.theme.GlassCard
import kz.innotech.nutrimate.droid.ui.theme.IosSwitch
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SoftButton
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kz.innotech.nutrimate.droid.ui.theme.rounded
import kz.innotech.nutrimate.droid.ui.theme.semibold
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Включить (спросив разрешение POST_NOTIFICATIONS) или выключить уведомления. */
@Composable
fun rememberNotificationSwitch(): (Boolean) -> Unit {
    val store = LocalStore.current
    val context = LocalContext.current
    fun systemAllows() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        store.answerNotifications(granted && systemAllows())
    }
    return { on ->
        when {
            !on -> store.turnNotificationsOff()
            store.demoMode -> store.answerNotifications(true)
            Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> store.answerNotifications(systemAllows())
        }
    }
}

/** Настройки умных уведомлений: что присылать, во сколько еда, тихие часы. */
@Composable
internal fun NotifySettingsView(onBack: () -> Unit) {
    val store = LocalStore.current
    val setNotifications = rememberNotificationSwitch()
    val data = store.data
    val s = data.notify
    val preview = remember(data) { SmartNotify.plan(data.copy(notifySkipDay = "")).take(4) }
    fun change(block: (NotifySettings) -> NotifySettings) = store.update { it.copy(notify = block(it.notify)) }

    InlineScreen(L("Notifications"), onBack, background = { Box(Modifier.fillMaxSize().background(NM.appBackground)) }, spacing = 28.dp) {
        item(key = "main") {
            FormSection(
                Modifier.padding(top = 18.dp),
                footer = L("Each one names a dish you can cook right now. At most 3 a day, nothing at night, silence when there is nothing useful to say."),
            ) {
                FormRow(divider = false) {
                    Text(L("Smart notifications"), style = T.headline, modifier = Modifier.weight(1f))
                    IosSwitch(data.notifications, onChange = setNotifications)
                }
            }
        }
        if (data.notifications || store.demoMode) {
            item(key = "what") {
                FormSection(header = L("What to send")) {
                    KindToggle(L("Food about to expire"), L("The evening before and in the morning"), s.expiring) { v -> change { it.copy(expiring = v) } }
                    KindToggle(L("Meal ideas"), L("Breakfast, lunch and dinner from what you have"), s.meals) { v -> change { it.copy(meals = v) } }
                    KindToggle(L("Time to restock"), L("Things you usually buy that ran out"), s.shopping) { v -> change { it.copy(shopping = v) } }
                    KindToggle(L("Weekly result"), L("Sunday: how much food and money you saved"), s.weekly, divider = false) { v -> change { it.copy(weekly = v) } }
                }
            }
            item(key = "meals") {
                FormSection(
                    header = L("Meal times"),
                    footer = if (s.mealsCustom) L("Your own times.") else L("Until you change them, Nutrik adjusts to when you usually eat."),
                ) {
                    TimeRow(L("Breakfast"), s.breakfast) { m -> change { it.copy(breakfast = m, mealsCustom = true) } }
                    TimeRow(L("Lunch"), s.lunch) { m -> change { it.copy(lunch = m, mealsCustom = true) } }
                    TimeRow(L("Dinner"), s.dinner, divider = s.mealsCustom) { m -> change { it.copy(dinner = m, mealsCustom = true) } }
                    if (s.mealsCustom) {
                        FormRow(divider = false, onClick = { change { it.copy(mealsCustom = false) } }) {
                            Text(L("Follow my habits again"), style = T.body.color(NM.burgundy), modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item(key = "quiet") {
                FormSection(header = L("Quiet hours")) {
                    TimeRow(L("From"), s.quietFrom) { m -> change { it.copy(quietFrom = m) } }
                    TimeRow(L("Until"), s.quietTo, divider = false) { m -> change { it.copy(quietTo = m) } }
                }
            }
            item(key = "coming") {
                FormSection(header = L("Coming up")) {
                    if (preview.isEmpty()) {
                        FormRow(divider = false) { Text(L("Nothing planned — add products and Nutrik will suggest dishes."), style = T.body.color(NM.secondary)) }
                    }
                    preview.forEachIndexed { i, n ->
                        FormRow(divider = i != preview.lastIndex) {
                            Column(Modifier.weight(1f).padding(vertical = 2.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(weekdayTime(n.fire), style = T.caption.semibold().color(NM.secondary))
                                Text(n.title, style = T.subheadline.semibold().color(NM.burgundy))
                                Text(n.body, style = T.caption.color(NM.secondary))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun weekdayTime(t: Long): String {
    val locale = AppLang.current.locale
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEjm"), locale).format(Instant.ofEpochMilli(t).atZone(ZoneId.systemDefault()))
}

@Composable
private fun KindToggle(title: String, subtitle: String, checked: Boolean, divider: Boolean = true, onChange: (Boolean) -> Unit) {
    FormRow(divider = divider) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = T.body)
            Text(subtitle, style = T.caption.color(NM.secondary))
        }
        IosSwitch(checked, onChange = onChange)
    }
}

/** DatePicker(.hourAndMinute) в компактном виде: подпись и капсула со временем, по нажатию — часы. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeRow(label: String, minute: Int, divider: Boolean = true, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val locale = AppLang.current.locale
    val pattern = DateFormat.getBestDateTimePattern(locale, "jm")
    val text = LocalTime.of(minute / 60 % 24, minute % 60).format(DateTimeFormatter.ofPattern(pattern, locale))
    FormRow(divider = divider) {
        Text(label, style = T.body, modifier = Modifier.weight(1f))
        val track = if (NM.dark) Color(0x3D767680) else Color(0x1F767680)
        Box(Modifier.pressable(1f) { open = true }.background(track, rounded(7.dp)).padding(horizontal = 11.dp, vertical = 5.dp)) {
            Text(text, style = T.body, maxLines = 1)
        }
    }
    if (open) {
        val state = rememberTimePickerState(initialHour = minute / 60 % 24, initialMinute = minute % 60, is24Hour = 'a' !in pattern)
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier.padding(16.dp).clip(rounded(24.dp)).background(NM.appBackground).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(label, style = T.headline.color(NM.burgundy), modifier = Modifier.padding(bottom = 8.dp))
                TimePicker(state)
                Row(Modifier.fillMaxWidth(0.9f), verticalAlignment = Alignment.CenterVertically) {
                    BarText(L("Cancel")) { open = false }
                    Spacer(Modifier.weight(1f))
                    BarText(L("Done"), true) {
                        onChange(state.hour * 60 + state.minute)
                        open = false
                    }
                }
            }
        }
    }
}

/** Спокойное предложение включить уведомления — после первого добавленного продукта, а не на старте. */
@Composable
fun NotifyAskCard(modifier: Modifier = Modifier) {
    val store = LocalStore.current
    val setNotifications = rememberNotificationSwitch()
    GlassCard(modifier, spacing = 10.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SfIcon("bell.badge.fill", NM.burgundy, 26.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(L("Remind you before food spoils?"), style = T.headline.color(NM.burgundy))
                Text(L("I'll send a dish you can cook from what's at home. Up to 3 a day, never at night."), style = T.subheadline.color(NM.secondary))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(L("Turn on"), Modifier.weight(1f)) { setNotifications(true) }
            SoftButton(L("Not now")) { store.update { it.copy(notifyAsked = true) } }
        }
    }
}
