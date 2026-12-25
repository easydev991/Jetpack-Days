"""Интеграционный тест scripts/update_readme.py.

Скрипт перелинковывает таблицу скриншотов в README.md: ищет PNG по
точному имени {номер}-{описание}.png в
fastlane/metadata/android/ru-RU/images/phoneScreenshots/ и обновляет
пути в существующих <img> тегах (regex принимает и старый формат
с таймстампом — разовая миграция).

Тесты гоняются в изолированном tmpdir: скрипт резолвит пути от cwd,
поэтому запускается subprocess'ом с cwd=tmpdir.

Запуск: python3 scripts/update_readme_test.py
"""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
SCRIPT = REPO_ROOT / "scripts" / "update_readme.py"

# Константы импортируются из скрипта, чтобы тест не отстал от него
# при добавлении новых скриншотов
sys.path.insert(0, str(REPO_ROOT / "scripts"))
from update_readme import SCREENSHOTS, SCREENSHOTS_DIR  # noqa: E402


def make_img_tag(name: str, timestamp: str = "") -> str:
    suffix = f"_{timestamp}" if timestamp else ""
    return (
        f'<img src="./{SCREENSHOTS_DIR}/{name}{suffix}.png" alt="">'
    )


def make_tmp_repo(readme_tags: list[str], png_names: list[str]) -> Path:
    tmp = Path(tempfile.mkdtemp())
    png_dir = tmp / SCREENSHOTS_DIR
    png_dir.mkdir(parents=True)
    for name in png_names:
        (png_dir / f"{name}.png").write_bytes(b"png")
    (tmp / "README.md").write_text("\n".join(readme_tags) + "\n")
    return tmp


class UpdateReadmeTest(unittest.TestCase):
    def run_script(self, cwd: Path) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPT)],
            cwd=cwd,
            capture_output=True,
            text=True,
        )

    def test_rewrites_old_timestamped_tags_to_stable_names(self):
        # Given — README со старыми тегами (таймстамп) и все 5 PNG
        tags = [
            make_img_tag(name, timestamp="1786560117567") for name in SCREENSHOTS
        ]
        repo = make_tmp_repo(tags, png_names=SCREENSHOTS)

        # When
        result = self.run_script(repo)

        # Then — exit 0, все теги перелинкованы на стабильные имена
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        content = (repo / "README.md").read_text()
        for name in SCREENSHOTS:
            self.assertIn(make_img_tag(name), content)
        self.assertNotIn("_1786560117567", content)

    def test_warns_on_missing_file_but_still_exits_zero(self):
        # Given — 4 PNG из 5 (5-sortByDate.png нет)
        tags = [make_img_tag(name, timestamp="1") for name in SCREENSHOTS]
        repo = make_tmp_repo(tags, png_names=SCREENSHOTS[:-1])

        # When
        result = self.run_script(repo)

        # Then — остальные 4 обновлены (exit 0), по пятому предупреждение
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("5-sortByDate", result.stdout)
        content = (repo / "README.md").read_text()
        self.assertIn(make_img_tag("1-demoList"), content)
        self.assertIn("5-sortByDate_1.png", content)

    def test_fails_when_readme_has_no_img_tags(self):
        # Given — все PNG на месте, но в README нет <img> тегов
        repo = make_tmp_repo(
            ["# README без таблицы скриншотов"], png_names=SCREENSHOTS
        )

        # When / Then — exit 1, сообщение об отсутствии обновлений
        result = self.run_script(repo)
        self.assertEqual(result.returncode, 1)
        self.assertIn("Никаких обновлений", result.stdout)

    def test_fails_when_screenshots_dir_missing(self):
        # Given — только README, каталога скриншотов нет
        repo = make_tmp_repo([make_img_tag("1-demoList")], png_names=[])
        (repo / SCREENSHOTS_DIR).rmdir()

        # When / Then — exit 1, внятное сообщение об ошибке
        result = self.run_script(repo)
        self.assertEqual(result.returncode, 1)
        self.assertIn("не найдена", result.stdout)


if __name__ == "__main__":
    unittest.main()
