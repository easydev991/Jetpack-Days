# Экран 2.1: Main Screen (Главный экран)

## Обзор

Main Screen является основным экраном приложения для отображения списка всех записей о событиях. Экран предоставляет функциональность поиска, сортировки и управления записями.

## Назначение

Отображение списка всех записей о событиях с возможностью поиска, сортировки и навигации к деталям записи или созданию новой записи.

**Сохранение порядка сортировки:** Выбранный порядок сортировки (ASCENDING/DESCENDING) сохраняется в DataStore для сохранения между запусками приложения. При первом запуске используется значение по умолчанию DESCENDING.

## Текущее состояние

✅ **Весь функционал реализован (100% завершено)**:

- **Data Layer**: Entity, DAO, Database, Mapper, Repository — реализованы и протестированы
- **Domain Layer**: Repository interface, Domain model — реализованы и протестированы
- **Presentation Layer**: ViewModel, UI State, UI Components (ListItemView, EmptyState, TopAppBar, SearchField, Context Menu, Delete Dialog, LazyColumn), DataStore Integration для сортировки, навигация, factory methods

✅ **Все функции работают корректно**:

- Отображение, поиск, сортировка (сохраняется в DataStore), удаление, редактирование, просмотр записей, пустые состояния, выделение элементов

✅ **Все тесты проходят успешно**:

- Unit-тесты для ViewModel: 23 теста
- Интеграционные тесты: DAO, Database, Repository
- Компонентные тесты UI: DaysCountText — 7 тестов
- ✅ ktlintCheck пройден успешно, сборка успешна

⚠️ **Осталось (опционально)**:

- Дополнительные UI-тесты для MainScreen
- Проверка detekt (статический анализ)

---

## Требования

### Функциональные требования

- [x] Отображение списка всех записей о событиях
- [x] Форматирование количества дней для каждой записи
- [x] Цветовая метка (индикатор цвета) для каждой записи
- [x] Фильтрация записей по поисковому запросу
- [x] Фильтрация записей по цветовой метке (`ColorTagFilterDialog`, кнопка фильтра в шапке рядом с сортировкой)
- [x] Сортировка записей по дате (возрастание/убывание)
- [x] Сохранение порядка сортировки — выбор пользователя сохраняется в DataStore между запусками приложения
- [x] Удаление записей (с диалогом подтверждения)
- [x] Редактирование записей (через контекстное меню)
- [x] Переход к деталям записи (через клик или контекстное меню)
- [x] Переход к созданию новой записи
- [x] Отображение пустого состояния при отсутствии записей
- [x] Контекстное меню при длинном нажатии (Просмотр/Редактирование/Удаление)
- [x] Диалог подтверждения удаления записи
- [x] Выделение выбранного элемента списка
- [x] Проверка линтеров (ktlint) — ✅ пройдено
- [x] UI-тесты для MainScreen (`MainScreenSearchVisibilityUiTest` — 18 тестов: 8 visibility Show/Hide SearchBar (включая показ клавиатуры по тапу) + 10 collapse через NestedScrollConnection (включая блокировку при видимой клавиатуре, авто-разворот при её появлении и снятие фокуса при скрытии))
- [ ] Проверка detekt (статический анализ) — опционально

### UI требования

- [x] Список записей в LazyColumn
- [x] Карточка записи с количеством дней и цветовой меткой
- [x] SearchField (`SearchBarDefaults.InputField` в `Surface`, без обёртки `SearchBar` — она гасит клавиатуру в свёрнутом состоянии) для поиска записей — отображается при 5+ записях или активном поиске с анимацией expandVertically/shrinkVertically + fadeIn/fadeOut (tween 200ms). Живёт в `ScreenBody` как `CollapsibleSearchField` через `NestedScrollConnection` + `Modifier.layout`, **не в topbar**; сворачивается по высоте при скролле вверх (от `expandedHeight` до `0dp`), разворачивается при скролле вниз; сворачивание блокируется при непустом поисковом запросе или видимой клавиатуре (IME); при появлении клавиатуры частично свёрнутое поле автоматически разворачивается (collapse сбрасывается в 0), при скрытии клавиатуры фокус с поля снимается
- [x] Кнопка сортировки (старые/новые первыми, `SortMenu`) — отображается при наличии 2+ записей
- [x] Кнопка фильтра по цветовой метке в шапке + `ColorTagFilterDialog` (применить/сбросить)
- [x] Кнопка добавления новой записи — FAB (+)
- [x] Контекстное меню при длинном нажатии (Просмотр/Редактирование/Удаление)
- [x] Диалог подтверждения удаления записи
- [x] Пустое состояние с иконкой, заголовком и описанием
- [x] Выделение выбранного элемента списка
- [x] Соответствие iOS-дизайну (аналогично iOS-версии)

