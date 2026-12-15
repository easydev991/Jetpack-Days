# Proposal

## Why

В контекстном меню списка главного экрана (долгое нажатие на запись) опция «Открыть» дублирует обычный тап по элементу, который и так открывает запись. Лишний пункт увеличивает меню без добавления функциональности.

## What Changes

- Удалён пункт меню «Открыть» из приватного `ContextMenu` в `MainScreen.kt` — остаются только «Изменить» и «Удалить»
- Удалено поле `onItemClick` из `ContextMenuParams` — оно использовалось только этим пунктом
- Удалена строка `context_menu_view` из `strings.xml` (en + ru) — больше нигде не используется
- Не меняется: тап по элементу по-прежнему открывает запись (`ListItemWrapper` → `ListItemView.onClick`), навигация на экран редактирования, удаление с диалогом подтверждения

## Capabilities

### New Capabilities

- `main-screen-context-menu`: поведение контекстного меню записи на главном экране (долгое нажатие): состав пунктов, действия «Изменить» и «Удалить», открытие записи тапом

### Modified Capabilities

<!-- нет: существующие спеки контекстное меню главного экрана не покрывают -->

## Impact

- `app/src/main/java/com/dayscounter/ui/screens/events/MainScreen.kt` — `ContextMenu`, `ItemsListContent` (конструирование `ContextMenuParams`), неиспользуемый импорт `Icons.Filled.Visibility`
- `app/src/main/java/com/dayscounter/ui/screens/events/ContextMenuParams.kt` — удаление поля `onItemClick`
- `app/src/main/res/values/strings.xml`, `app/src/main/res/values-ru/strings.xml` — удаление `context_menu_view`
- Компонент приватный, переиспользуется только внутри `MainScreen.kt` — другие экраны не затронуты
- Тесты: покрытие контекстного меню главного экрана в unit/androidTest отсутствует (проверено grep'ом; `ReadSectionViewCopyContextMenuUiTest` — меню копирования на detail, не затрагивается)
