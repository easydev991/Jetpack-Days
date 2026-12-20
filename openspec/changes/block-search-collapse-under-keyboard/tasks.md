# Tasks

## 1. Регрессионные тесты (TDD — до реализации)

- [ ] 1.1 В `MainScreenSearchVisibilityUiTest` добавить тест «клавиатура видима, запрос пуст → swipe up не сворачивает поле»: тап по полю (реальный `performTouchInput { click() }`, как в `given_five_items_when_tap_search_field_then_keyboard_shown`), ожидание IME через `WindowInsetsCompat.Type.ime()`, swipe вверх по списку, проверка что `collapsibleSearchField` остался полностью видимым (высота/границы не изменились). Проверка: тест красный на текущем коде (воспроизводит баг) — `make android-test ANDROID_TEST_FILTER=com.dayscounter.ui.screens.events.MainScreenSearchVisibilityUiTest`
- [ ] 1.2 Добавить тест «клавиатура видима, запрос непуст → поле не сворачивается» (ввод текста, swipe вверх, поле полностью видимо). Проверка: тест зелёный или красный на текущем коде — по факту guard по запросу уже действует; если зелёный, оставить как pin регрессии
- [ ] 1.3 Добавить тест «после скрытия клавиатуры (back/тап вне поля) swipe up снова сворачивает поле» — pin восстановления поведения. Проверка: тест зелёный на текущем коде и остаётся зелёным после реализации

## 2. Реализация

- [ ] 2.1 В `MainScreenScaffold.kt`: `val imeVisible = WindowInsets.isImeVisible`, параметр `imeVisible` в `rememberSearchBarCollapseConnection`, включение в ключи `remember(...)`, guard `if (searchQuery.isNotEmpty() || imeVisible) return Offset.Zero`. Проверка: тесты 1.1 и 1.2 зелёные, тест 1.3 остаётся зелёным — `make android-test ANDROID_TEST_FILTER=com.dayscounter.ui.screens.events.MainScreenSearchVisibilityUiTest`

## 3. Проверки и документация

- [ ] 3.1 Обновить `docs/Screen_2.1_Main_Screen.md`: раздел про поведение `CollapsibleSearchField` при скролле — сворачивание блокируется при непустом запросе ИЛИ видимой клавиатуре. Проверка: описание соответствует дельте спеки
- [ ] 3.2 `make lint` — ktlint/detekt/Android Lint без новых замечаний (детект-лимит не повышать)
- [ ] 3.3 `make memory-check` — изменение трогает UI (чеклист AGENTS.md). Проверка: прогон зелёный

## Workflow follow-up

- Коммит реализации в этой же сессии (skill commit; заголовок по конвенции репо)
- Архивация: `openspec archive block-search-collapse-under-keyboard` (коммит «Архивация block-search-collapse-under-keyboard»)
