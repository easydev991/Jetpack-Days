# Running Tests

Команды для запуска unit-тестов в JetpackDays (и androidTest —
для справки).

## `make test` — основной путь

```bash
make test
```

Под капотом:

```bash
./gradlew test$(FLAVOR_TITLE)DebugUnitTest --console=plain
python3 scripts/test_report.py
```

`scripts/test_report.py` читает XML-отчёты из
`app/build/test-results/` и печатает:
- Общую статистику (всего / успешных / упавших).
- Список упавших тестов с именами классов и методов.
- Per-class таблицу (сортировка по числу упавших).
- Exit code 0 при успехе, 1 при наличии упавших.

Это **предпочтительный** способ запуска для агента: одна команда,
человекочитаемый отчёт, exit code для CI.

## Прямой Gradle

> **Важно:** прямые gradle-вызовы мимо `make` не подцепляют
> `_ensure_secrets` — на чистом чекауте они упадут с
> «google-services.json not found». На чистом чекауте используй только
> `make test`; прямой gradle — после того как секреты уже подтянуты
> (например, после первого `make test` / `make build`). См. AGENTS.md.

```bash
# Все unit-тесты (без отчёта)
./gradlew test

# Один тестовый класс (имена задач flavor-aware после AGP 9;
# голый `test` — агрегатор, `--tests` не принимает)
./gradlew testGithubDebugUnitTest --tests "com.dayscounter.domain.usecase.CalculateDaysDifferenceUseCaseTest"

# По паттерну (Class содержит подстроку)
./gradlew testGithubDebugUnitTest --tests "*DaysDifferenceTest"

# Один тестовый метод
./gradlew testGithubDebugUnitTest --tests "com.dayscounter.domain.usecase.CalculateDaysDifferenceUseCaseTest.calculate_when_same_day_then_returns_today"

# Все тесты в пакете
./gradlew testGithubDebugUnitTest --tests "com.dayscounter.ui.viewmodel.*"

# Несколько классов
./gradlew testGithubDebugUnitTest --tests "com.dayscounter.domain.usecase.CalculateDaysDifferenceUseCaseTest" \
                 --tests "com.dayscounter.domain.usecase.FormatDaysTextUseCaseTest"
```

JUnit Platform понимает wildcard `*` как часть имени класса.
Gradle поддерживает `--tests` многократно.

## Фильтрация по тегу или группе

JUnit 5 поддерживает `@Tag("fast")` / `@Tag("slow")`. В проекте
не используется. Если введёшь — фильтр настраивается в
`app/build.gradle.kts` (у Gradle CLI нет флага `--groups`):

```kotlin
tasks.withType<Test>().configureEach {
    useJUnitPlatform {
        includeTags("fast")    // или excludeTags("slow")
    }
}
```

## Интеграционные тесты (`androidTest/`)

Требуют устройство или эмулятор:

```bash
make android-test              # запуск
make android-test-report       # открыть HTML-отчёт в браузере
```

Внутри:

```bash
./gradlew connected$(FLAVOR_TITLE)DebugAndroidTest --console=plain
python3 scripts/android_test_report.py
```

Для запуска через CI/агента — нужен запущенный эмулятор или
подключённое устройство.

## Полная проверка

```bash
make check
```

Build + test.

## Где Gradle кладёт результаты

```
app/build/reports/tests/testGithubDebugUnitTest/index.html   # HTML-отчёт
app/build/test-results/testGithubDebugUnitTest/*.xml        # XML для test_report.py
app/build/reports/tests/testGithubDebugUnitTest/classes/    # детали по классам
```

Имена задач flavor-aware (AGP 9): `testDebugUnitTest` не существует.
Для `FLAVOR=rustore` это `testRustoreDebugUnitTest`, шаблон —
`test$(FLAVOR_TITLE)DebugUnitTest`.

`test_report.py` читает именно XML из `app/build/test-results/`.

## Типичные проблемы и их решение

### Тест не нашёлся класс

```bash
# Проверь, что компилируется (имена задач flavor-aware после AGP 9)
./gradlew compileGithubDebugUnitTestKotlin
```

### Gradle кэш не подхватил изменения в тестах

```bash
./gradlew clean test
```

### Падает `UncompletedCoroutinesError`

Забыл `advanceUntilIdle()` или `Dispatchers.resetMain()` в тесте.
См. `references/viewmodel-testing.md`.

### `android.util.Log` runtime exception в unit-тесте

ViewModel использует `Logger` напрямую. Замени на `NoOpLogger()` в
тесте.

### Случайные провалы (flaky)

Скорее всего, тест зависит от времени или порядка выполнения.
См. `references/use-cases.md` (Clock.fixed) и `references/fakes.md`
(MutableStateFlow вместо `flowOf`).

## Советы для CI

- Основной путь — `make test`: он подцепляет секреты
  (`_ensure_secrets`) и уже включает нужные флаги для CI
  (`--console=plain` и т.п.).
- Прямой gradle-вызов в CI допустим только после того, как секреты
  уже подтянуты (см. предупреждение в разделе «Прямой Gradle»); для
  flavor-aware прогона используйте конкретную задачу
  (`testGithubDebugUnitTest`), голый `test` — агрегатор без `--tests`:

  ```bash
  ./gradlew testGithubDebugUnitTest --no-daemon --console=plain
  ```
