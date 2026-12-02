# Fundamentals — анатомия unit-теста

Базовая структура: имя класса, имя метода, Given/When/Then, импорты,
`@BeforeEach` / `@AfterEach`.

## Расположение и зеркалирование

Unit-тесты лежат в `app/src/test/java/` и **зеркалят структуру main**:

```
app/src/main/java/com/dayscounter/domain/usecase/CalculateDaysDifferenceUseCase.kt
app/src/test/java/com/dayscounter/domain/usecase/CalculateDaysDifferenceUseCaseTest.kt
```

Правила:
- Пакет теста совпадает с пакетом тестируемого класса.
- Имя класса теста — `<ClassName>Test`.
- Файл — один публичный класс-тест (private fakes внутри — допустимо).

## Импорты

JUnit 5 — **только** из `org.junit.jupiter.api`:

```kotlin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.AfterEach
```

`org.junit.Assert.*` и `org.junit.Test` — это JUnit 4, не используй
для unit-тестов. Для androidTest допустимо.

## Именование методов

Формат: `functionName_whenCondition_thenExpectedResult` в
`snake_case`-подобном стиле. Префикс `invoke_` / `when_` без имени
функции и camelCase внутри сегментов (`invoke_whenAfterIntervalDays_
thenKeepsCurrentTimeOfDayAndAddsDays`, `whenViewModelCreated_
thenLoadsAllItems`) допустимы — канонические тесты проекта используют
оба варианта. Главное — без обратных кавычек (проектная конвенция).

**Хорошо:**

```kotlin
@Test
fun calculate_when_same_day_then_returns_today() { ... }

@Test
fun invoke_when_today_and_showminus_false_then_returns_today_string() { ... }

@Test
fun whenViewModelCreated_thenLoadsAllItems() { ... }

@Test
fun when_color_filter_selected_then_shows_only_matching_items() { ... }
```

**Допустимо, но менее предпочтительно** (русские слова):

```kotlin
@Test
fun totaldays_в_calculated_содержит_общее_количество_дней() { ... }
```

Английский snake_case читается единообразнее.

## Анатомия теста: Given / When / Then

В каждом тесте — три маркера. Это и документация, и ритм:

```kotlin
@Test
fun calculate_when_1_day_difference_then_returns_1_day() {
    // Given
    val currentDate = LocalDate.of(2026, 4, 27)  // детерминированно
    val eventDate = currentDate.minusDays(1)
    val timestamp = eventDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    // When
    val result = useCase(eventTimestamp = timestamp, currentDate = currentDate)

    // Then
    assertTrue(result is DaysDifference.Calculated, "Результат должен быть Calculated")
    val calculated = result as DaysDifference.Calculated
    assertEquals(1, calculated.period.days, "Должен быть 1 день")
}
```

Маркеры обязательны в каждом тесте — даже если `// When` и `// Then`
занимают по одной строке (то же правило в `project-conventions.md`).

## Базовый шаблон (pure, без I/O)

Когда тестируемый класс не работает с I/O, шаблон минимален:

```kotlin
class CalculateDaysDifferenceUseCaseTest {
    private val useCase = CalculateDaysDifferenceUseCase(NoopCrashReporter())

    @Test
    fun calculate_when_same_day_then_returns_today() {
        // Given
        val today = LocalDate.of(2026, 4, 27)  // детерминированно
        val timestamp = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

        // When
        val result = useCase(eventTimestamp = timestamp, currentDate = today)

        // Then
        assertTrue(result is DaysDifference.Today, "Результат должен быть Today")
    }
}
```

Объект `useCase` создаётся один раз как `val` — он immutable.
Если тестам нужны разные зависимости (разные `Clock`) — допустимо
создавать его внутри `@Test` (см. `references/EXAMPLE.md` §1).

## Шаблон с `@BeforeEach` / `@AfterEach`

Когда нужна подготовка (диспетчер, fakes, mocks). `FakeItemRepository`
— канонический Fake из `references/fakes.md`; `mockk(relaxed = true)`
— из `references/mocking-mockk.md`:

```kotlin
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainScreenViewModelTest {

    private lateinit var repository: FakeItemRepository
    private lateinit var viewModel: MainScreenViewModel
    private lateinit var testDispatcher: TestDispatcher

    @BeforeEach
    fun setUp() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)

        repository = FakeItemRepository()
        viewModel = MainScreenViewModel(repository, mockk(relaxed = true), mockk(relaxed = true))
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }
    // ... tests
}
```

Канонический полный шаблон этого тест-класса — `references/EXAMPLE.md`,
§2; выбор `Logger` (`NoOpLogger()` или `mockk(relaxed = true)`) —
`project-conventions.md`.

## KDoc на тест-классе

Допустимо и принято:

```kotlin
/**
 * Тесты для [CalculateDaysDifferenceUseCase].
 */
class CalculateDaysDifferenceUseCaseTest
```

```kotlin
/**
 * Unit-тесты для MainScreenViewModel.
 */
class MainScreenViewModelTest
```

## `@DisplayName` (опционально)

JUnit 5 поддерживает `@DisplayName("...")` для читаемого имени в
IDE/отчётах. В проекте используется точечно (например, в
`AppSettingsDataStoreTest`, `ThemeIconViewModelTest`), но допустимо:

```kotlin
@DisplayName("Тесты для моделей настроек")
class AppSettingsDataStoreTest {
    @Test
    @DisplayName("AppTheme enum должен содержать все необходимые значения")
    fun appTheme_shouldContainAllValues() { ... }
}
```

Без `@DisplayName` имя теста — это имя метода (`snake_case`).
С `@DisplayName` — заголовок из аннотации. Выбирай одно из двух,
не дублируй.

## Что НЕ делать

- Не оборачивай `@Test` в try/catch «чтобы тест не падал» —
  это скрывает баги.
- Не делай `assertEquals(true, condition)` — пиши `assertTrue(condition)`.
- Не пиши `// Should be 1` над `assertEquals` — сообщение уже там.
- Не используй `!!` для распаковки результата — `as?` или
  `checkNotNull` + сообщение.
- Не создавай helper-методы «для красоты» — Given/When/Then-маркеры достаточны.
