package com.dayscounter.ui.screens.events

import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dayscounter.MainActivity
import com.dayscounter.R
import com.dayscounter.data.database.DaysDatabase
import com.dayscounter.data.database.dao.ItemDao
import com.dayscounter.data.database.entity.ItemEntity
import com.dayscounter.domain.model.DisplayOption
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneId

/**
 * UI-тесты для V2: видимость [androidx.compose.material3.SearchBar] на главном экране
 * в зависимости от количества элементов и активного поискового запроса.
 *
 * Удаление элементов выполняется через DAO напрямую, чтобы не зависеть от long-press +
 * контекстного меню (этот путь покрывается ручным прогоном).
 *
 * Селектор поля — `contentDescription` leadingIcon (`R.string.search`): нода присутствует
 * только когда родительский [androidx.compose.animation.AnimatedVisibility] имеет
 * `visible = true`, что и проверяется.
 */
@RunWith(AndroidJUnit4::class)
class MainScreenSearchVisibilityUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var dao: ItemDao

    private val searchDescription: String
        get() = context.getString(R.string.search)

    private val closeDescription: String
        get() = context.getString(R.string.close)

    @Before
    fun setUp() {
        runBlocking {
            dao = DaysDatabase.getDatabase(context.applicationContext).itemDao()
            dao.deleteAllItems()
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            dao.deleteAllItems()
        }
    }

    @Test
    fun when_items_count_4_then_search_field_not_displayed() {
        runBlocking { insertItems(4) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertDoesNotExist()
    }

    @Test
    fun when_items_count_5_then_search_field_displayed() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()
    }

    @Test
    fun given_five_items_when_tap_search_field_then_keyboard_shown() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        tapSearchFieldAndWaitIme()
    }

    @Test
    fun when_items_count_drops_from_5_to_4_then_search_field_animates_out() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()

        runBlocking { deleteFirstItem() }

        composeTestRule.waitUntil(timeoutMillis = 1000) {
            composeTestRule
                .onAllNodesWithContentDescription(searchDescription)
                .fetchSemanticsNodes()
                .isEmpty()
        }
    }

    @Test
    fun when_user_typed_query_with_3_items_then_search_field_stays_visible() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        // Вводим запрос при 5 элементах: поле видно через ветку itemsCount >= MIN_ITEMS_FOR_SEARCH.
        // "Item" матчит все заголовки, после удаления 2 элементов останется 3.
        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .performTextInput("Item")

        runBlocking { deleteFirstItem() }
        runBlocking { deleteFirstItem() }
        composeTestRule.waitForIdle()

        // Поле остаётся видимым благодаря ветке searchQuery.isNotEmpty().
        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()
    }

    @Test
    fun when_user_clears_query_with_4_items_then_search_field_animates_out() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .performTextInput("Item")

        // 5 -> 4, query не пуст, поле остаётся.
        runBlocking { deleteFirstItem() }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()

        // Очищаем запрос через Close-кнопку: 4 + "" -> поле должно уйти.
        composeTestRule
            .onNodeWithContentDescription(closeDescription)
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = 1000) {
            composeTestRule
                .onAllNodesWithContentDescription(searchDescription)
                .fetchSemanticsNodes()
                .isEmpty()
        }
    }

    @Test
    fun when_search_query_empty_then_clear_button_not_displayed() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithContentDescription(closeDescription)
            .assertDoesNotExist()
    }

    @Test
    fun when_device_rotates_then_search_field_remains_displayed() {
        runBlocking { insertItems(5) }
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()

        // После rotation SearchField остаётся видимым (Activity recreate, state сохраняется).
        val activity = composeTestRule.activity
        val originalOrientation = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertIsDisplayed()

        // R5: клик по SearchField после rotation не падает — BasicTextField остаётся кликабельным.
        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .performClick()

        activity.requestedOrientation = originalOrientation
    }

    @Test
    fun when_scroll_up_in_long_list_then_search_field_collapses() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        val expandedHeight = collapsibleSearchFieldHeight()
        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        val collapsedHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should collapse on scroll up. Expanded: $expandedHeight, collapsed: $collapsedHeight",
            collapsedHeight < expandedHeight
        )
    }

    @Test
    fun when_scroll_down_after_collapse_then_search_field_expands() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        swipeVertically(upward = true)
        composeTestRule.waitForIdle()
        val collapsedHeight = collapsibleSearchFieldHeight()

        swipeVertically(upward = false)
        composeTestRule.waitForIdle()
        val reExpandedHeight = collapsibleSearchFieldHeight()

        assertTrue(
            "CollapsibleSearchField should re-expand on scroll down. Collapsed: $collapsedHeight, re-expanded: $reExpandedHeight",
            reExpandedHeight > collapsedHeight
        )
    }

    @Test
    fun when_short_scroll_up_then_search_field_partially_collapsed() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        val expandedHeight = collapsibleSearchFieldHeight()
        // Короткий swipe вверх: SearchField сворачивается частично (no-snap первой итерации).
        swipeVertically(upward = true, fraction = 0.2f)
        composeTestRule.waitForIdle()

        val afterSwipeHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should partially collapse. Expanded: $expandedHeight, after: $afterSwipeHeight",
            afterSwipeHeight in 0f..expandedHeight && afterSwipeHeight < expandedHeight
        )
    }

    @Test
    fun when_search_query_active_then_scroll_does_not_collapse_search_field() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        val expandedHeight = collapsibleSearchFieldHeight()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .performTextInput("Item")
        composeTestRule.waitForIdle()

        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        val afterScrollHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should stay visible when search query is active. Initial: $expandedHeight, after: $afterScrollHeight",
            afterScrollHeight >= expandedHeight * 0.9f
        )
    }

    @Test
    fun when_keyboard_visible_and_query_empty_then_scroll_does_not_collapse_search_field() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        tapSearchFieldAndWaitIme()

        val expandedHeight = collapsibleSearchFieldHeight()

        // Регрессия: при видимой клавиатуре swipe не должен сворачивать поле
        // даже с пустым запросом.
        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        val afterScrollHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should stay expanded while IME visible. Expanded: $expandedHeight, after: $afterScrollHeight",
            afterScrollHeight >= expandedHeight * 0.9f
        )
    }

    @Test
    fun when_keyboard_visible_and_query_non_empty_then_scroll_does_not_collapse_search_field() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        tapSearchFieldAndWaitIme()

        val expandedHeight = collapsibleSearchFieldHeight()

        // Pin: guard по непустому запросу уже блокирует сворачивание
        // даже при открытой клавиатуре.
        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .performTextInput("Item")
        composeTestRule.waitForIdle()

        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        val afterScrollHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should not collapse with query typed. Expanded: $expandedHeight, after: $afterScrollHeight",
            afterScrollHeight >= expandedHeight * 0.9f
        )
    }

    @Test
    fun when_keyboard_hidden_then_scroll_collapses_search_field() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        val expandedHeight = collapsibleSearchFieldHeight()

        tapSearchFieldAndWaitIme()

        hideImeAndWaitHidden()
        composeTestRule.waitForIdle()

        // Pin: после скрытия клавиатуры сворачивание снова работает.
        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        val collapsedHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should collapse after keyboard is hidden. Expanded: $expandedHeight, collapsed: $collapsedHeight",
            collapsedHeight < expandedHeight
        )
    }

    @Test
    fun when_keyboard_shown_on_partially_collapsed_field_then_field_expands() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        val expandedHeight = collapsibleSearchFieldHeight()

        // Короткий свайп: поле остаётся ЧАСТИЧНО видимым (длинный свайп сворачивает
        // его полностью, в 0px, и таповать будет не по чему).
        swipeVertically(upward = true, fraction = 0.04f)
        composeTestRule.waitForIdle()
        val collapsedHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "Precondition: field should be partially collapsed. Expanded: $expandedHeight, collapsed: $collapsedHeight",
            collapsedHeight in 1f..<expandedHeight
        )

        // Тап по ВИДИМОЙ части поля: у testTag-Box высота равна видимой части
        // (collapse реализован сдвигом вверх + clipToBounds), тап в центр этой
        // ноды гарантированно попадает в поле. Поле поднимает клавиатуру и
        // авто-разворачивается (решение владельца от 20.12.2026) — «застревания»
        // частичного collapse нет.
        composeTestRule
            .onNodeWithTag("collapsibleSearchField")
            .performTouchInput { click() }
        waitImeVisible()
        composeTestRule.waitForIdle()

        val afterTapHeight = collapsibleSearchFieldHeight()
        assertTrue(
            "CollapsibleSearchField should expand when keyboard is shown. Expanded: $expandedHeight, after tap: $afterTapHeight",
            afterTapHeight >= expandedHeight * 0.9f
        )
    }

    @Test
    fun when_keyboard_hidden_then_search_field_loses_focus() {
        runBlocking { insertItems(30) }
        composeTestRule.waitForIdle()

        // Activity пересоздаётся между тестами, но IME-хвост предыдущего теста
        // ещё догоняет: тап посреди анимации скрытия отменяет show, и insets
        // остаются устаревшими. Гасим IME и ждём стабильно скрытого состояния.
        hideImeAndWaitHidden()
        // Длиннее IME-анимации (~300мс, от шкал аниматора не зависит).
        SystemClock.sleep(1000)
        composeTestRule.waitForIdle()

        tapSearchFieldAndWaitIme()

        hideImeAndWaitHidden()
        composeTestRule.waitForIdle()

        // Фокус снимается из LaunchedEffect(imeVisible) — он асинхронен к
        // ViewCompat-insets: в полном прогоне класса insets-событие иногда
        // диспатчится раньше, поэтому ждём снятие фокуса явно.
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule
                .onAllNodes(hasSetTextAction())
                .fetchSemanticsNodes()
                .all { !it.config.getOrElse(SemanticsProperties.Focused) { false } }
        }

        // Решение владельца от 20.12.2026: при скрытии IME фокус снимается —
        // курсор не мигает в поле без возможности набора.
        composeTestRule
            .onNode(hasSetTextAction())
            .assertIsNotFocused()
    }

    @Test
    fun when_items_below_threshold_then_scroll_does_not_affect_search_field() {
        runBlocking { insertItems(4) }
        composeTestRule.waitForIdle()

        // SearchField скрыт по порогу — leading-icon отсутствует.
        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertDoesNotExist()

        // Скролл не должен приводить к NPE / падению теста.
        swipeVertically(upward = true)
        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithContentDescription(searchDescription)
            .assertDoesNotExist()
    }

    /** Реальный тап по полю поиска (не performClick): фокус и IME разворачиваются через pointer-input поля, затем ожидание видимой клавиатуры. */
    private fun tapSearchFieldAndWaitIme() {
        composeTestRule
            .onNode(hasSetTextAction())
            .performTouchInput { click() }
        waitImeVisible()
    }

    /** Программное скрытие IME (Espresso/UiDevice недоступны в androidTest-класспате) с ожиданием фактически скрытого состояния. */
    private fun hideImeAndWaitHidden() {
        composeTestRule.activityRule.scenario.onActivity { activity ->
            WindowCompat
                .getInsetsController(activity.window, activity.window.decorView)
                .hide(WindowInsetsCompat.Type.ime())
        }
        waitImeHidden()
    }

    /** Ожидание видимой клавиатуры по ViewCompat-insets (единая точка таймаута). */
    private fun waitImeVisible() {
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            ViewCompat
                .getRootWindowInsets(composeTestRule.activity.window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
        }
    }

    /** Ожидание скрытой клавиатуры по ViewCompat-insets (единая точка таймаута). */
    private fun waitImeHidden() {
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            ViewCompat
                .getRootWindowInsets(composeTestRule.activity.window.decorView)
                ?.isVisible(WindowInsetsCompat.Type.ime()) != true
        }
    }

    private fun collapsibleSearchFieldHeight(): Float =
        composeTestRule
            .onNodeWithTag("collapsibleSearchField")
            .fetchSemanticsNode()
            .boundsInRoot.height

    private fun swipeVertically(
        upward: Boolean,
        fraction: Float = 0.5f
    ) {
        val root = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        val centerX = (root.left + root.right) / 2
        val height = root.bottom - root.top
        val midY = (root.top + root.bottom) / 2
        val swipeDistance = height * fraction
        val startY: Float
        val endY: Float
        if (upward) {
            startY = midY + swipeDistance / 2
            endY = midY - swipeDistance / 2
        } else {
            startY = midY - swipeDistance / 2
            endY = midY + swipeDistance / 2
        }
        composeTestRule.onRoot().performTouchInput {
            swipe(Offset(centerX, startY), Offset(centerX, endY))
        }
    }

    private suspend fun insertItems(count: Int) {
        val timestamp =
            LocalDate
                .of(2026, 7, 26)
                .atTime(9, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        repeat(count) { index ->
            dao.insertItem(
                ItemEntity(
                    title = "Item ${index + 1}",
                    details = "",
                    timestamp = timestamp,
                    colorTag = null,
                    displayOption = DisplayOption.DAY.name
                )
            )
        }
    }

    private suspend fun deleteFirstItem() {
        val first = dao.getAllItems().first().firstOrNull() ?: return
        dao.deleteItem(first)
    }
}
