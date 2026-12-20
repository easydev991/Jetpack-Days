# Proposal

## Why

При тапе на поле поиска поднимается клавиатура, но пока запрос ещё пуст, скролл списка продолжает сворачивать поле — пользователь теряет поле ввода прямо во время набора. Защита в `NestedScrollConnection.onPreScroll` учитывает только непустой запрос и не учитывает видимость клавиатуры, поэтому существует окно «клавиатура поднята, текст не введён», в котором поле уезжает с экрана.

## What Changes

- Сворачивание `CollapsibleSearchField` при скролле блокируется не только при непустом поисковом запросе, но и пока видима программная клавиатура (IME), независимо от содержимого поля.
- После скрытия клавиатуры (например, жестом «назад») прежнее поведение восстанавливается: свайп вверх снова сворачивает поле, свайп вниз разворачивает.
- При появлении клавиатуры частично свёрнутое поле полностью разворачивается, при скрытии клавиатуры фокус с поля снимается (решение владельца от 20.12.2026, по итогам ревью).
- Регрессионные UI-тесты нового поведения в `MainScreenSearchVisibilityUiTest`.

## Capabilities

### New Capabilities

(нет)

### Modified Capabilities

- `ui-events-screen-collapse-search-field`: Requirement «Scroll Does Not Collapse When Search Query Active» расширяется — условие блокировки collapse становится «запрос непуст ИЛИ видима клавиатура»; добавляются сценарии для клавиатуры с пустым запросом и возврата поведения после её скрытия; сценарий «Visible keyboard with partial query blocks collapse» — pin существующего поведения (guard по непустому запросу уже действовал), как в tasks.md п. 1.2.

## Impact

- `app/src/main/java/com/dayscounter/ui/screens/events/MainScreenScaffold.kt` — guard в `rememberSearchBarCollapseConnection` и проброс признака видимости IME.
- `app/src/androidTest/java/com/dayscounter/ui/screens/events/MainScreenSearchVisibilityUiTest.kt` — новые регрессионные тесты.
- Новых зависимостей нет: `WindowInsets.isImeVisible` входит в Compose foundation, edge-to-edge в приложении уже включён.
- ViewModel и логика фильтрации не затрагиваются.
