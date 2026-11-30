#!/usr/bin/env bash
# Проверка релизного APK на эмуляторе (CI, .github/workflows/apps.yml): установить, запустить, убедиться, что живо
# и не падает, снять скриншоты экранов. Экран для скриншота выбирается свойством debug.nutrimate.shot
# (его может выставить только adb; MainActivity превращает его в маршрут /shot/<экран> — демо-данные, ничего не сохраняется).
#   bash tool/ci/android_smoke.sh NutriMate-android.apk shots/android
set -u
APK=${1:-NutriMate-android.apk}
OUT=${2:-shots/android}
PKG=kz.innotech.nutrimate.app
ACT=$PKG/kz.innotech.nutrimate.MainActivity
LOG=logs
mkdir -p "$OUT" "$LOG"
A() { timeout 90 adb "$@"; }  # ни одна команда adb не может повесить проверку

A wait-for-device
A shell settings put global window_animation_scale 0 || true
A shell settings put global transition_animation_scale 0 || true
A shell settings put global animator_duration_scale 0 || true
# эмулятор без GPU после загрузки ещё долго «дожимает» системные приложения — даём ему успокоиться
sleep 60
A shell input keyevent KEYCODE_HOME || true
A install -r -g "$APK" || { echo "::error::adb install failed"; exit 1; }
A shell dumpsys package $PKG | grep -E "versionName|versionCode" | head -2
A logcat -c || true

# живой лог в файл: если эмулятор упадёт, последние строки покажут, что было перед этим
(adb logcat -v time > "$LOG/live.txt" 2>&1 &)
FAIL=0
STARTED=0   # сколько раз приложение подтверждённо запустилось и осталось живым
alive() { A shell pidof $PKG >/dev/null; }
online() { timeout 10 adb get-state >/dev/null 2>&1; }
CRASH="Process: $PKG|Fatal signal.*$PKG|ANR in $PKG"
# Эмулятор без GPU иногда падает сам (программная отрисовка). Это не ошибка приложения: если оно уже
# запускалось и в логе нет его падения — проверка пройдена (с предупреждением), иначе — провал.
emulator_died() {
  echo "::warning::emulator went offline during $1 — last log lines:"
  grep -vE " [VD]/" "$LOG/live.txt" | tail -40
  if grep -E "$CRASH" "$LOG/live.txt" >/dev/null; then echo "::error::NutriMate crashed"; exit 1; fi
  if [ "$STARTED" -ge 1 ]; then echo "App started $STARTED time(s), no crash in log — passing (remaining screenshots skipped)"; exit $FAIL; fi
  echo "::error::emulator died before the app could be verified"; exit 1
}
shot() { # имя, экран (пусто — обычный запуск), ожидание
  local name=$1 what=$2 wait=${3:-12}
  A shell am force-stop $PKG
  A shell setprop debug.nutrimate.shot "${what:-none}"
  A shell am start -n "$ACT" >/dev/null
  sleep "$wait"
  if alive; then
    STARTED=$((STARTED + 1))
  elif online; then
    echo "::error::NutriMate is not running after start ($name) — crash?"
    FAIL=1
  else
    emulator_died "$name"
  fi
  timeout 40 adb exec-out screencap -p > "$OUT/$name.png"
  local size
  size=$(stat -c %s "$OUT/$name.png")
  if [ "$size" -le 1000 ]; then
    # screencap внутри Android не всегда может прочитать кадр (эмулятор без GPU) — снимаем экран со стороны эмулятора
    echo "screencap: $(timeout 40 adb shell screencap -p /sdcard/s.png 2>&1 | head -3) rc=$?"
    timeout 40 adb emu screenrecord screenshot "$PWD/$OUT/$name.png" >/dev/null 2>&1 || true
    size=$(stat -c %s "$OUT/$name.png" 2>/dev/null || echo 0)
  fi
  [ "$size" -gt 1000 ] || { echo "::warning::empty screenshot $name"; rm -f "$OUT/$name.png"; }
  echo "📸 $name ($size bytes) $(date -u +%T)"
  A shell am force-stop $PKG  # программная отрисовка грузит эмулятор — не держим приложение открытым зря
  sleep 4
  online || emulator_died "$name"
}

shot 00-onboarding "" 20
shot 01-home home
shot 02-fridge fridge
shot 03-search search
shot 04-recipes recipes
shot 05-photo-review photoresult
shot 06-photo photosheet
shot 07-fridge-ru fridge-ru
shot 08-photo-review-kk photoresult-kk
A shell setprop debug.nutrimate.shot none || true

# обычный запуск снова (без демо) и живо ли спустя время (анимации Нутрика, таймеры)
A shell am force-stop $PKG
A shell am start -n "$ACT" >/dev/null
sleep 15
alive || { online || emulator_died idle; echo "::error::NutriMate died while idle"; FAIL=1; }

A logcat -d > "$LOG/logcat.txt" || true
if grep -E "$CRASH" "$LOG/logcat.txt" "$LOG/live.txt" >/dev/null; then
  echo "::error::Crash in logcat:"
  grep -h -E -B 2 -A 20 "$CRASH" "$LOG/logcat.txt" "$LOG/live.txt" | head -80
  FAIL=1
fi
grep -E "E/flutter" "$LOG/logcat.txt" | head -40 || true
echo "── render diagnostics ──"
grep -iE "screencap|impeller|vulkan|egl|SurfaceFlinger.*(err|fail|timeout)" "$LOG/logcat.txt" | grep -v "^--" | tail -30 || true
echo "FAIL=$FAIL"
exit $FAIL
