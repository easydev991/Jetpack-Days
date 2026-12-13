"""Тесты рецептов Makefile android-test (этапы 3-5 плана agents-restructure-and-backports).

Проверяет текст рецептов Makefile по конвенции makefile_rustore_target_test.py:
- `_require_device` в prereqs android-test (preflight до сборки APK);
- restore-обёртка отчёта: `|| { set_animation_scales,1,warn,...}` + безусловный restore;
- макрос set_animation_scales выставляет все три ключа анимаций;
- gradle_heartbeat.sh подключён к gradle-строке android-test и дымно работает.
"""

import subprocess
import unittest
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
MAKEFILE = (REPO_ROOT / "Makefile").read_text(encoding="utf-8")


class AndroidTestRecipeTest(unittest.TestCase):
    def test_require_device_in_prereqs(self):
        self.assertIn(
            "android-test: _ensure_secrets _ensure_animations_off _require_device",
            MAKEFILE,
            "preflight-проверка устройства должна быть в prereqs android-test",
        )

    def test_require_device_uses_adb_get_state(self):
        self.assertIn("adb get-state", MAKEFILE)

    def test_restore_on_report_failure(self):
        self.assertIn(
            "|| { $(call set_animation_scales,1,warn,",
            MAKEFILE,
            "restore анимаций при падении отчёта отсутствует",
        )

    def test_unconditional_restore(self):
        # безусловный restore идёт следом за обёрткой с ||
        self.assertGreater(
            MAKEFILE.count("$(call set_animation_scales,1,warn,"),
            1,
            "должен быть restore и при падении, и после успеха",
        )

    def test_macro_covers_all_animation_keys(self):
        macro = MAKEFILE.split("define set_animation_scales", 1)[1].split("endef", 1)[0]
        for key in (
            "window_animation_scale",
            "transition_animation_scale",
            "animator_duration_scale",
        ):
            self.assertIn(key, macro)

    def test_heartbeat_wraps_gradle_android_test(self):
        self.assertIn(
            "zsh scripts/gradle_heartbeat.sh ./gradlew connected",
            MAKEFILE,
            "gradle-строка android-test должна идти через gradle_heartbeat",
        )

    def test_gradle_heartbeat_smoke(self):
        result = subprocess.run(
            ["zsh", str(REPO_ROOT / "scripts" / "gradle_heartbeat.sh"), "true"],
            capture_output=True,
            text=True,
            timeout=30,
        )
        self.assertEqual(result.returncode, 0, result.stderr)


if __name__ == "__main__":
    unittest.main()
