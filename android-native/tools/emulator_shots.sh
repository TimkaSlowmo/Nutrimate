#!/usr/bin/env bash
# CI: установить APK на эмулятор, снять те же экраны, что iOS (ios-screens.yml), проверить, что нет падений и ANR.
#   bash android-native/tools/emulator_shots.sh <debug.apk> <release.apk> <папка для снимков>
set -u
DEBUG_APK=${1:?debug apk}
RELEASE_APK=${2:?release apk}
OUT=${3:?папка для снимков}
PKG=kz.innotech.nutrimate.app.native
ACT=$PKG/kz.innotech.nutrimate.droid.MainActivity
LOG=$OUT/logs
RAW=$(mktemp -d)   # полные логи — вне папки, которая уходит в ветку
mkdir -p "$OUT" "$LOG"
A() { timeout 120 adb "$@"; }
FAIL=0

A wait-for-device
# системные окна «Pixel Launcher isn't responding» на медленном эмуляторе закрывают снимки; ANR нашего приложения ловим по logcat ниже
A shell settings put global hide_error_dialogs 1 || true
# экран как у iPhone 16 Pro Max: 440×956 dp (пиксели вдвое меньше трёхкратных — программной отрисовке легче)
A shell wm size 880x1912
A shell wm density 320
A shell settings put system font_scale 1.0 || true
A shell settings put secure immersive_mode_confirmations confirmed || true
A shell cmd overlay enable com.android.internal.systemui.navbar.gestural || true
# «чистая» строка состояния
A shell settings put global sysui_demo_allowed 1 || true
demo() { A shell am broadcast -a com.android.systemui.demo -e command "$@" >/dev/null 2>&1 || true; }
sleep 45
demo enter
demo clock -e hhmm 0941
demo battery -e level 100 -e plugged false
demo network -e wifi show -e level 4
demo notifications -e visible false

A install -r -g "$DEBUG_APK" || { echo "::error::adb install failed"; exit 1; }
A logcat -c || true
(adb logcat -v time > "$RAW/live.txt" 2>&1 &)

alive() { A shell pidof "$PKG" >/dev/null; }
shot() { # имя, ожидание, extras для am start
  local name=$1 wait=$2
  shift 2
  A shell am force-stop $PKG
  A shell am start -W -n "$ACT" --ez uiShot true "$@" >/dev/null
  sleep "$wait"
  A shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
  if ! alive; then echo "::error::приложение не живо на экране $name"; FAIL=1; fi
  timeout 60 adb exec-out screencap -p > "$RAW/shot.png"
  if [ "$(stat -c %s "$RAW/shot.png")" -gt 1000 ]; then cp "$RAW/shot.png" "$OUT/$name.png"
  else echo "::warning::пустой снимок $name"; fi
  echo "📸 $name $(date -u +%T)"
}

# прогрев: первый запуск на программной отрисовке медленный, снимок не сохраняем
A shell am start -W -n "$ACT" --ez uiShot true >/dev/null
sleep 25

