package com.dayscounter.tools

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dayscounter.data.database.DaysDatabase
import com.dayscounter.di.AppModule
import com.dayscounter.domain.model.Item
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit
import kotlin.random.Random

/**
 * Предзаполнение БД debug-приложения демо-записями для ручных тестов
 * (инфраструктурный тул, не регрессионный тест). Запуск — только явно:
 * `make seed-demo-db`; удаление — кнопка «Очистить данные» на экране «Ещё».
 *
 * Guard-аргумент `seedDemo=true` обязателен: без него (обычный `make android-test`)
 * тест скипается через [assumeTrue] и БД не трогает.
 *
 * Запуск вручную (не через connected-задачу Gradle — она стирает данные приложения):
 * ```
 * adb install -r app/build/outputs/apk/androidTest/github/debug/app-github-debug-androidTest.apk
 * adb shell am instrument -w -e class com.dayscounter.tools.DemoDataSeederTest \
 *   -e seedDemo true com.dayscounter.test/androidx.test.runner.AndroidJUnitRunner
 * adb uninstall com.dayscounter.test
 * ```
 */
@RunWith(AndroidJUnit4::class)
class DemoDataSeederTest {
    @Test
    fun givenEmptyDatabaseAndSeedDemoArgument_whenRun_thenDemoItemsInserted() {
        assumeTrue(
            "Тул запускается только через make seed-demo-db (аргумент seedDemo=true)",
            InstrumentationRegistry.getArguments().getString(ARG_SEED_DEMO) == "true"
        )

        val repository =
            AppModule.createItemRepository(
                DaysDatabase.getDatabase(InstrumentationRegistry.getInstrumentation().targetContext)
            )

        runBlocking {
            check(repository.getItemsCount() == 0) {
                "БД не пуста — очистите данные на экране «Ещё» и повторите"
            }

            val now = System.currentTimeMillis()
            val random = Random(DEFAULT_SEED)
            repeat(DEFAULT_ITEMS) { index ->
                repository.insertItem(
                    Item(
                        title = "Демо запись ${index + 1}",
                        details = "Создана make seed-demo-db",
                        // От −12 лет до +10 лет от сегодня
                        timestamp = now + TimeUnit.DAYS.toMillis((index - DEFAULT_ITEMS / 2) * 730L),
                        colorTag = random.nextInt(0, 6)
                    )
                )
            }

            assertEquals(DEFAULT_ITEMS, repository.getItemsCount())
        }
    }

    private companion object {
        const val ARG_SEED_DEMO = "seedDemo"
        const val DEFAULT_SEED = 42
        const val DEFAULT_ITEMS = 12
    }
}
