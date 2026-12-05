package kz.innotech.nutrimate.droid.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.profile.WeekCaloriesChart
import kz.innotech.nutrimate.droid.ui.profile.WeekReportScreen
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.FormRow
import kz.innotech.nutrimate.droid.ui.theme.FormSection
import kz.innotech.nutrimate.droid.ui.theme.LargeTitleScreen
import kz.innotech.nutrimate.droid.ui.theme.LocalSheets
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.SfIcon
import kz.innotech.nutrimate.droid.ui.theme.SwipeAction
import kz.innotech.nutrimate.droid.ui.theme.SwipeRow
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color

/** Дневник калорий за сегодня. */
@Composable
fun DiaryScreen(close: () -> Unit) {
    val store = LocalStore.current
    val sheets = LocalSheets.current
    LargeTitleScreen(
        L("Food diary"), inSheet = true, spacing = 22.dp,
        actions = { BarText(L("Done"), true, close) },
        background = { Box(Modifier.fillMaxWidth().background(NM.appBackground)) },
    ) {
        item(key = "chart") {
            FormSection {
                FormRow { WeekCaloriesChart(Modifier.padding(vertical = 4.dp)) }
                FormRow(divider = false, onClick = { sheets.show { c -> WeekReportScreen(c) } }) {
                    SfIcon("chart.bar", NM.burgundy, 20.dp)
                    Text(L("Open weekly report"), style = T.subheadline.bold().color(NM.burgundy), modifier = Modifier.weight(1f))
                }
            }
        }
        item(key = "total") {
            FormSection {
                FormRow(divider = false) {
                    Text(L("Eaten today"), style = T.body, modifier = Modifier.weight(1f))
                    Text(L("{0} / {1} kcal", store.eatenToday, store.targetCalories), style = T.body.bold().color(NM.burgundy))
                }
            }
        }
        item(key = "log") {
            val log = store.todayLog.reversed()
            FormSection(header = L("Food log")) {
                if (log.isEmpty()) FormRow(divider = false) {
                    Text(L("Nothing yet. Eat something from your fridge or long-press a product under \"Add\"."), style = T.body.color(NM.secondary))
                }
                log.forEachIndexed { i, e ->
                    androidx.compose.runtime.key(e.id) {
                        SwipeRow(trailing = listOf(SwipeAction(L("Delete"), "trash", NM.red) { store.removeLog(e.id) })) {
                            Box(Modifier.background(NM.cell)) {
                                FormRow(divider = i != log.lastIndex) {
                                    Text(e.emoji, style = T.body)
                                    Text(e.name, style = T.body, modifier = Modifier.weight(1f))
                                    Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                                        Text(L("{0} kcal", e.kcal), style = T.body.color(NM.secondary))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
