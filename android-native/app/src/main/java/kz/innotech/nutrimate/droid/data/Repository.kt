package kz.innotech.nutrimate.droid.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** JSON-файл с данными пользователя в filesDir. Переживает обновление APK; битый файл не затирается. */
class Repository(private val file: File) {

    fun load(): AppData {
        if (!file.exists()) return AppData()
        return try {
            decode(file.readText())
        } catch (e: Exception) {
            // Не затираем повреждённый файл — откладываем копию, чтобы данные можно было спасти.
            runCatching { file.copyTo(File(file.parentFile, "${file.nameWithoutExtension}.broken-${System.currentTimeMillis()}.json")) }
            AppData()
        }
    }

    @Synchronized
    fun save(data: AppData) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(encode(data))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }.onFailure { System.err.println("NutriMate save failed: $it") }
    }

    companion object {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
            explicitNulls = false
            isLenient = true
        }

        fun encode(d: AppData): String = json.encodeToString(d)
        fun decode(s: String): AppData = json.decodeFromString(s)
    }
}
