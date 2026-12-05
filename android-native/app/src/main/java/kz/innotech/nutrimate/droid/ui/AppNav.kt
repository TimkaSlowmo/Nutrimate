package kz.innotech.nutrimate.droid.ui

import androidx.compose.runtime.staticCompositionLocalOf
import kz.innotech.nutrimate.droid.data.AppStore
import kz.innotech.nutrimate.droid.l10n.L

enum class AppTab(val route: String, private val key: String, val icon: String) {
    HOME("home", "Home", "house.fill"),
    FRIDGE("fridge", "Fridge", "refrigerator.fill"),
    SEARCH("search", "Add", "plus"),
    RECIPES("recipes", "Recipes", "fork.knife"),
    PROFILE("profile", "Profile", "person.crop.circle.fill");

    val title: String get() = L(key)

    companion object {
        fun of(route: String?) = entries.firstOrNull { it.route == route }
    }
}

val LocalStore = staticCompositionLocalOf<AppStore> { error("no store") }

/** Переходы, доступные любому экрану. */
interface AppNav {
    fun tab(t: AppTab)
    /** Открыть рецепт «вглубь» (push, как NavigationLink). */
    fun openRecipe(name: String, serves: Int? = null)
}

val LocalNav = staticCompositionLocalOf<AppNav> { error("no nav") }
