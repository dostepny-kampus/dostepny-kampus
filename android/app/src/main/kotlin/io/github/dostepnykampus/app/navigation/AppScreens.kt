/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import io.github.dostepnykampus.app.navigation.sheet.LocalSheetPadding
import io.github.dostepnykampus.app.navigation.sheet.SheetState
import io.github.dostepnykampus.app.navigation.sheet.cardMode
import io.github.dostepnykampus.core.designsystem.layout.LayoutFit
import io.github.dostepnykampus.core.designsystem.layout.SheetKind
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.designsystem.layout.SideBarWidth
import io.github.dostepnykampus.core.designsystem.layout.WindowLayout
import io.github.dostepnykampus.core.designsystem.layout.currentWindowLayout
import io.github.dostepnykampus.core.designsystem.layout.hasSideNavigation
import io.github.dostepnykampus.core.designsystem.layout.placement
import io.github.dostepnykampus.core.model.Account
import io.github.dostepnykampus.core.model.StaffRole
import io.github.dostepnykampus.feature.capture.navigation.MarkingRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.quick.QuickReportActions
import io.github.dostepnykampus.feature.capture.quick.QuickReportScreen
import io.github.dostepnykampus.feature.help.HelpScreen
import io.github.dostepnykampus.feature.help.navigation.HelpRoute
import io.github.dostepnykampus.feature.inspection.navigation.CollectorMarkersRoute
import io.github.dostepnykampus.feature.inspection.navigation.ExportRoute
import io.github.dostepnykampus.feature.inspection.navigation.InvitationRoute
import io.github.dostepnykampus.feature.inspection.navigation.MarkersRoute
import io.github.dostepnykampus.feature.inspection.navigation.ProgressRoute
import io.github.dostepnykampus.feature.map.building.BuildingCardContent
import io.github.dostepnykampus.feature.map.building.BuildingCardUiState
import io.github.dostepnykampus.feature.map.building.BuildingCardViewModel
import io.github.dostepnykampus.feature.map.building.CardMode
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import io.github.dostepnykampus.feature.review.navigation.ReviewCheckRoute
import io.github.dostepnykampus.feature.review.navigation.ReviewCoverRoute
import io.github.dostepnykampus.feature.review.navigation.ReviewQueueRoute
import kotlinx.coroutines.flow.first
import kotlin.math.roundToInt

/** Tryb karty z trasy: `Large` przy dużej czcionce trybu [fit], inaczej `Expanded`. Wymagania: US2.9, NFR-20 */
internal fun cardModeFor(fit: LayoutFit): CardMode = if (fit.isLargeText) CardMode.Large else CardMode.Expanded

/** Bieżące okno aplikacji dla trybu karty V2: tryb układu [fit] i szerokość [widthDp]. */
internal data class CardWindow(val fit: LayoutFit, val widthDp: Int)

/**
 * Tryb karty V2 w oknie: `Direct` na cały ekran, `Expanded` z boku mapy, a od dołu jak [cardModeFor].
 *
 * Wymagania: NFR-51, NFR-22
 */
internal fun CardWindow.cardMode(): CardMode =
    when (placement) {
        SheetPlacement.Full -> CardMode.Direct
        SheetPlacement.Side -> CardMode.Expanded
        SheetPlacement.Bottom -> cardModeFor(fit)
    }

/**
 * Sposób pokazania karty V2 w oknie: z boku, gdy obok zostaje mapa szerokości co najmniej 320 dp, na cały ekran
 * w pozostałych oknach szerokich i niskich, a od dołu w wąskim wysokim oknie, także przy dużej czcionce. Mapa ma
 * szerokość okna bez paska nawigacji z boku.
 *
 * Wymagania: NFR-51, NFR-22, NFR-20
 */
internal val CardWindow.placement: SheetPlacement
    get() {
        val width = widthDp.dp
        val bar = if (hasSideNavigation(windowWidth = width, fit = fit)) SideBarWidth else 0.dp
        return WindowLayout(fit = fit, width = width, height = 0.dp, mapWidth = width - bar).placement(SheetKind.Card)
    }

/** Bieżące okno z kompozycji, więc tryb karty idzie za obrotem i zmianą czcionki w trakcie (UI-05). */
@Composable
@ReadOnlyComposable
internal fun currentCardWindow(): CardWindow {
    val window = currentWindowLayout()
    return CardWindow(window.fit, window.width.value.roundToInt())
}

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
    val scroll: ScrollState,
    val onExpand: () -> Unit = {},
    val isRising: Boolean = false,
)

/**
 * Karta V2: `Direct`, gdy okno go wymaga albo V2 otwarto od razu na pełnym ekranie, inaczej tryb z rozwinięcia
 * arkusza; „Wstecz” jak wstecz telefonu, „Zamknij” zamyka V2. Przewijanie treści startuje od
 * [BuildingRoute.scroll], także gdy treść dochodzi po pierwszej klatce, i wraca na początek, gdy arkusz stanie niżej
 * niż na całym oknie. Karta schodząca
 * z ekranu zostawia nawigatorowi swoją wysokość i przewinięcie ([keepCard]).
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
    val scroll = rememberScrollState(initial = start)
    LaunchedEffect(scroll) { scroll.scrollToOnceContentReaches(target = start) }
    LaunchedEffect(layout.isFull) { if (!layout.isFull) scroll.animateScrollTo(0) }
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

private suspend fun ScrollState.scrollToOnceContentReaches(target: Int) {
    if (target == 0) return
    snapshotFlow { isScrollInProgress || maxValue in target..<Int.MAX_VALUE }.first { it }
    if (!isScrollInProgress && value < target) scrollTo(target)
}

@Composable
private fun AppNavigator.KeepCardOnLeave(route: BuildingRoute?, isExpanded: Boolean, scroll: ScrollState) {
    val isExpandedNow by rememberUpdatedState(isExpanded)
    DisposableEffect(route) {
        onDispose { route?.let { keepCard(it.copy(isExpanded = isExpandedNow, scroll = scroll.value)) } }
    }
}

/**
 * Ekran trasy [route] z czynnościami podpiętymi do nawigatora. V1 to mapa z `feature:map` ze stanem w ViewModel
 * z grafu Hilt, V2 karta budynku, C1, C2 i C3 z `feature:capture` i V5 z `feature:help`, reszta
 * to zaślepki: nagłówek „Wstecz” z nazwą z listy ekranów i przyciski czynności bez danych. Ekran z `feature:*`
 * zastępuje swoją gałąź i dostaje czynności jako lambdy. Zaślepki nie zapamiętują stanu, więc nie muszą się
 * odświeżać osobno od nawigatora. Gdy konto staje się zalogowane (przełącznik ról w debug, potem logowanie),
 * strona logowania przechodzi do V4 krok 1 albo L2.
 *
 * Wymagania: US14.2
 */
