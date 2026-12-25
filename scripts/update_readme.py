#!/usr/bin/env python3
# -*- coding: utf-8 -*-

"""
Скрипт для обновления таблицы скриншотов в README.md
Находит файлы скриншотов по точному имени {номер}-{описание}.png
и обновляет пути в существующих <img> тегах
"""

import os
import re

# Список скриншотов для обновления (формат: "номер-описание")
SCREENSHOTS = [
    "1-demoList",
    "2-chooseDate",
    "3-chooseDisplayOption",
    "4-beforeSave",
    "5-sortByDate",
]

LOCALE = "ru-RU"
SCREENSHOTS_DIR = f"fastlane/metadata/android/{LOCALE}/images/phoneScreenshots"
README_FILE = "README.md"


def find_screenshot(pattern):
    """Найти файл скриншота по точному имени {номер}-{описание}.png"""
    path = os.path.join(SCREENSHOTS_DIR, f"{pattern}.png")
    return path if os.path.exists(path) else None


def update_readme():
    """Обновление README.md"""
    if not os.path.isdir(SCREENSHOTS_DIR):
        print(f"❌ Ошибка: папка со скриншотами не найдена: {SCREENSHOTS_DIR}")
        print("💡 Сначала выполните: make screenshots")
        return False

    print("📸 Обновляю таблицу скриншотов в README.md...")

    # Читаем содержимое README.md
    try:
        with open(README_FILE, 'r', encoding='utf-8') as f:
            content = f.read()
    except FileNotFoundError:
        print(f"❌ Ошибка: файл {README_FILE} не найден")
        return False

    updated = False
    for screenshot in SCREENSHOTS:
        screenshot_path = find_screenshot(screenshot)

        if not screenshot_path:
            print(f"⚠️  Предупреждение: файл скриншота не найден: {screenshot}.png")
            continue

        # Паттерн для поиска существующего <img> тега с этим скриншотом
        # Ищет: <img src="./fastlane/.../1-demoList.png" ...> (и старый
        # формат с таймстампом 1-demoList_<цифры>.png — разовая миграция)
        pattern = rf'<img\s+src="\./fastlane/metadata/android/[^/]+/images/phoneScreenshots/{re.escape(screenshot)}(?:_\d+)?\.png"[^>]*>'
        
        new_img_tag = f'<img src="./{screenshot_path}" alt="">'

        if re.search(pattern, content):
            content = re.sub(pattern, new_img_tag, content)
            updated = True
            print(f"✅ Обновлен: {screenshot}")
        else:
            print(f"⚠️  Предупреждение: <img> тег для {screenshot} не найден в {README_FILE}")

    if updated:
        # Записываем обновленное содержимое
        with open(README_FILE, 'w', encoding='utf-8') as f:
            f.write(content)
        print("\n🎉 Таблица скриншотов обновлена успешно!")
        print("💡 Проверьте README.md перед коммитом изменений")
        return True
    else:
        print("\n⚠️  Никаких обновлений не было сделано")
        return False


if __name__ == "__main__":
    success = update_readme()
    exit(0 if success else 1)
