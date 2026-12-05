package kz.innotech.nutrimate.droid

import kz.innotech.nutrimate.droid.data.FoodDB
import kz.innotech.nutrimate.droid.l10n.AppLang
import kz.innotech.nutrimate.droid.l10n.L10n
import java.io.File

/** Те же файлы, что попадают в APK: база продуктов и переводы из ios/NutriMate/Resources. */
object TestEnv {
    val root = File(System.getProperty("repoRoot") ?: "../..")
    val resources = File(root, "ios/NutriMate/Resources")

    fun load() {
        FoodDB.load(File(resources, "foods.json").readText())
        L10n.load(File(resources, "strings.json").readText())
        AppLang.current = AppLang.EN
    }
}
