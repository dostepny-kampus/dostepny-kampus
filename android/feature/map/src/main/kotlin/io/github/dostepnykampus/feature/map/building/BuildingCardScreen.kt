/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.BackHeader
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.designsystem.layout.CardColumns
import io.github.dostepnykampus.core.designsystem.layout.HeaderedPane
import io.github.dostepnykampus.core.designsystem.marking.AssessmentLine
import io.github.dostepnykampus.core.designsystem.status.OfflineLine
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.building.floor.FactsShortcut
import io.github.dostepnykampus.feature.map.building.floor.FloorsGroup
import io.github.dostepnykampus.feature.map.building.floor.LiftToiletGroup

/** Znacznik kreski między górą karty a pełnym opisem. */
internal const val DESCRIPTION_LINE_TAG = "kreska-opisu"
internal const val SCROLL_LINE_TAG = "linia-przewiniecia"

/**
 * V2 Karta budynku: nagłówek z symbolem i nazwą z danych (budynek bez nazwy ma sam symbol), który TalkBack czyta jako
 * jeden, np. „Budynek A-1, Gmach Główny”, z fokusem po otwarciu; poza [CardMode.Direct] obok niego „Zamknij”. Pod
 * nim wiersz o wejściach z odpowiedzią, a bez danych o wejściach cichy napis. Czynności stoją w przewijanej treści:
 * „Pokaż wejście na mapie” dla wejścia zalecanego, „Pokaż budynek na mapie” w [CardMode.isWhole]; grupy
 * „Wejścia” i „Bariery w budynku” ma pełny opis, a pasek „Wstecz” tylko [CardMode.Direct], pod paskiem stanu.
 * Nieznany symbol: „budynku nie ma w telefonie”. Bez internetu nad nagłówkiem stoi [OfflineLine] bez daty.
 *
 * Wymagania: US2, BR-25, US2.8, US3.2, NFR-18, US2.7, NFR-10
 *
 * @param symbol symbol z trasy, widoczny w nagłówku także w trakcie wczytywania
 * @param mode mała karta nad mapą, karta rozwinięta z niej, karta na cały ekran nad mapą albo pełny ekran od razu
 * @param onShowOnMap „Pokaż budynek na mapie” zaznacza budynek na V1
 * @param onBack „Wstecz” w [CardMode.Direct]
 * @param onClose „Zamknij” w nagłówku karty nad mapą
 * @param modifier wymiary nadane przez arkusz; mała karta ma wysokość treści, pełny ekran wypełnia całe miejsce
 * @param onReport „Zgłoś barierę przy wejściu” bez wybranego wejścia, przy kilku wejściach bez danych
 * @param onShowEntrance „Pokaż wejście na mapie” pod wierszem o wejściach i dotknięcie wiersza na liście wejść,
 *   z identyfikatorem wejścia
 * @param onReportRemoval „Zgłoś, że bariery nie ma” dla identyfikatora zgłoszenia; `null` ukrywa przycisk
 * @param onReplaceBarrier „Popraw zgłoszenie” dla identyfikatora zgłoszenia przyjętego; `null` ukrywa przycisk
 * @param viewModel stan karty; w aplikacji z grafu Hilt, w testach z podróbką katalogu
 */