### Архитектурные требования

- [x] MVVM архитектура: ViewModel, State, UI
- [x] Repository pattern для работы с данными
- [x] Flow для реактивного обновления UI
- [x] Dependency Injection через factory методы
- [x] Compose для UI

---

## Зависимости от других этапов

- ✅ **Этап 7**: Модель данных (Entity, Domain model, Room Database, DAO, Repository) — **ЗАВЕРШЕН**, готов к использованию
- ✅ **Этап 6**: Форматирование количества дней — **РЕАЛИЗОВАНО**, используется для отображения количества дней в списке
- ✅ **Экран 1.1**: Root Screen — **ВЫПОЛНЕН**, навигация настроена через RootScreen

---

## План реализации

### Шаг 1: Подготовка слоя данных (Data Layer)

✅ **ВЫПОЛНЕНО**

- **1.1** Entity — `app/src/main/java/com/dayscounter/data/database/entity/ItemEntity.kt`
- **1.2** DAO — `app/src/main/java/com/dayscounter/data/database/dao/ItemDao.kt`
- **1.3** Database — `app/src/main/java/com/dayscounter/data/database/DaysDatabase.kt`
- **1.4** Mapper — `app/src/main/java/com/dayscounter/data/database/ItemMapper.kt`
- **1.5** Repository — `app/src/main/java/com/dayscounter/data/repository/ItemRepositoryImpl.kt`

### Шаг 2: Подготовка слоя домена (Domain Layer)

✅ **ВЫПОЛНЕНО**

- **2.1** Domain Entity — `Item.kt`, `DisplayOption.kt`, `SortOrder.kt`, `ItemExtensions.kt`
- **2.2** Repository Interface — `ItemRepository.kt`
- **2.3** Repository Implementation — `ItemRepositoryImpl.kt`
- **2.4** SortOrder Enum — `SortOrder.kt`

### Шаг 3: Подготовка слоя представления (Presentation Layer)

✅ **ВЫПОЛНЕНО**

- **3.1** UI State — `MainScreenState` (Loading, Success, Error) в `MainScreenViewModel.kt`
- **3.2** ViewModel — `ui/viewmodel/MainScreenViewModel.kt` с factory методом, DataStore для сортировки, поиск, фильтрация, удаление

### Шаг 4: Реализация UI компонентов

✅ **ВЫПОЛНЕНО**

- **4.1** ListItemView — карточка записи, 7 preview-вариантов
- **4.2** EmptyState — 4 варианта (empty, search, loading, error)
- **4.3** Toolbar (`ScreenHeader`) — заголовок "События" в одной строке с `SortMenu` (старые/новые первыми) и кнопкой фильтра по цвету
- **4.4** MainScreen — `MainScreen.kt` + `MainScreenScaffold.kt` (Scaffold, `NestedScrollConnection`, FAB) + `MainScreenComponents.kt` (SearchField, SortMenu, пустые состояния), `ColorTagFilterDialog.kt`, LazyColumn, состояния Loading/Success/Error
- **4.5** Context Menu — Просмотр/Редактирование/Удаление, длинное нажатие, выделение
- **4.6** Delete Dialog — AlertDialog с подтверждением
- **4.7** RootScreen Integration — `EventsScreenContent()` в `ui/screens/common/RootScreenComponents.kt`, NavHost

### Шаг 5: Интеграция с другими экранами

✅ **ВЫПОЛНЕНО**