@Composable
@NonRestartableComposable
internal fun AppNavigator.AppScreen(route: NavKey) {
    when (route) {
        is BuildingRoute -> HiltBuildingCard(route.symbol)
        is ReportRoute -> QuickReport(route)
        ProgressRoute, ExportRoute, InvitationRoute, is MarkersRoute, is CollectorMarkersRoute -> Inspection(route)
        is ReviewQueueRoute, is ReviewCheckRoute, is ReviewCoverRoute -> Review(route)
        is HelpRoute -> HelpScreen(route.isFirstLaunch, onOpenMap = { backToMap() }, onLeave = { back() })
        is SignInRoute, AccountRoute -> Account(route)
        is MapRoute -> HiltMapScreen(focus = route.focus)
        else -> Capture(route)
    }
}

@Composable
private fun AppNavigator.HiltBuildingCard(
    symbol: String,
    viewModel: BuildingCardViewModel =
        hiltViewModel<BuildingCardViewModel, BuildingCardViewModel.Factory>(
            creationCallback = { factory -> factory.create(symbol) },
        ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.online.collectAsStateWithLifecycle()
    BuildingCard(symbol = symbol, state = state, isOnline = isOnline, onRetry = viewModel::retry)
}

/**
 * V2 ze stanem [state] i czynnościami podpiętymi do nawigatora; „Zgłoś barierę przy wejściu” prowadzi do V4
 * bez wybranego wejścia, a Gościa najpierw do L1. „Pokaż wejście na mapie” i wiersz wejścia prowadzą do V1
 * z zaznaczonym wejściem, „Pokaż na planie” do V1 z planem piętra, wiersz znaku planu do V1 z arkuszem znaku,
 * a numer w „Sale piętra” do V1 z kartą sali. „Zgłoś, że bariery nie ma” widzi tylko Zbierający i prowadzi do C7,
 * „Oznacz obejrzane piętra” do C5, a „Zmień oznaczenie” do C6. [onRetry] to „Spróbuj ponownie”.
 *
 * Wymagania: US4.6, US14.2, US3.3, US2.1, US8.4, US15.1, US17.2, US16.1
 */
@Composable
internal fun AppNavigator.BuildingCard(
    symbol: String,
    state: BuildingCardUiState,
    isOnline: Boolean,
    onRetry: () -> Unit,
) {
    val card = sheetCard()
    val isDirect = card.mode == CardMode.Direct
    val mode = if (card.isRising && state !is BuildingCardUiState.Ready) CardMode.Compact else card.mode
    val roles by account.collectAsStateWithLifecycle()
    val isCollector = StaffRole.COLLECTOR in (roles as? Account.SignedIn)?.staffRoles.orEmpty()
    val markingRoute = { id: String -> MarkingRoute(entranceId = id, buildingSymbol = symbol) }
    BuildingCardContent(
        symbol = symbol,
        mode = mode,
        card = state,
        isOnline = isOnline,
        onShowOnMap = { showOnMap(MapFocus.Building(symbol, command = System.nanoTime())) },
        onBack = card.onBack,
        onClose = card.onClose,
        onReport = { report() },
        onShowEntrance = { showOnMap(MapFocus.Entrance(id = it, buildingSymbol = symbol, isFullSheet = isDirect)) },
        onReportRemoval = this::openRemoved.takeIf { isCollector },
        onReplaceBarrier = this::openReplace.takeIf { isCollector },
        onRetry = onRetry,
        onShowPlan = { showOnMap(MapFocus.Building(symbol, command = System.nanoTime(), floor = it)) },
        onShowSign = { floor, sign ->
            showOnMap(MapFocus.Building(symbol = symbol, command = System.nanoTime(), floor = floor, sign = sign))
        },
        onShowRoom = { floor, room ->
            showOnMap(
                MapFocus.Building(
                    symbol = symbol,
                    command = System.nanoTime(),
                    floor = floor,
                    room = room,
                    isRoomCard = true,
                ),
            )
        },
        onMarkFloors = { openFloorMarking(symbol) }.takeIf { isCollector },
        onChangeMarking = { id: String -> openMarking(markingRoute(id)) }.takeIf { isCollector },
        onExpand = card.onExpand,
        scroll = card.scroll,
    )
}

@Composable
@NonRestartableComposable
private fun AppNavigator.QuickReport(route: ReportRoute) {
    val actions =
        QuickReportActions(
            onNext = { nextReportStep(it) },
            onSent = { reportSent(isSavedOffline = it) },
            onBack = { back() },
            onBackToMap = { backToMap() },
        )
    QuickReportScreen(route = route, actions = actions)
}