@Composable
fun BuildingCardScreen(
    symbol: String,
    mode: CardMode,
    onShowOnMap: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onReport: () -> Unit = {},
    onShowEntrance: (String) -> Unit = {},
    onReportRemoval: ((String) -> Unit)? = null,
    onReplaceBarrier: ((String) -> Unit)? = null,
    viewModel: BuildingCardViewModel =
        hiltViewModel<BuildingCardViewModel, BuildingCardViewModel.Factory>(
            creationCallback = { factory -> factory.create(symbol) },
        ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by viewModel.online.collectAsStateWithLifecycle()
    BuildingCardContent(
        symbol = symbol,
        mode = mode,
        card = state,
        isOnline = isOnline,
        onShowOnMap = onShowOnMap,
        onBack = onBack,
        onClose = onClose,
        onReport = onReport,
        onRetry = viewModel::retry,
        modifier = modifier,
        onShowEntrance = onShowEntrance,
        onReportRemoval = onReportRemoval,
        onReplaceBarrier = onReplaceBarrier,
    )
}

/**
 * V2 dla gotowego stanu [card] i [isOnline]; „Spróbuj ponownie” to [onRetry], „Pokaż na planie” to [onShowPlan]
 * z identyfikatorem piętra, wiersz znaku planu w „Na tym piętrze” to [onShowSign], a numer w „Sale piętra” to
 * [onShowRoom], oba z identyfikatorem piętra i pomieszczenia. „Oznacz obejrzane piętra” to [onMarkFloors] (`null`
 * ukrywa przycisk), „Zmień oznaczenie” pod wejściem to [onChangeMarking] z identyfikatorem wejścia (`null` ukrywa
 * przycisk), dotknięcie wystającego nagłówka „Wejścia” niskiej karty to [onExpand], przewijanie treści to [scroll],
 * reszta jak w [BuildingCardScreen].
 */
@Composable
fun BuildingCardContent(
    symbol: String,
    mode: CardMode,
    card: BuildingCardUiState,
    isOnline: Boolean,
    onShowOnMap: () -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onReport: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onShowEntrance: (String) -> Unit = {},
    onReportRemoval: ((String) -> Unit)? = null,
    onReplaceBarrier: ((String) -> Unit)? = null,
    onShowPlan: (String) -> Unit = {},
    onShowSign: (String, String) -> Unit = { _, _ -> },
    onShowRoom: (String, String) -> Unit = { _, _ -> },
    onMarkFloors: (() -> Unit)? = null,
    onChangeMarking: ((String) -> Unit)? = null,
    onExpand: () -> Unit = {},
    scroll: ScrollState = rememberScrollState(),
) {
    val isFullScreen = mode != CardMode.Compact
    val isHeaderFixed = mode == CardMode.Expanded
    val top = @Composable { CardTop(symbol = symbol, card = card, mode = mode, isOnline = isOnline, onClose = onClose) }
    Column(modifier.cardFrame(mode)) {
        val header =
            @Composable {
                if (mode == CardMode.Direct) BackHeader(title = "", onBack = onBack)
                if (isHeaderFixed) Box(Modifier.fixedTopPadding()) { top() }
            }
        HeaderedPane(header = header, modifier = Modifier.weight(1f, isFullScreen)) {
            Box(Modifier.weight(1f, isFullScreen)) {
                Column(
                    modifier =
                        Modifier
                            .verticalScroll(scroll)
                            .cardPadding(isPeek = card.hasEntrancesPeek(isFullScreen), hasTop = !isHeaderFixed),
                    verticalArrangement = Arrangement.spacedBy(Odstepy.s),
                ) {
                    if (!isHeaderFixed) top()
                    FactsOrMissing(
                        card = card,
                        mode = mode,
                        onShowOnMap = onShowOnMap,
                        onReport = onReport,
                        onShowEntrance = onShowEntrance,
                        onReportRemoval = onReportRemoval,
                        onReplaceBarrier = onReplaceBarrier,
                        onRetry = onRetry,
                        onShowPlan = onShowPlan,
                        onShowSign = onShowSign,
                        onShowRoom = onShowRoom,
                        onMarkFloors = onMarkFloors,
                        onChangeMarking = onChangeMarking,
                        onExpand = onExpand,
                    )
                }
                ScrollLine(scroll)
            }
        }
    }
}

@Composable
private fun BoxScope.ScrollLine(scroll: ScrollState) {
    if (scroll.canScrollBackward) {
        HorizontalDivider(
            modifier = Modifier.align(Alignment.TopCenter).testTag(SCROLL_LINE_TAG),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
private fun CardTop(
    symbol: String,
    card: BuildingCardUiState,
    mode: CardMode,
    isOnline: Boolean,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (!isOnline) OfflineLine(syncedAt = null)
        CardHeader(symbol = symbol, card = card, mode = mode, onClose = onClose)
    }
}

private fun Modifier.fixedTopPadding(): Modifier =
    padding(start = Odstepy.m, top = Odstepy.m, end = Odstepy.m, bottom = Odstepy.s)

@Composable
private fun FactsOrMissing(
    card: BuildingCardUiState,
    mode: CardMode,
    onShowOnMap: () -> Unit,
    onReport: () -> Unit,
    onShowEntrance: (String) -> Unit,
    onReportRemoval: ((String) -> Unit)?,
    onReplaceBarrier: ((String) -> Unit)?,
    onRetry: () -> Unit,
    onShowPlan: (String) -> Unit,
    onShowSign: (String, String) -> Unit,
    onShowRoom: (String, String) -> Unit,
    onMarkFloors: (() -> Unit)?,
    onChangeMarking: ((String) -> Unit)?,
    onExpand: () -> Unit,
) {
    val isFullScreen = mode != CardMode.Compact
    if (card is BuildingCardUiState.Ready && isFullScreen) {
        BuildingFacts(
            card = card,
            mode = mode,
            onShowOnMap = onShowOnMap,
            onReport = onReport,
            onShowEntrance = onShowEntrance,
            onReportRemoval = onReportRemoval,
            onReplaceBarrier = onReplaceBarrier,
            onShowPlan = onShowPlan,
            onShowSign = onShowSign,
            onShowRoom = onShowRoom,
            onMarkFloors = onMarkFloors,
            onChangeMarking = onChangeMarking,
        )
        return
    }
    ReadyActions(card = card, mode = mode, onShowEntrance = onShowEntrance, onShowOnMap = onShowOnMap)
    if (card.hasEntrancesPeek(isFullScreen)) {
        Column {
            DescriptionLine()
            EntrancesPeek(card = card, onExpand = onExpand)
        }
    }
    if (card == BuildingCardUiState.Missing) MissingBuilding(onRetry = onRetry)
}

@Composable
private fun DescriptionLine() =
    HorizontalDivider(Modifier.testTag(DESCRIPTION_LINE_TAG), color = MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun BuildingFacts(
    card: BuildingCardUiState.Ready,
    mode: CardMode,
    onShowOnMap: () -> Unit,
    onReport: () -> Unit,
    onShowEntrance: (String) -> Unit,
    onReportRemoval: ((String) -> Unit)?,
    onReplaceBarrier: ((String) -> Unit)?,
    onShowPlan: (String) -> Unit,
    onShowSign: (String, String) -> Unit,
    onShowRoom: (String, String) -> Unit,
    onMarkFloors: (() -> Unit)?,
    onChangeMarking: ((String) -> Unit)?,
) {
    val common = commonAssessment(card.entrances)
    val liftToilet = remember { BringIntoViewRequester() }
    val entrances =
        @Composable {
            Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
                ReadyActions(card = card, mode = mode, onShowEntrance = onShowEntrance, onShowOnMap = onShowOnMap)
                Column {
                    DescriptionLine()
                    FactsShortcut(facts = card.floors, target = liftToilet)
                    EntrancesGroup(
                        card = card,
                        withAssessment = common == null,
                        onShowEntrance = onShowEntrance,
                        onReport = onReport,
                        onChangeMarking = onChangeMarking,
                    )
                }
                common?.let { AssessmentLine(it) }
            }
        }
    val barriers =
        @Composable {
            BarriersGroup(
                card = card,
                onReport = onReport,
                onReportRemoval = onReportRemoval,
                onReplaceBarrier = onReplaceBarrier,
            )
        }
    val floors =
        @Composable {
            FloorsGroup(
                facts = card.floors,
                isBasic = card.isBasic,
                onShowPlan = onShowPlan,
                onShowSign = onShowSign,
                onShowRoom = { floor, room -> onShowRoom(floor, room.room) },
            )
        }
    val groups =
        buildList<@Composable () -> Unit> {
            add(entrances)
            add { EvacuationExits(card) }
            add(barriers)
            card.floors?.let { facts ->
                add { LiftToiletGroup(facts = facts, modifier = Modifier.bringIntoViewRequester(liftToilet)) }
            }
            add(floors)
            onMarkFloors?.let { onMark -> add { MarkFloorsAction(onMark) } }
        }
    val composed = rememberComposedGroups(groups.size)
    CardColumns { groups.take(composed).forEach { group(it) } }
}

/**
 * Liczba grup z [total], które karta składa w tej klatce: pierwsza od razu, każda następna o klatkę później, aż do
 * [total]. Kolejność i miejsce grup nie zależą od tej liczby.
 *
 * Wymagania: NFR-56, N9
 */
@Composable
private fun rememberComposedGroups(total: Int): Int {
    var composed by remember { mutableIntStateOf(1) }
    LaunchedEffect(total) {
        while (composed < total) {
            withFrameNanos {}
            composed += 1
        }
    }
    return composed.coerceAtMost(total)
}

@Composable
private fun MarkFloorsAction(onMark: () -> Unit) {
    OutlinedAction(onClick = onMark, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.minimum)) {
        Text(stringResource(R.string.karta_oznacz_pietra))
    }
}

@Composable
internal fun MissingBuilding(onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
        Text(text = stringResource(R.string.karta_brak_w_telefonie), style = MaterialTheme.typography.bodyLarge)
        PrimaryAction(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.karta_sprobuj), textAlign = TextAlign.Center)
        }
    }
}

/** Tryb treści V2 Karta budynku. Wymagania: US2.8, US2.9 */
enum class CardMode {
    /** Mała karta nad mapą: nagłówek z „Zamknij”, wiersz o wejściach z odpowiedzią i „Pokaż wejście na mapie”. */
    Compact,

    /** Karta rozwinięta nad mapą: nagłówek z „Zamknij” i pod nim cały opis budynku. */
    Expanded,

    /**
     * Pełny ekran otwarty od razu, bez małej karty: szerokie okno, poziomo albo wybór z listy przy TalkBack.
     *
     * Wymagania: NFR-19, NFR-51
     */
    Direct,

    /** Karta przy dużej czcionce na cały ekran nad mapą: nagłówek z „Zamknij” i cały opis. Wymagania: NFR-20, US2.9 */
    Large,
}

/** Czy karta stoi od razu na całym ekranie, bez małej karty po drodze. Wymagania: NFR-19, NFR-20, US2.9 */
val CardMode.isWhole: Boolean
    get() = this == CardMode.Direct || this == CardMode.Large