- **5.1** DetailScreen — маршрут `Screen.ItemDetail`, навигация при клике, factory метод
- **5.2** CreateEditScreen (создание) — маршрут `Screen.CreateItem`, кнопка "+", factory метод
- **5.3** CreateEditScreen (редактирование) — маршрут `Screen.EditItem`, через контекстное меню, factory метод
- **5.4** Factory Methods — companion object в CreateEditScreenViewModel и DetailScreenViewModel
- **5.5** Локализация — строковые ресурсы в `res/values/strings.xml` и `res/values-ru/strings.xml`

---

## Тестирование

**ВАЖНО:** Подробные правила тестирования см. в `AGENTS.md` (раздел Testing)

### Unit-тесты

✅ **ВЫПОЛНЕНО**

- Entity, Domain model, DAO (in-memory), Repository — протестированы
- ViewModel — `ui/viewmodel/MainScreenViewModelTest.kt` (23 теста с MockK): загрузка, поиск (название/детали, регистронезависимый), сортировка, удаление, пустое состояние

### Компонентные тесты (Compose Testing)

✅ **ВЫПОЛНЕНО**

- `daysCountText` — `ui/ds/DaysCountTextTest.kt` (7 тестов): отображение текста, "Сегодня", форматы, английский язык

### Интеграционные тесты

✅ **ВЫПОЛНЕНО** (только DAO и Repository, БЕЗ ViewModels)

- Repository с Room Database

### UI-тесты (Compose Testing)

⚠️ **Опционально можно добавить:**

- Тесты для ListItemView, контекстного меню, диалога удаления, SearchField, интеграционные UI-тесты MainScreen

---

## Критерии завершения этапа

✅ **ВЫПОЛНЕНО (100%)**

- Все компоненты, unit-тесты (10), компонентные тесты (7), интеграционные тесты (DAO, Repository)
- Код соответствует правилам, ktlint пройден
- Поиск, сортировка (сохраняется в DataStore), навигация, контекстное меню, диалог удаления работают корректно

**Примечание:** Интеграционные тесты ViewModels не создаются (см. `AGENTS.md`, раздел Testing). ViewModel тестируется через unit-тесты с MockK.

---

## Примечания

- Совместимость с iOS, производительность (LazyColumn), реактивность (Flow), тестирование компонентов
- ✅ Зависимости: Этап 7 (Модель данных), Этап 6 (Форматирование)
- ✅ Поиск: SearchField (`SearchBarDefaults.InputField` в `Surface`), отображается при 5+ записях с анимацией или активном поиске
- ✅ Сортировка: SortOrder enum (ASCENDING/DESCENDING), сохраняется в DataStore
- ✅ Фильтр по цвету: ColorTagFilterDialog, кнопка в шапке рядом с SortMenu
- ✅ Factory методы: companion object в CreateEditScreenViewModel и DetailScreenViewModel

---

## Блокируемые этапы

✅ Экраны 3.1 (Item Screen) и 4.1 (Create/Edit Item Screen) реализованы и интегрированы с Main Screen

---

## Текущие проблемы

✅ **Исправлено:**

- Краш при открытии экранов CreateEdit и Detail — добавлены factory методы
- Переделка компонента поиска — ~~SearchField (OutlinedTextField)~~ → SearchBar (material3), устранен deprecated API (V1, устарело)
- 2026-08-12: V2 — SearchBar (material3) вместо OutlinedTextField, анимация expandVertically/shrinkVertically + fadeIn/fadeOut (tween 200ms), коммиты c8f15f1 → b2297f2
- Контекстное меню для записей — Просмотр/Редактирование/Удаление, диалог подтверждения, выделение элемента
- Качество кода — ktlintCheck пройден, все тесты и сборка успешны

⚠️ **Опционально:**

- Дополнительные UI-тесты для MainScreen (ListItemView, контекстное меню, диалог, SearchField)
- Проверка detekt (статический анализ)

---

## Обновленный план завершения Main Screen

✅ **Приоритет 0: Исправление краша при открытии экранов CreateEdit и Detail**

