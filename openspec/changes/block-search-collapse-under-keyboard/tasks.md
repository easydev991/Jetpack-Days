# Tasks

## 1. Регрессионные тесты (TDD — до реализации)

- [x] 1.1 В `MainScreenSearchVisibilityUiTest` добавить тест «клавиатура видима, запрос пуст → swipe up не сворачивает поле»: тап по полю (реальный `performTouchInput { click() }`, как в `given_five_items_when_tap_search_field_then_keyboard_shown`), ожидание IME через `WindowInsetsCompat.Type.ime()`, swipe вверх по списку, проверка что `collapsibleSearchField` остался полностью видимым (высота/границы не изменились). Проверка: тест красный на текущем коде (воспроизводит баг) — `make android-test ANDROID_TEST_FILTER=com.dayscounter.ui.screens.events.MainScreenSearchVisibilityUiTest`
  - Результат (20.12.2026): красный подтверждён прогоном плановой команды на коде до фикса (guard временно откачен к 4d8bd2ba): `when_keyboard_visible_and_query_empty_then_scroll_does_not_collapse_search_field` FAIL — «Expanded: 168.0, after: 0.0»; свайп доходит до окна приложения, тест не вакуумный. Попутно воспроизвёлся известный флейк rotation-теста (60s timeout на эмуляторе), к изменению не относится.
- [x] 1.2 Добавить тест «клавиатура видима, запрос непуст → поле не сворачивается» (ввод текста, swipe вверх, поле полностью видимо). Проверка: тест зелёный или красный на текущем коде — по факту guard по запросу уже действует; если зелёный, оставить как pin регрессии
- [x] 1.3 Добавить тест «после скрытия клавиатуры (back/тап вне поля) swipe up снова сворачивает поле» — pin восстановления поведения. Проверка: тест зелёный на текущем коде и остаётся зелёным после реализации

## 2. Реализация

- [x] 2.1 В `MainScreenScaffold.kt`: `val imeVisible = WindowInsets.isImeVisible`, параметр `imeVisible` в `rememberSearchBarCollapseConnection`, включение в ключи `remember(...)`, guard `if (searchQuery.isNotEmpty() || imeVisible) return Offset.Zero`. Проверка: тесты 1.1 и 1.2 зелёные, тест 1.3 остаётся зелёным — `make android-test ANDROID_TEST_FILTER=com.dayscounter.ui.screens.events.MainScreenSearchVisibilityUiTest`
- [x] 2.2 Авто-разворот и снятие фокуса (решение владельца от 20.12.2026 по ревью круг 2): `LaunchedEffect(imeVisible)` в `MainScreenScaffold` — сброс `searchBarCollapsePx` в 0 при появлении IME, `focusManager.clearFocus()` при скрытии; guard не меняется (морозит в обе стороны — при нулевом collapse разворачивание недоступно, но поле всегда развёрнуто). Проверка: тест 2.3а зелёный
- [x] 2.3 Тесты в `MainScreenSearchVisibilityUiTest` (решение владельца от 20.12.2026): (а) частично свёрнутое поле + тап + IME → поле полностью развёрнуто; (б) скрытие IME → фокус снят (`assertIsNotFocused`). Проверка: плановый прогон класса зелёный
  - Примечание: тест (б) стабилизирован — перед тапом гасится IME-хвост предыдущего теста (activity пересоздаётся, insets догоняют с запаздыванием; тап посреди анимации скрытия отменяет show, `waitUntil(IME visible)` проходит по устаревшим insets). Тап по частично свёрнутому полю — по центру testTag-Box (высота = видимой части, collapse реализован сдвигом вверх + clipToBounds).

## 3. Проверки и документация

- [x] 3.1 Обновить `docs/Screen_2.1_Main_Screen.md`: раздел про поведение `CollapsibleSearchField` при скролле — сворачивание блокируется при непустом запросе ИЛИ видимой клавиатуре. Проверка: описание соответствует дельте спеки
  - Результат (20.12.2026): блокировка по запросу/IME вошла в финальный коммит изменения 67dfb6ae; сейчас описание дополнено до полной дельты (авто-разворот при IME + снятие фокуса при скрытии — ADDED Requirement «Keyboard Expands Field And Clears Focus»), счётчик тестов 16→18 (в 67dfb6ae в классе 18 тестов) и запись History уточнены. Сверка с `specs/ui-events-screen-collapse-search-field/spec.md`: MODIFIED и ADDED требования покрыты
- [x] 3.2 `make lint` — ktlint/detekt/Android Lint без новых замечаний (детект-лимит не повышать). Результат (20.12.2026): прогон зелёный на финальном коде, детект-лимит не поднимался
- [x] 3.3 `make memory-check` — изменение трогает UI (чеклист AGENTS.md). Проверка: прогон зелёный. Результат (20.12.2026): зелёный на финальном коде
- [x] 3.4 Правки плана по решению владельца от 20.12.2026 (ревью круг 2): design.md — Decision 3 переписан (авто-разворот при IME + clearFocus при скрытии, guard морозит в обе стороны), Non-Goal «без авто-разворота» снят; дельта спеки — ADDED Requirement «Keyboard Expands Field And Clears Focus» со сценариями «тап по частично свёрнутому полю при IME → поле развёрнуто» и «скрытие IME → фокус снят». Проверка: `openspec validate block-search-collapse-under-keyboard --type change --strict` — валидно

## Workflow follow-up

- Коммит реализации в этой же сессии (skill commit; заголовок по конвенции репо)
- Архивация: `openspec archive block-search-collapse-under-keyboard` (коммит «Архивация block-search-collapse-under-keyboard»)
