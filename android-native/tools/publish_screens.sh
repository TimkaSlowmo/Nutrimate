#!/usr/bin/env bash
# CI: положить снимки в ветку android-screens (перезаписывается каждый раз).
#   bash android-native/tools/publish_screens.sh <папка> ; нужны GH_TOKEN, GITHUB_REPOSITORY, GITHUB_SHA
set -eu
cd "${1:?папка со снимками}"
{
  echo "# NutriMate Android (нативный) — снимки эмулятора"
  echo
  echo "Сборка ${GITHUB_SHA::7}, $(date -u '+%Y-%m-%d %H:%M UTC'). Эмулятор API 34, экран 440×956 dp (как iPhone 16 Pro Max), демо-данные. Имена — те же, что в ветке ios-screens."
  if [ -f home.mp4 ]; then echo; echo "Видео: [home.mp4](home.mp4)"; fi
  if [ -s logs/crash.txt ]; then echo; echo "⚠️ Было падение — см. [logs/crash.txt](logs/crash.txt)"; fi
  echo
  for f in *.png; do [ -e "$f" ] || continue; echo "### ${f%.png}"; echo "<img src=\"$f\" width=\"300\">"; echo; done
} > README.md
git init -q -b android-screens
git config user.name "github-actions"
git config user.email "github-actions@users.noreply.github.com"
git add -A
git commit -qm "android screens for ${GITHUB_SHA::7}"
git push -qf "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git" android-screens
