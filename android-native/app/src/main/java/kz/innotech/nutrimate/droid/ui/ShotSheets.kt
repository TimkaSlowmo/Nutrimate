package kz.innotech.nutrimate.droid.ui

import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.data.QuickAdd
import kz.innotech.nutrimate.droid.ui.nutrik.ChatScreen
import kz.innotech.nutrimate.droid.ui.profile.BodyScreen
import kz.innotech.nutrimate.droid.ui.profile.ChallengesScreen
import kz.innotech.nutrimate.droid.ui.profile.EcoImpactScreen
import kz.innotech.nutrimate.droid.ui.profile.WeekReportScreen
import kz.innotech.nutrimate.droid.ui.profile.WeekShareScreen
import kz.innotech.nutrimate.droid.ui.recipes.CookModeScreen
import kz.innotech.nutrimate.droid.ui.recipes.PlanScreen
import kz.innotech.nutrimate.droid.ui.recipes.RecipeDetailScreen
import kz.innotech.nutrimate.droid.ui.screens.AddFoodSheet
import kz.innotech.nutrimate.droid.ui.screens.DiaryScreen
import kz.innotech.nutrimate.droid.ui.screens.ItemSheet
import kz.innotech.nutrimate.droid.ui.screens.ListAddSheet
import kz.innotech.nutrimate.droid.ui.shopping.ShoppingScreen
import kz.innotech.nutrimate.droid.ui.theme.Detent
import kz.innotech.nutrimate.droid.ui.theme.SheetController

/** Листы режима скриншотов CI — те же имена, что `-sheet` у iOS (RootView.swift). */
object ShotSheets {
    fun open(shot: ShotRoute, store: AppStore, sheets: SheetController) {
        val db = FoodDB.shared
        fun recipe(name: String) = db.recipeByName[name] ?: db.recipes.first()
        when (shot.sheet) {
            "chat" -> sheets.show { c -> ChatScreen(c) }
            "body" -> sheets.show { c -> BodyScreen(c) }
            "eco" -> sheets.show { c -> EcoImpactScreen(c) }
            "shopping" -> sheets.show { c -> ShoppingScreen(c) }
            "week" -> sheets.show { c -> WeekReportScreen(c) }
            "weekcard" -> sheets.show { c -> WeekShareScreen(c) }
            "plan" -> sheets.show { c -> PlanScreen(c) }
            "quests" -> sheets.show { c -> ChallengesScreen(c) }
            "quickadd" -> sheets.show { c -> ListAddSheet(c, initialText = QuickAdd.demoList()) }
            "diary" -> sheets.show { c -> DiaryScreen(c) }
            "item" -> sheets.show(Detent.Large) { c -> ItemSheet("${shot.item ?: "Milk"}|${shot.place ?: "fridge"}", c) }
            "addfood" -> db.byName["Eggs"]?.let { f -> sheets.show { c -> AddFoodSheet(f, c) } }
            "cook" -> {
                val r = recipe("Savory Bread Strata")
                sheets.show { c ->
                    CookModeScreen(r.scaled(shot.serves ?: r.servings), startPage = shot.cookPage, demoTimer = shot.cookTimer, inSheet = true, close = c)
                }
            }
            "recipe" -> sheets.show { c -> RecipeDetailScreen(recipe("Classic Omelette").name, shot.serves, onBack = c, inSheet = true) }
        }
    }
}
