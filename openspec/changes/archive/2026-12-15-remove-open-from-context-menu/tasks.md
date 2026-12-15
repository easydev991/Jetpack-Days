# Tasks

## 1. Удаление опции «Открыть»

- [x] 1.1 В `ContextMenu` (MainScreen.kt) удалить `DropdownMenuItem` «Открыть» (`R.string.context_menu_view`, `Icons.Filled.Visibility`, `params.onItemClick`) и неиспользуемый импорт `Icons.Filled.Visibility`; проверить: `rg -i "icons\.filled\.Visibility" app/src/main/java/com/dayscounter/ui/screens/events/MainScreen.kt` не находит вхождений
- [x] 1.2 В `ContextMenuParams` удалить поле `onItemClick`; обновить единственное место конструирования (`ItemsListContent`), тап в `ListItemWrapper` не трогать; проверить: `rg "onItemClick" app/src/main/java/com/dayscounter/ui/screens/events/` показывает только тап-plumbing (`MainScreenCallbacks`/`MainScreenParams`/`MainScreenContentState`/`ItemsListParams`/`ListItemWrapper` и pass-through присваивания); вызова `params.onItemClick(` в `ContextMenu` и поля `onItemClick` в `ContextMenuParams` нет
- [x] 1.3 Удалить строку `context_menu_view` из `values/strings.xml` и `values-ru/strings.xml`; проверить: `rg context_menu_view app/src/` пусто

## 2. Валидация

- [x] 2.1 `make format` — ktlint/detekt/markdownlint чисто, неиспользуемых импортов нет
- [x] 2.2 `make test` — прогон зелёный, отчёт прочитан (существующие тесты меню главного экрана отсутствуют; тесты меню копирования detail не трогаем)
- [x] 2.3 Добавить androidTest на состав контекстного меню (`MainScreenContextMenuUiTest`: ровно пункты «Изменить» и «Удалить», клики пунктов вызывают колбэки); `ContextMenu` — `internal`