shot 00-onboarding 8 --ez onboarding true
shot 01-home 7 --es tab home
shot 02-fridge 6 --es tab fridge
shot 03-search 6 --es tab search
shot 04-recipes 7 --es tab recipes
shot 05-profile 6 --es tab profile
shot 06-body 7 --es sheet body
shot 07-chat 7 --es sheet chat
shot 08-eco 7 --es sheet eco
shot 09-diary 7 --es sheet diary
shot 10-shopping 7 --es sheet shopping
shot 11-tutorial 8 --ez tutorial true
shot 12-week 7 --es sheet week
shot 13-onboarding-goal 7 --ez onboarding true --ei obStep 4
shot 14-profile-bottom 7 --es tab profile --ez scrollBottom true
shot 15-edit-profile 7 --es tab profile --es push edit
shot 16-medals 7 --es tab profile --es push medals
shot 17-onboarding-hello 7 --ez onboarding true --ei obStep 1
shot 18-recipe 7 --es sheet recipe
shot 19-week-share 7 --es sheet weekcard
shot 20-undo 6 --es tab fridge --ez undo true
shot 21-cook 7 --es sheet cook --ez cookTimer true
shot 22-cook-prep 7 --es sheet cook --ei cookPage 0
shot 23-recipe-serves 7 --es sheet recipe --ei serves 3
shot 24-cook-leftovers 8 --es sheet cook --ei cookPage 99 --ei serves 4
shot 25-item-open 7 --es sheet item --es item Kefir
shot 26-plan 7 --es sheet plan
shot 27-quickadd 10 --es sheet quickadd
shot 29-quests 7 --es sheet quests
shot 32-notify 7 --es tab profile --es push notify
shot 33-memory 7 --es tab profile --es push memory
shot 34-notify-ask 7 --es tab home --ez notifyAsk true
shot 35-item-packs 7 --es sheet item --es item Rice --es place pantry
shot 36-add-food 7 --es sheet addfood
shot 37-nutrik 7 --es tab home --ez empty true
for LG in ru kk; do
  shot $LG-01-home 7 --es tab home --es lang $LG
  shot $LG-02-fridge 6 --es tab fridge --es lang $LG
  shot $LG-03-search 6 --es tab search --es lang $LG
  shot $LG-05-profile 6 --es tab profile --es lang $LG
  shot $LG-32-notify 7 --es tab profile --es push notify --es lang $LG
  shot $LG-33-memory 7 --es tab profile --es push memory --es lang $LG
  shot $LG-34-notify-ask 7 --es tab fridge --ez notifyAsk true --es lang $LG
  shot $LG-35-item-packs 7 --es sheet item --es item Rice --es place pantry --es lang $LG
  shot $LG-36-add-food 7 --es sheet addfood --es lang $LG
done
shot ru-04-recipes 7 --es tab recipes --es lang ru
shot ru-11-tutorial 8 --ez tutorial true --es lang ru
shot ru-27-quickadd 10 --es sheet quickadd --es lang ru
shot dark-01-home 7 --es tab home --ez dark true
shot dark-02-fridge 6 --es tab fridge --ez dark true
shot dark-03-search 6 --es tab search --ez dark true
shot dark-32-notify 7 --es tab profile --es push notify --ez dark true
shot dark-35-item-packs 7 --es sheet item --es item Rice --es place pantry --ez dark true

# короткое видео: Home и переключение вкладок (как home.mp4 у iOS)
A shell am force-stop $PKG
(timeout 40 adb shell screenrecord --time-limit 16 --bit-rate 4000000 /sdcard/home.mp4 &)
sleep 1
A shell am start -n "$ACT" --ez uiShot true --es tab home >/dev/null
sleep 6
for X in 275 605 110; do A shell input tap "$X" 1786; sleep 2; done
sleep 5
A pull /sdcard/home.mp4 "$OUT/home.mp4" || echo "::warning::видео не снято"

# Релизный APK (с R8) — тот, что скачивают люди: чистая установка, обычный запуск без демо, жив спустя время
A uninstall $PKG >/dev/null || true
A install -g "$RELEASE_APK" || { echo "::error::release install failed"; FAIL=1; }
A shell am start -W -n "$ACT" >/dev/null
sleep 20
if alive; then echo "release запущен ✅"; else echo "::error::релизный APK не запустился"; FAIL=1; fi
timeout 60 adb exec-out screencap -p > "$OUT/release-first-start.png"
# повторный запуск читает сохранённый файл
A shell am force-stop $PKG
A shell am start -W -n "$ACT" >/dev/null
sleep 8
alive || { echo "::error::повторный запуск релиза упал"; FAIL=1; }

A logcat -d > "$RAW/logcat.txt" || true
CRASH="Process: $PKG|ANR in $PKG|Fatal signal.*nutrimate"
if grep -hE "$CRASH" "$RAW/logcat.txt" "$RAW/live.txt" >/dev/null; then
  echo "::error::падение или ANR в logcat"
  grep -h -B 4 -A 40 -E "FATAL EXCEPTION|$CRASH" "$RAW/live.txt" | head -150 | tee "$LOG/crash.txt"
  FAIL=1
fi
# в ветку кладём только короткую выжимку, без полного лога
grep -hE "FATAL|AndroidRuntime|ANR in|Choreographer.*Skipped" "$RAW/live.txt" | head -300 > "$LOG/summary.txt" || true
echo "FAIL=$FAIL"
exit $FAIL
