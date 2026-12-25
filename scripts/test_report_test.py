"""Интеграционный тест scripts/test_report.py.

Скрипт читает app/build/test-results/**/*.xml (junit), печатает
статистику и список упавших тестов Class::name; exit 1 при падениях
или отсутствующих результатах. Скрипт резолвит каталог от cwd,
поэтому запускается subprocess'ом с cwd=tmpdir.

Запуск: python3 scripts/test_report_test.py
"""

import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
SCRIPT = REPO_ROOT / "scripts" / "test_report.py"

SUITE_TEMPLATE = """\
<?xml version="1.0" encoding="UTF-8"?>
<testsuite name="com.dayscounter.{cls}" tests="{n}">
{cases}
</testsuite>
"""


def make_results_dir(tmp: Path, suites: dict[str, str]) -> Path:
    results = tmp / "app" / "build" / "test-results"
    results.mkdir(parents=True)
    for filename, xml in suites.items():
        (results / filename).write_text(xml)
    return tmp


def suite(cls: str, failed_names: list[str], passed: int) -> str:
    cases = [f'  <testcase name="pass{i}" classname="{cls}"/>' for i in range(passed)]
    cases += [
        f'  <testcase name="{name}" classname="{cls}">'
        "<failure message=\"boom\">stack</failure></testcase>"
        for name in failed_names
    ]
    return SUITE_TEMPLATE.format(cls=cls, n=len(cases), cases="\n".join(cases))


class TestReportTest(unittest.TestCase):
    def run_script(self, cwd: Path) -> subprocess.CompletedProcess:
        return subprocess.run(
            [sys.executable, str(SCRIPT)],
            cwd=cwd,
            capture_output=True,
            text=True,
        )

    def test_green_run_exits_zero_and_counts_tests(self):
        # Given — один сьют, 2 прошедших теста
        tmp = make_results_dir(
            Path(tempfile.mkdtemp()),
            {"TEST-FooTest.xml": suite("com.dayscounter.FooTest", [], passed=2)},
        )

        # When / Then — exit 0, счётчик и класс в статистике
        result = self.run_script(tmp)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("Всего тестов: 2", result.stdout)
        self.assertIn("FooTest", result.stdout)

    def test_failed_run_exits_one_and_lists_failed_tests(self):
        # Given — 1 прошедший и 1 упавший тест
        tmp = make_results_dir(
            Path(tempfile.mkdtemp()),
            {"TEST-BarTest.xml": suite("com.dayscounter.BarTest", ["broken"], passed=1)},
        )

        # When / Then — exit 1, упавший в списке как Class::name
        result = self.run_script(tmp)
        self.assertEqual(result.returncode, 1)
        self.assertIn("Упавшие: 1", result.stdout)
        self.assertIn("com.dayscounter.BarTest::broken", result.stdout)

    def test_broken_xml_falls_back_to_regex(self):
        # Given — битый XML (незакрытый тег), но с валидными testcase-блоками:
        # ET.parse падает, срабатывает regex-fallback
        broken = (
            '<testsuite name="com.dayscounter.BrokenTest" tests="2">\n'
            '  <testcase name="ok1"></testcase>\n'
            '  <testcase name="broken">'
            '<failure message="boom">stack</failure></testcase>\n'
            "</testsuite\n"
        )
        tmp = make_results_dir(
            Path(tempfile.mkdtemp()),
            {"TEST-BrokenTest.xml": broken},
        )

        # When / Then — fallback насчитал 2 теста, 1 упал (exit 1);
        # класс берётся из имени файла, т.к. XML не распарсен
        result = self.run_script(tmp)
        self.assertEqual(result.returncode, 1)
        self.assertIn("Всего тестов: 2", result.stdout)
        self.assertIn("Упавшие: 1", result.stdout)
        self.assertIn("TEST-BrokenTest::broken", result.stdout)

    def test_missing_results_dir_exits_one(self):
        # Given / When / Then — пустой tmpdir: exit 1, внятное сообщение
        result = self.run_script(Path(tempfile.mkdtemp()))
        self.assertEqual(result.returncode, 1)
        self.assertIn("не найдена", result.stdout)


if __name__ == "__main__":
    unittest.main()
