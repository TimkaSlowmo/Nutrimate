# kotlinx.serialization приносит свои правила; сохраняем имена enum для старых сохранений
-keepclassmembers enum kz.innotech.nutrimate.droid.** { *; }
# WorkManager хранит имена воркеров в своей базе и создаёт их по имени — не переименовывать и не удалять
-keep class kz.innotech.nutrimate.droid.** extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }
