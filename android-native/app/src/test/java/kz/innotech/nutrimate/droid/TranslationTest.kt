package kz.innotech.nutrimate.droid

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kz.innotech.nutrimate.droid.l10n.L10n
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.io.File

class TranslationTest {
    @Before fun setUp() = TestEnv.load()

    /** Каждая строка интерфейса L("…") / LK("…") / Lp(n, "…") переведена на русский и казахский. */
    @Test fun everyUiStringHasRussianAndKazakh() {
        val src = File(TestEnv.root, "android-native/app/src/main/java")
        val patterns = listOf(
            Regex("""\bLK?\(\s*"((?:[^"\\]|\\.)*)""""),
            Regex("""\bLp\([^,"]+,\s*"((?:[^"\\]|\\.)*)""""),
        )
        val used = src.walk().filter { it.extension == "kt" }.flatMap { f ->
            val text = f.readText()
            patterns.asSequence().flatMap { p -> p.findAll(text).map { it.groupValues[1] } }
        }.map { it.replace("\\\"", "\"").replace("\\n", "\n").replace("\\'", "'") }
            .filter { '$' !in it && it.isNotBlank() }.toSet()
        val missing = used.filter { it !in L10n.keys }
        assertEquals("нет перевода", emptyList<String>(), missing)
        val table = Json.parseToJsonElement(File(TestEnv.resources, "strings.json").readText()).jsonObject
        val half = used.filter { it !in L10n.androidOverrides }.filter { k ->
            val t = table[k]?.jsonObject
            t == null || listOf("ru", "kk").any { t[it]?.jsonPrimitive?.content.isNullOrBlank() }
        }
        assertEquals("перевод неполный", emptyList<String>(), half)
    }
}
