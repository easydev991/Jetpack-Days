package com.dayscounter.ui.screens.events

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.dayscounter.BuildConfig
import com.dayscounter.R
import com.dayscounter.analytics.AnalyticsService
import com.dayscounter.data.preferences.ReviewCountersDataStore
import com.dayscounter.di.AppModule
import com.dayscounter.domain.model.SortOrder
import com.dayscounter.ui.viewmodel.ReviewTriggerDependencies

/**
 * Review-зависимости авто-запроса оценки, собираются один раз: фабрика VM в
 * Compose вызывается на каждой рекомпозиции, а зависимые объекты тяжёлые
 * (DataStore, лаунчер). В github-флейворе (`RUSTORE_FEATURES = false`)
 * возвращает null — review-фича выключена.
 */
@Composable
internal fun rememberReviewDependencies(
    context: Context,
    analyticsService: AnalyticsService,
    counters: ReviewCountersDataStore
): ReviewTriggerDependencies? =
    remember(context, counters) {
        if (BuildConfig.RUSTORE_FEATURES) {
            ReviewTriggerDependencies(
                counters = counters,
                // Лаунчер flavor-зависим (rustore — RuStore SDK, github — no-op);
                // в github-флейворе сюда не доходим, но фабрика общая
                flowLauncher = AppModule.createReviewFlowLauncher(context.applicationContext),
                isReviewEnabled = BuildConfig.RUSTORE_FEATURES,
                analytics = analyticsService
            )
        } else {
            null
        }
    }

/**
 * Меню сортировки.
 */
@Composable
internal fun SortMenu(
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    onSortClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = {
                onSortClick()
                expanded = true
            }
        ) {
            val sortIconRes =
                if (sortOrder == SortOrder.ASCENDING) {
                    R.drawable.sort_24px
                } else {
                    R.drawable.sort_24px_desc
                }
            Icon(
                painter = painterResource(sortIconRes),
                contentDescription = stringResource(R.string.sort)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.old_first)) },
                onClick = {
                    onSortOrderChange(SortOrder.ASCENDING)
                    expanded = false
                },
                trailingIcon = {
                    if (sortOrder == SortOrder.ASCENDING) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.new_first)) },
                onClick = {
                    onSortOrderChange(SortOrder.DESCENDING)
                    expanded = false
                },
                trailingIcon = {
                    if (sortOrder == SortOrder.DESCENDING) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    }
}

/**
 * Контент с пустым списком.
 */
@Composable
internal fun EmptyContent(paddingValues: PaddingValues = PaddingValues()) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(dimensionResource(R.dimen.spacing_large)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.what_should_we_remember),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.spacing_regular)))

        Text(
            text = stringResource(R.string.create_your_first_item),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Контент с пустым результатом поиска.
 */
@Composable
internal fun EmptySearchContent(paddingValues: PaddingValues = PaddingValues()) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(dimensionResource(R.dimen.spacing_large)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.no_results_found),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(dimensionResource(R.dimen.spacing_regular)))

        Text(
            text = stringResource(R.string.try_different_search_terms),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Контент при загрузке.
 */
@Composable
internal fun LoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Контент при ошибке.
 */
@Composable
internal fun ErrorContent(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .padding(dimensionResource(R.dimen.spacing_large)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Поле поиска для фильтрации списка записей.
 *
 * Использует `SearchBarDefaults.InputField` с `TextFieldState`/`SearchBarState` (новый API
 * material3) без обёртки `SearchBar`: показ/скрытие поля управляется отдельным
 * `AnimatedVisibility` в [ScreenBody], развёрнутый экран результатов не композируется.
 * `trailingIcon` (крестик очистки) отрисовывается через слот
 * `SearchBarDefaults.InputField.trailingIcon`.
 *
 * Состояние текста живёт в ViewModel как `String`: [textFieldState] синхронизируется с ним
 * в обе стороны (ввод → VM через snapshotFlow; внешний сброс → поле через guard в LaunchedEffect).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchField(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchBarState = rememberSearchBarState()
    val textFieldState = rememberTextFieldState(searchQuery)

    // ввод пользователя → ViewModel
    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collect { onSearchQueryChange(it) }
    }
    // внешний сброс (например, очистка) → поле; guard исключает цикл синхронизации
    LaunchedEffect(searchQuery) {
        if (textFieldState.text.toString() != searchQuery) {
            textFieldState.edit { replace(0, length, searchQuery) }
        }
    }

    // Обёртка SearchBar не используется: в state-based API она гасит клавиатуру (ждётся переход
    // в развёрнутый экран результатов, которого здесь нет). Поле рисуется само, Surface даёт
    // форму и фон как у SearchBar.
    Surface(
        shape = SearchBarDefaults.inputFieldShape,
        color = SearchBarDefaults.colors().containerColor,
        modifier = modifier
    ) {
        SearchBarDefaults.InputField(
            textFieldState = textFieldState,
            searchBarState = searchBarState,
            onSearch = { },
            placeholder = { Text(stringResource(R.string.search)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.search)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
