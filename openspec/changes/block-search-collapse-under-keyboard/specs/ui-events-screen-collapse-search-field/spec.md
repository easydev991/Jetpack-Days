# Spec Delta

## RENAMED Requirements

- FROM: `### Requirement: Scroll Does Not Collapse When Search Query Active`
- TO: `### Requirement: Scroll Does Not Collapse When Query Or Keyboard Active`

## MODIFIED Requirements

### Requirement: Scroll Does Not Collapse When Query Or Keyboard Active

Сворачивание `CollapsibleSearchField` **MUST** быть заблокировано, пока пользователь взаимодействует с полем поиска: при непустом запросе **ИЛИ** при видимой программной клавиатуре (IME) — независимо от содержимого поля. После скрытия клавиатуры прежнее поведение восстанавливается полностью.

Реализация: guard `if (searchQuery.isNotEmpty() || imeVisible) return Offset.Zero` в `rememberSearchBarCollapseConnection` (`MainScreenScaffold.kt`).

#### Scenario: Active search query blocks collapse

- **WHEN** поле полностью развёрнуто **AND** `searchQuery.isNotEmpty() == true` **AND** пользователь выполняет swipe up по `LazyColumn`
- **THEN** `searchBarCollapsePx` не меняется
- **AND** `CollapsibleSearchField` остаётся полностью видимым
- **AND** `LazyColumn` получает scroll-offset как обычно (scroll не «съедается»)

#### Scenario: Visible keyboard with empty query blocks collapse

- **WHEN** поле полностью развёрнуто **AND** пользователь тапнул по полю поиска, клавиатура видима **AND** `searchQuery.isEmpty() == true` **AND** пользователь выполняет swipe up по `LazyColumn`
- **THEN** `searchBarCollapsePx` не меняется
- **AND** `CollapsibleSearchField` остаётся полностью видимым

#### Scenario: Visible keyboard with partial query blocks collapse

- **WHEN** поле полностью развёрнуто **AND** клавиатура видима **AND** `searchQuery.isNotEmpty() == true` **AND** пользователь выполняет swipe up по `LazyColumn`
- **THEN** `searchBarCollapsePx` не меняется
- **AND** `CollapsibleSearchField` остаётся полностью видимым

#### Scenario: Keyboard dismissal restores collapse behavior

- **WHEN** клавиатура была видима **AND** пользователь скрыл её (например, жестом «назад» или тапом вне поля) **AND** `searchQuery.isEmpty() == true`
- **AND** пользователь выполняет swipe up по `LazyColumn`
- **THEN** `CollapsibleSearchField` сворачивается пропорционально величине скролла, как до открытия клавиатуры
