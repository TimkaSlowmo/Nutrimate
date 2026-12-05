package kz.innotech.nutrimate.droid.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kz.innotech.nutrimate.droid.data.Food
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.Haptic
import kz.innotech.nutrimate.droid.data.PackInfo
import kz.innotech.nutrimate.droid.data.StorageKind
import kz.innotech.nutrimate.droid.l10n.L
import kz.innotech.nutrimate.droid.l10n.Lp
import kz.innotech.nutrimate.droid.l10n.N
import kz.innotech.nutrimate.droid.ui.LocalStore
import kz.innotech.nutrimate.droid.ui.theme.BarText
import kz.innotech.nutrimate.droid.ui.theme.Chip
import kz.innotech.nutrimate.droid.ui.theme.EmojiBadge
import kz.innotech.nutrimate.droid.ui.theme.FormRow
import kz.innotech.nutrimate.droid.ui.theme.FormSection
import kz.innotech.nutrimate.droid.ui.theme.NM
import kz.innotech.nutrimate.droid.ui.theme.PrimaryButton
import kz.innotech.nutrimate.droid.ui.theme.Segmented
import kz.innotech.nutrimate.droid.ui.theme.SheetScaffold
import kz.innotech.nutrimate.droid.ui.theme.Stepper
import kz.innotech.nutrimate.droid.ui.theme.StepperButtons
import kz.innotech.nutrimate.droid.ui.theme.T
import kz.innotech.nutrimate.droid.ui.theme.bold
import kz.innotech.nutrimate.droid.ui.theme.color
import kz.innotech.nutrimate.droid.ui.theme.pressable
import kotlin.math.max

/** Записать съеденное в дневник без добавления в холодильник. */
@Composable
fun LogFoodSheet(food: Food, close: () -> Unit) {
    val store = LocalStore.current
    var grams by remember { mutableIntStateOf(100) }
    Column(
        Modifier.fillMaxSize().padding(16.dp).padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EmojiBadge(food.emoji, food.name, 80.dp)
        Text(N(food.name), style = T.title2.bold().color(NM.burgundy))
        Stepper(L("{0} g · {1} kcal", grams, food.kcal * grams / 100), grams, 10..2000, 10, Modifier.padding(horizontal = 16.dp)) { grams = it }
        PrimaryButton(L("Log as eaten"), Modifier.padding(horizontal = 16.dp)) { close(); store.logFood(food, grams) }
    }
}

/** Добавление с настройками: место хранения, срок, количество. */
@Composable
fun AddFoodSheet(food: Food, close: () -> Unit) {
    val store = LocalStore.current
    val start = remember { store.habits.usualStorage(food.name) ?: FoodDB.defaultStorage(food) }
    var storage by remember { mutableStateOf(start) }
    var days by remember { mutableIntStateOf(if (start == StorageKind.FREEZER && FoodDB.canFreeze(food)) max(food.shelf, 90) else food.shelf) }
    var count by remember { mutableIntStateOf(store.habits.usualQty(food.name) ?: 1) }
    val info = PackInfo.of(food)

    SheetScaffold(L("Add product"), leading = { BarText(L("Cancel"), onClick = close) }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            FormSection {
                FormRow(divider = false) {
                    EmojiBadge(food.emoji, food.name, 64.dp)
                    Column(Modifier.padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(N(food.name), style = T.title3.bold().color(NM.burgundy))
                        Text(L("{0} · {1} kcal / 100 g", N(food.category), food.kcal), style = T.caption.color(NM.secondary))
                    }
                }
            }
            FormSection(header = L("Where and how long")) {
                FormRow {
                    Segmented(StorageKind.entries.map { it to "${it.emoji} ${L(it.key)}" }, storage) { s ->
                        storage = s
                        if (s == StorageKind.FREEZER && FoodDB.canFreeze(food)) days = max(days, 90)
                        else if (s != StorageKind.FREEZER && days == 90) days = food.shelf
                    }
                }
                FormRow(divider = false) { Stepper(L("Keeps for {0}", Lp(days, "day|days")), days, 1..730) { days = it } }
            }
            FormSection(header = L("How much")) {
                FormRow {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(info.countText(count), style = T.title2.bold().color(NM.burgundy))
                        Text(L("1 = {0} · total {1}", info.sizeText(), info.sizeText(info.size * count)), style = T.caption.color(NM.secondary))
                    }
                    StepperButtons(count, 1..99) { count = it }
                }
                FormRow(divider = false) {
                    for (n in listOf(1, 2, 5, 10)) Chip("$n", count == n, Modifier.weight(1f).pressable(0.94f, Haptic.SELECTION) { count = n })
                }
            }
            FormSection {
                FormRow(onClick = { close(); store.add(food, days = days, storage = storage, count = count) }) {
                    Text(
                        if (storage == StorageKind.FRIDGE) L("Add to fridge") else if (storage == StorageKind.FREEZER) L("Add to freezer") else L("Add to pantry"),
                        style = T.body.bold().color(NM.burgundy), modifier = Modifier.fillMaxWidth(),
                    )
                }
                FormRow(divider = false, onClick = { close(); store.addShopping(listOf(food.name)) }) {
                    Text(L("Add to shopping list"), style = T.body.color(NM.burgundy), modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