- Добавлены companion object с factory методами в ViewModels
- Обновлена навигация для использования фабрик
- Приложение не крашится при нажатии на "+" или открытии деталей

✅ **Приоритет 1: Исправление критических ошибок сборки**

- Исправлена версия Gradle (AGP 8.13.2 → Gradle 9.2.1)
- Добавлена зависимость `material-icons-extended`
- Реализована функция `itemsListContent()`

✅ **Приоритет 2: Реализация функциональности поиска**

- Реализован `SearchBar` → позже заменен на `SearchField` (SearchBar)
- Фильтрация по названию и деталям (нечувствительно к регистру) через Combine Flow

✅ **Приоритет 3: Полная интеграция навигации**

- Интеграция с DetailScreen, CreateEditScreen (создание), CreateEditScreen (редактирование)
- Маршруты в `navigation/Screen.kt`, навигация в `ui/screens/common/RootScreenComponents.kt`, factory методы

✅ **Приоритет 4: Unit-тесты для ViewModel**

- `MainScreenViewModelTest.kt` с 23 тестами, MockK

✅ **Приоритет 4.5: Реализация контекстного меню**

- Компоненты `contextMenu()`, `listItemWrapper()`, `deleteDialog()`
- Три опции меню, визуальное выделение, ViewModel для диалога удаления

✅ **Приоритет 5: Компонентные тесты для UI**

- `DaysCountTextTest.kt` с 7 тестами, Compose Testing API (в `androidTest/java/com/dayscounter/ui/ds/`)

✅ **Приоритет 6: Проверка качества кода**

- ✅ ktlintCheck пройден, все тесты и сборка успешны

✅ **Приоритет 7: Запуск линтеров**

- ✅ ktlintCheck пройден без ошибок
- ⚠️ detekt — опционально

---

## Обновленная документация

В план были внесены изменения: добавлены разделы "Текущие проблемы" и "Приоритет 0", обновлены разделы "Текущее состояние", "Шаг 1-5", критерии завершения и требования к UI, добавлена документация о переделке поиска и контекстном меню.

---

## Полезные ссылки

- [Экран 1.1: Root Screen](./Screen_1.1_Root_Screen.md)
- [Экран 3.1: Item Screen](./Screen_3.1_Item_Screen.md)
- [Экран 4.1: Create/Edit Item Screen](./Screen_4.1_Create_Edit_Item_Screen.md)

---

## История изменений

- 2025-01-01: Первоначальный план создания Main Screen
- 2025-01-02: Исправление краша (factory методы), обновление навигации, актуализация документации (97%)
- 2026-01-01: Обновление документации — экран полностью реализован
- 2026-01-02: Переделка поиска (~~SearchField на OutlinedTextField~~ → SearchField (SearchBar), условное отображение), контекстное меню, диалог удаления, компонентные тесты (7), проверка качества (ktlint), завершение (100%)
- 2026-01-11: Актуализация — весь функционал реализован (100%)
- 2026-01-15: Реализовано сохранение порядка сортировки в DataStore (ASCENDING/DESCENDING)
- 2026-01-15: Сжатие описания выполненных пунктов (удаление дублирования)
- 2026-08-12: UI-тесты видимости SearchBar — `MainScreenSearchVisibilityUiTest` (5 тестов: Show/Hide при 4-5 элементах, анимация, удержание при активном вводе)
- 2026-08-16: Возврат с MediumTopAppBar на TopAppBar (small) + CollapsibleSearchField в ScreenBody через NestedScrollConnection + Modifier.layout. 5 новых UI-тестов (12/12 зелёных). Заголовок Events теперь всегда в одной строке с SortMenu и кнопкой фильтра по цвету
- 2026-09-16: Актуализация — добавлена фильтрация по цветовой метке (ColorTagFilterDialog), удалены устаревшие упоминания SwipeToDismissBox (удален из реализации)
- 2026-12-20: Сворачивание поискового поля блокируется при видимой клавиатуре (`WindowInsets.isImeVisible`); при появлении клавиатуры поле авто-разворачивается, при скрытии фокус снимается (`LaunchedEffect(imeVisible)`); +5 UI-тестов collapse (18 всего)
