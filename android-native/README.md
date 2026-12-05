# NutriMate Pro — нативный Android

Копия iOS-версии (`ios/NutriMate`) на Kotlin + Jetpack Compose: те же экраны, тексты (en/ru/kk), цвета, Нутрик и анимации.

## Установка на телефон (Android 8.0 и новее)

1. Скачай на телефоне: https://github.com/TimkaSlowmo/Nutrimate/releases/latest/download/NutriMate-android-native.apk
2. Открой файл. Телефон попросит разрешить установку из этого источника — разреши (Настройки → «Неизвестные приложения»).
3. Нажми «Установить». Обновления ставятся поверх, данные сохраняются.

Приложение называется `kz.innotech.nutrimate.app.native` и живёт рядом с Flutter-версией, не заменяя её.

## Подпись

Каждая сборка подписана постоянным **отладочным** ключом `android-native/debug.keystore` (пароль `android`, алиас
`androiddebugkey`). Это стандартные отладочные пароли, **не секрет**: ключ лежит в открытом репозитории, и кто угодно может
подписать им свой APK. Ставь APK только из релизов этого репозитория. Для учебного проекта этого достаточно.

Переход на секретный ключ, когда понадобится:
1. Создай ключ на своём компьютере: `keytool -genkeypair -v -keystore nutrimate.jks -keyalg RSA -keysize 2048 -validity 10000 -alias nutrimate`.
2. В GitHub → Settings → Secrets and variables → Actions добавь `ANDROID_KEYSTORE_BASE64` (`base64 -i nutrimate.jks`) и `ANDROID_KEYSTORE_PASSWORD`. Файл и пароль сохрани у себя.
3. Напиши агенту «переведи подпись на секретный ключ» — он подключит секреты в сборке.

Важно: при смене ключа приложение придётся один раз удалить и поставить заново, **данные при этом сотрутся**. Лучше менять ключ раньше, пока данных мало.

## Сборка

Только в GitHub Actions (`.github/workflows/android-native.yml`): иконки из `assets/icons` → юнит-тесты → APK → эмулятор
(API 34, снимки тех же экранов, что у iOS, проверка падений, запуск релизного APK) → ветка
[`android-screens`](https://github.com/TimkaSlowmo/Nutrimate/tree/android-screens) → релизы `latest` и `android-native-latest`.

Тексты интерфейса и база продуктов берутся при сборке из `ios/NutriMate/Resources` (`strings.json`, `foods.json`), поэтому
совпадают с iOS. В `res/values*/strings.xml` — только название приложения; замены для слов про iPhone — в `l10n/L10n.kt`.

## Как сообщить об ошибке

Напиши в `android-native/BUILD_ERRORS.md`: что делал → что увидел → как должно быть. Агент читает этот файл первым.
