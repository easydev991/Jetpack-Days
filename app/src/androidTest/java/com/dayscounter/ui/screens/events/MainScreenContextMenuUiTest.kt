package com.dayscounter.ui.screens.events

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpOffset
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.dayscounter.R
import com.dayscounter.domain.model.Item
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI-тесты состава контекстного меню записи на главном экране [ContextMenu].
 *
 * Проверяет контракт: открытое меню содержит ровно два пункта —
 * «Изменить» и «Удалить» (пункт «Открыть» отсутствует).
 */
@RunWith(AndroidJUnit4::class)
class MainScreenContextMenuUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val editMenuText = context.getString(R.string.context_menu_edit)
    private val deleteMenuText = context.getString(R.string.context_menu_delete)

    /** Рендерит [ContextMenu] с тестовой записью. */
    private fun setContextMenuContent(
        onEditClick: (Long) -> Unit = {},
        onDeleteClick: (Item) -> Unit = {}
    ) {
        composeTestRule.setContent {
            com.dayscounter.ui.theme.JetpackDaysTheme {
                ContextMenu(
                    params =
                        ContextMenuParams(
                            item = Item(title = "Запись для проверки меню", timestamp = 0L),
                            menuOffset = DpOffset.Zero,
                            onDismiss = {},
                            onEditClick = onEditClick,
                            onDeleteClick = onDeleteClick
                        )
                )
            }
        }
    }

    @Test
    fun context_menu_shows_only_edit_and_delete_items() {
        // Given: открытое контекстное меню записи
        setContextMenuContent()

        // Then: пункты «Изменить» и «Удалить» отображаются
        composeTestRule
            .onNodeWithText(editMenuText)
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithText(deleteMenuText)
            .assertIsDisplayed()

        // Then: кликабельных пунктов в меню ровно два —
        // появление третьего (возвращённый пункт «Открыть») ловится здесь
        composeTestRule
            .onAllNodes(hasClickAction())
            .assertCountEquals(2)
    }

    @Test
    fun context_menu_edit_item_click_calls_on_edit_click() {
        // Given: открытое меню с фиксацией вызова «Изменить»
        var editInvocationCount = 0
        setContextMenuContent(onEditClick = { editInvocationCount += 1 })

        // When: тап по пункту «Изменить»
        composeTestRule
            .onNodeWithText(editMenuText)
            .performClick()

        // Then: колбэк редактирования вызван ровно один раз
        composeTestRule.runOnIdle {
            org.junit.Assert.assertEquals(
                "onEditClick должен вызываться ровно один раз после клика по пункту «Изменить»",
                1,
                editInvocationCount
            )
        }
    }

    @Test
    fun context_menu_delete_item_click_calls_on_delete_click() {
        // Given: открытое меню с фиксацией вызова «Удалить»
        var deleteInvocationCount = 0
        setContextMenuContent(onDeleteClick = { deleteInvocationCount += 1 })

        // When: тап по пункту «Удалить»
        composeTestRule
            .onNodeWithText(deleteMenuText)
            .performClick()

        // Then: колбэк удаления вызван ровно один раз
        composeTestRule.runOnIdle {
            org.junit.Assert.assertEquals(
                "onDeleteClick должен вызываться ровно один раз после клика по пункту «Удалить»",
                1,
                deleteInvocationCount
            )
        }
    }
}
