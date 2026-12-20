package com.dayscounter.ui.screens.events

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import com.dayscounter.R
import com.dayscounter.analytics.AnalyticsEvent
import com.dayscounter.analytics.UserActionType
import com.dayscounter.domain.model.Item
import com.dayscounter.domain.model.SortOrder
import com.dayscounter.ui.viewmodel.MainScreenState

/**
 * Состояние Scaffold главного экрана.
 */
internal data class MainScreenScaffoldState(
    val uiState: MainScreenState,
    val searchQuery: String,
    val sortOrder: SortOrder,
    val itemsCount: Int,
    val listState: LazyListState,
    val availableColorTags: List<Int>,
    val selectedColorTag: Int?
)

/**
 * Nested-scroll connection, растящий collapse поисковой строки при свайпе вверх
 * и возвращающий его при свайпе вниз. Пока активен поиск (`searchQuery` не пуст)
 * или видима клавиатура ([imeVisible]), возвращает [Offset.Zero] — поле не должно
 * уезжать во время набора текста. Guard морозит collapse в обе стороны; при IME
 * это не мешает: collapse сбрасывается в 0 при появлении клавиатуры
 * (см. [MainScreenScaffold]), поэтому поле всегда развёрнуто.
 *
 * [searchFieldHeightPx] нужен для клампа: collapse не превышает реальную высоту поля.
 */
@Composable
private fun rememberSearchBarCollapseConnection(
    collapseState: MutableFloatState,
    searchFieldHeightPx: Int,
    searchQuery: String,
    imeVisible: Boolean
): NestedScrollConnection =
    remember(searchFieldHeightPx, searchQuery, imeVisible) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                @Suppress("UNUSED_PARAMETER") source: NestedScrollSource
            ): Offset {
                if (searchQuery.isNotEmpty() || imeVisible) return Offset.Zero
                // swipe up → available.y<0; вычитаем, чтобы растить collapse.
                val newOffset =
                    (collapseState.floatValue - available.y)
                        .coerceIn(0f, searchFieldHeightPx.toFloat())
                val consumedY = newOffset - collapseState.floatValue
                collapseState.floatValue = newOffset
                return Offset(0f, consumedY)
            }
        }
    }

/**
 * Scaffold экрана со списком, шапкой и FAB.
 */
@Composable
internal fun MainScreenScaffold(
    state: MainScreenScaffoldState,
    params: MainScreenParams,
    modifier: Modifier
) {
    var searchFieldHeightPx by remember { mutableIntStateOf(0) }
    val searchBarCollapsePx = rememberSaveable { mutableFloatStateOf(0f) }
    val imeVisible = WindowInsets.isImeVisible
    // Решение владельца от 20.12.2026 (ревью круг 2): при появлении IME поле
    // авто-разворачивается (сброс collapse — снап маскируется анимацией клавиатуры),
    // при скрытии IME фокус снимается — иначе курсор мигает в поле без набора.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(imeVisible) {
        if (imeVisible) {
            searchBarCollapsePx.floatValue = 0f
        } else {
            // clearFocus снимает фокус во всём окне, а не только у поиска: ок, пока
            // поле — единственный текстовый ввод на экране (диалоги — отдельные окна).
            focusManager.clearFocus()
        }
    }
    val nestedScrollConnection =
        rememberSearchBarCollapseConnection(
            collapseState = searchBarCollapsePx,
            searchFieldHeightPx = searchFieldHeightPx,
            searchQuery = state.searchQuery,
            imeVisible = imeVisible
        )
    Scaffold(
        modifier = modifier.fillMaxSize().nestedScroll(nestedScrollConnection),
        contentWindowInsets =
            WindowInsets
                .safeDrawing
                .only(WindowInsetsSides.Horizontal),
        topBar = {
            ScreenHeader(
                state =
                    MainScreenTopBarState(
                        itemsCount = state.itemsCount,
                        sortOrder = state.sortOrder,
                        searchQuery = state.searchQuery,
                        onSearchQueryChange = { params.viewModel.updateSearchQuery(it) },
                        onSortClick = {
                            params.analyticsService.log(AnalyticsEvent.UserAction(UserActionType.SORT))
                        },
                        onSortOrderChange = { newSortOrder ->
                            params.viewModel.updateSortOrder(newSortOrder)
                        },
                        availableColorTags = state.availableColorTags,
                        selectedColorTag = state.selectedColorTag,
                        onFilterClick = {
                            params.analyticsService.log(AnalyticsEvent.UserAction(UserActionType.OPEN_FILTER))
                            params.viewModel.toggleFilterDialog()
                        }
                    )
            )
        },
        floatingActionButton = { MainScreenFab(onCreateClick = params.onCreateClick) }
    ) { paddingValues ->
        ScreenBody(
            paddingValues = paddingValues,
            state =
                MainScreenContentState(
                    uiState = state.uiState,
                    searchQuery = state.searchQuery,
                    itemsCount = state.itemsCount,
                    onSearchQueryChange = { params.viewModel.updateSearchQuery(it) },
                    onSearchFieldHeightPxChange = { searchFieldHeightPx = it },
                    searchBarCollapsePx = searchBarCollapsePx.floatValue,
                    listState = state.listState,
                    getFormattedDaysForItemUseCase = params.getFormattedDaysForItemUseCase,
                    onItemClick = params.onItemClick,
                    onEditClick = params.onEditClick,
                    viewModel = params.viewModel
                )
        )
    }
}

/**
 * FAB создания новой записи.
 */
@Composable
private fun MainScreenFab(onCreateClick: () -> Unit) {
    FloatingActionButton(onClick = onCreateClick) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = stringResource(R.string.add_item)
        )
    }
}

/**
 * Состояние диалогов главного экрана.
 */
internal data class MainScreenDialogsState(
    val showDeleteDialog: Item?,
    val showFilterDialog: Boolean,
    val availableColorTags: List<Int>,
    val selectedColorTag: Int?,
    val onDeleteConfirm: () -> Unit,
    val onDeleteCancel: () -> Unit,
    val onFilterApply: (Int?) -> Unit,
    val onFilterDismiss: () -> Unit
)

/**
 * Диалоги главного экрана (удаление и фильтр по цвету).
 */
@Composable
internal fun MainScreenDialogs(state: MainScreenDialogsState) {
    state.showDeleteDialog?.let { item ->
        DeleteDialog(
            item = item,
            onConfirm = state.onDeleteConfirm,
            onCancel = state.onDeleteCancel
        )
    }

    if (state.showFilterDialog) {
        ColorTagFilterDialog(
            availableColors = state.availableColorTags,
            currentFilter = state.selectedColorTag,
            onApply = state.onFilterApply,
            onDismiss = state.onFilterDismiss
        )
    }
}
