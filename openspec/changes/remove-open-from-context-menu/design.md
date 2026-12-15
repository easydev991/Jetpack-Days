# Design

## Context

См. proposal.md. Компонент меню — приватная `ContextMenu` в `MainScreen.kt` (вызывается только из `ItemsListContent`), параметры — `ContextMenuParams`. Тап по записи уже открывает детали через `ListItemWrapper` → `ListItemView.onClick`; опция «Открыть» в меню лишь дублирует этот колбэк (`params.onItemClick`). Строка `context_menu_view` (en/ru) используется только этим пунктом.

## Goals / Non-Goals

**Goals:**
- Минимальный дифф: убрать пункт меню, его колбэк и ставшую неиспользуемой строку

**Non-Goals:**
- Рефакторинг `ContextMenu`/`ContextMenuParams` (структура файла и остальные поля сохраняются)
- Изменения других экранов, маршрутов (`Screen.kt`), `ListItemView`, ViewModel

## Decisions

- **Удалить, а не скрывать**: пункт «Открыть» вместе с веткой `DropdownMenuItem`, полем `onItemClick` в `ContextMenuParams` и строкой `context_menu_view`. Альтернатива — параметр «показывать Открыть» — отвергнута: потребителей второго нет, мёртвый код не оставляем. Импорт `Icons.Filled.Visibility` в `MainScreen.kt` становится неиспользуемым — удалить (иначе ktlint падает).
- **Проверить `R.string.context_menu_view` перед удалением**: grep подтверждает единственное использование — сам удаляемый пункт.

## Risks / Trade-offs

- [Незадействованная строка/импорт после удаления] → `make format` + `make test` перед коммитом; UnusedResources-предупреждение Android Lint не появится, т.к. ресурс удаляется вместе с использованием
- [Регрессия тапа/навигации] → поведение тапа не затрагивается (`ListItemWrapper` не меняется); рисков нет, это чистое удаление
- [Требование «ровно два пункта» без сценарного теста в коде] → ревью-замечание принято: добавлен androidTest `MainScreenContextMenuUiTest` на состав меню (и клики пунктов) — `ContextMenu` переведён из `private` в `internal`; регрессия тапа не затрагивается
