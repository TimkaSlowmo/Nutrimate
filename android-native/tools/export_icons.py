#!/usr/bin/env python3
"""Рисованные иконки продуктов (те же, что у iOS) → app/src/main/res/drawable-nodpi/fi_<icon>.webp.
Какой продукт какую иконку получает — поле "icon" в ios/NutriMate/Resources/foods.json.
Источник: assets/icons/<icon>.svg (рендер cairosvg), иначе старые PNG assets/icons/p/<icon>.png.
Нужно: pip install cairosvg pillow.  Запуск из любой папки: python3 android-native/tools/export_icons.py
Ключ --missing пишет список продуктов без своей иконки (для android-native/REQUESTS.md)."""
import io, json, os, sys
from concurrent.futures import ProcessPoolExecutor
from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."))
OUT = os.path.join(ROOT, "android-native/app/src/main/res/drawable-nodpi")
SIZE = 180


def main():
    foods = json.load(open(os.path.join(ROOT, "ios/NutriMate/Resources/foods.json"), encoding="utf-8"))["foods"]
    if "--missing" in sys.argv:
        for f in foods:
            if not f.get("icon"):
                print(f["name"])
        return
    os.makedirs(OUT, exist_ok=True)
    slugs = sorted({f["icon"] for f in foods if f.get("icon")})
    with ProcessPoolExecutor() as pool:
        failed = [e for e in pool.map(convert, slugs) if e]
    print(f"icons: {len(slugs) - len(failed)} of {len(slugs)} exported")
    for line in failed:
        print("  FAILED", line)
    if len(failed) > len(slugs) // 20:
        sys.exit(1)


def convert(slug):
    svg = os.path.join(ROOT, "assets/icons", slug + ".svg")
    png = os.path.join(ROOT, "assets/icons/p", slug + ".png")
    try:
        if os.path.exists(svg):
            import cairosvg
            data = cairosvg.svg2png(url=svg, output_width=SIZE, output_height=SIZE)
            im = Image.open(io.BytesIO(data)).convert("RGBA")
        else:
            im = Image.open(png).convert("RGBA")
            im.thumbnail((SIZE, SIZE), Image.LANCZOS)
        im.save(os.path.join(OUT, f"fi_{slug}.webp"), "WEBP", quality=90, method=4)
        return None
    except Exception as e:  # одна битая иконка не должна ломать сборку — продукт покажет эмодзи
        return f"{slug}: {e}"


if __name__ == "__main__":
    main()
