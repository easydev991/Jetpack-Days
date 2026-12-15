package com.dayscounter.ui.screens.events

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dayscounter.R
import com.dayscounter.analytics.AnalyticsService
import com.dayscounter.analytics.NoopAnalyticsProvider
import com.dayscounter.data.database.DaysDatabase
import com.dayscounter.data.database.entity.ItemEntity
import com.dayscounter.domain.model.DisplayOption
import com.dayscounter.ui.screens.root.RootScreen
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI-тест сценария «Тап открывает запись» (main-screen-context-menu):
 * обычный тап по строке списка главного экрана открывает экран деталей
 * этой записи — независимо от контекстного меню долгого нажатия.
 *
 * Хarness — реальный [RootScreen] на локальной БД устройства: destinations
 * навигации приватны, поэтому маршрут проверяется по UI-исходу (кнопка
 * закрытия деталей + контент записи), а не по строке маршрута.
 *
 * Запуск: `make android-test ANDROID_TEST_FILTER=<FQN>` (нужен эмулятор).
 */
@RunWith(AndroidJUnit4::class)
class MainScreenItemTapNavigationUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private val analyticsService = AnalyticsService(providers = listOf(NoopAnalyticsProvider()))

    @Before
    fun seedItem() {
        runBlocking {
            DaysDatabase.getDatabase(context.applicationContext).itemDao().insertItem(
                ItemEntity(
                    id = 1L,
                    title = SEED_ITEM_TITLE,
                    details = "",
                    timestamp = System.currentTimeMillis(),
                    colorTag = null,
                    displayOption = DisplayOption.DAY.name
                )
            )
        }
    }

    @After
    fun cleanupItem() {
        runBlocking {
            // БД — process-wide синглтон: чистим целиком,
            // чтобы сид-строка не протекла в другие тесты прогона
            DaysDatabase.getDatabase(context.applicationContext).clearAllTables()
        }
    }

    @Test
    fun main_when_list_row_tapped_then_opens_item_detail_of_that_record() {
        // Given: корневой экран со сид-строкой в списке событий
        composeTestRule.setContent {
            RootScreen(analyticsService = analyticsService)
        }
        composeTestRule.waitForIdle()

        // When: обычный тап по строке списка
        composeTestRule
            .onNodeWithText(SEED_ITEM_TITLE)
            .performClick()

        // Then: открылся экран деталей (кнопка закрытия деталей) и он
        // показывает именно эту запись — ждём загрузку деталей, иначе
        // ассерт может сработать до ухода с списка
        composeTestRule.waitUntil(timeoutMillis = LOADING_TIMEOUT_MS) {
            composeTestRule
                .onAllNodesWithText(context.getString(R.string.loading))
                .fetchSemanticsNodes()
                .isEmpty()
        }
        composeTestRule
            .onNodeWithContentDescription(context.getString(R.string.close))
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(SEED_ITEM_TITLE)
            .assertIsDisplayed()
    }

    private companion object {
        const val SEED_ITEM_TITLE = "SeedItem"
        const val LOADING_TIMEOUT_MS = 5_000L
    }
}
