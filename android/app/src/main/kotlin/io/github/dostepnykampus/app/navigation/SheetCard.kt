/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import io.github.dostepnykampus.app.navigation.sheet.LocalSheetPadding
import io.github.dostepnykampus.app.navigation.sheet.SheetState
import io.github.dostepnykampus.app.navigation.sheet.cardMode
import io.github.dostepnykampus.app.navigation.sheet.currentCardWindow
import io.github.dostepnykampus.feature.map.building.CardMode
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import kotlinx.coroutines.flow.first

/**
 * Karta V2 w arkuszu: tryb [mode], „Wstecz” w górnym pasku pełnego ekranu [onBack], „Zamknij” w nagłówku [onClose],
 * przewijanie treści [scroll] i rozwinięcie niskiej karty [onExpand]. [isRising]: niska karta jedzie w górę albo stoi
 * wyżej, a [mode] to już tryb rozwiniętej.
 *
 * Wymagania: US2.8
 */
internal data class SheetCard(
    val mode: CardMode,
    val onBack: () -> Unit,
    val onClose: () -> Unit,
    val scroll: LazyStaggeredGridState,
    val onExpand: () -> Unit = {},
    val isRising: Boolean = false,
)

/**
 * Karta V2: `Direct`, gdy okno go wymaga albo V2 otwarto od razu na pełnym ekranie, inaczej tryb z rozwinięcia
 * arkusza; „Wstecz” jak wstecz telefonu, „Zamknij” zamyka V2. Przewijanie treści startuje od grupy
 * [BuildingRoute.scroll] z przesunięciem [BuildingRoute.scrollOffset], także gdy treść dochodzi po pierwszej
 * klatce, i wraca na początek, gdy arkusz stanie niżej niż na całym oknie. Karta schodząca z ekranu zostawia
 * nawigatorowi swoją wysokość i przewinięcie ([keepCard]).
 *
 * Wymagania: NFR-19, US2.8, US2.9, NFR-15
 */
@Composable
internal fun AppNavigator.sheetCard(): SheetCard {
    val window = currentCardWindow()
    val layout = LocalSheetPadding.current
    val sheet = SheetState(isExpanded = layout.isExpanded || layout.isRising)
    val route = current as? BuildingRoute
    val isDirect = window.cardMode() == CardMode.Direct || route?.isDirect == true
    val mode = if (isDirect) CardMode.Direct else sheet.cardMode(window.fit)
    val back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
    val start = route?.scroll ?: 0
    val offset = route?.scrollOffset ?: 0
    val scroll =
        rememberLazyStaggeredGridState(
            initialFirstVisibleItemIndex = start,
            initialFirstVisibleItemScrollOffset = offset,
        )
    LaunchedEffect(scroll) { scroll.scrollToOnceContentReaches(item = start, offset = offset) }
    LaunchedEffect(layout.isFull) { if (!layout.isFull) scroll.animateScrollToItem(0) }
    KeepCardOnLeave(route = route, isExpanded = layout.isExpanded, scroll = scroll)
    return SheetCard(
        mode = mode,
        onBack = back::onBackPressed,
        onClose = { back() },
        scroll = scroll,
        onExpand = layout.onExpand,
        isRising = layout.isRising && !layout.isExpanded,
    )
}

private suspend fun LazyStaggeredGridState.scrollToOnceContentReaches(item: Int, offset: Int) {
    var isUserScroll = false
    while (!isUserScroll && !isAt(item, offset)) {
        val count =
            snapshotFlow { if (isScrollInProgress) -1 else layoutInfo.totalItemsCount }.first { it == -1 || it > item }
        isUserScroll = count == -1
        if (!isUserScroll) {
            scrollToItem(index = item, scrollOffset = offset)
            if (!isAt(item, offset)) {
                snapshotFlow { isScrollInProgress || layoutInfo.totalItemsCount != count }.first { it }
                isUserScroll = isScrollInProgress
            }
        }
    }
}

private fun LazyStaggeredGridState.isAt(item: Int, offset: Int): Boolean =
    firstVisibleItemIndex == item && firstVisibleItemScrollOffset == offset

@Composable
private fun AppNavigator.KeepCardOnLeave(route: BuildingRoute?, isExpanded: Boolean, scroll: LazyStaggeredGridState) {
    val isExpandedNow by rememberUpdatedState(isExpanded)
    DisposableEffect(route) {
        onDispose {
            val kept =
                route?.copy(
                    isExpanded = isExpandedNow,
                    scroll = scroll.firstVisibleItemIndex,
                    scrollOffset = scroll.firstVisibleItemScrollOffset,
                )
            kept?.let { keepCard(it) }
        }
    }
}
