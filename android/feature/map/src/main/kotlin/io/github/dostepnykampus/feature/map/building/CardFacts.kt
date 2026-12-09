/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.layout.cardSection
import io.github.dostepnykampus.core.designsystem.marking.AssessmentLine
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.building.floor.FactsShortcut
import io.github.dostepnykampus.feature.map.building.floor.FloorsGroup
import io.github.dostepnykampus.feature.map.building.floor.LiftToiletGroup
import kotlinx.coroutines.launch

/**
 * Czynności pełnego opisu V2 jak w [BuildingCardContent]: mapa, zgłoszenie, wejście i oznaczenie wejścia
 * ([onChangeMarking], `null` ukrywa przycisk), a osobno czynności barier ([barriers]) i pięter ([floors]).
 *
 * Wymagania: US2, US14.2, US16.1
 */
internal data class FactActions(
    val onShowOnMap: () -> Unit,
    val onReport: () -> Unit,
    val onShowEntrance: (String) -> Unit,
    val onChangeMarking: ((String) -> Unit)?,
    val barriers: BarrierActions,
    val floors: FloorActions,
)

/** „Zgłoś, że bariery nie ma” i „Popraw zgłoszenie”; `null` ukrywa przycisk. Wymagania: US14.2, US17.2 */
internal data class BarrierActions(val onReportRemoval: ((String) -> Unit)?, val onReplaceBarrier: ((String) -> Unit)?)

/**
 * „Pokaż na planie”, wiersz znaku planu, numer sali i „Oznacz obejrzane piętra” (`null` ukrywa przycisk).
 *
 * Wymagania: US16.1, US15.1
 */
internal data class FloorActions(
    val onShowPlan: (String) -> Unit,
    val onShowSign: (String, String) -> Unit,
    val onShowRoom: (String, String) -> Unit,
    val onMarkFloors: (() -> Unit)?,
)

private data class CardGroup(val key: String, val content: @Composable () -> Unit)

/**
 * Pełny opis w leniwej liście [CardGrid] z przewijaniem [scroll]: gotowa karta [card] składa i mierzy tylko grupy
 * w widoku, a dalsze dopiero przy przewinięciu. [content] to góra karty na całą szerokość nad grupami, gdy nagłówek
 * nie jest przypięty; bez gotowych danych lista ma tylko czynności i napis o braku budynku z [onRetry].
 *
 * Wymagania: US2.8, NFR-19, NFR-51, NFR-56
 */
@Composable
internal fun BoxScope.CardList(
    card: BuildingCardUiState,
    mode: CardMode,
    actions: FactActions,
    onRetry: () -> Unit,
    scroll: LazyStaggeredGridState,
    content: (@Composable () -> Unit)?,
) {
    val first = if (content == null) 0 else 1
    val groups =
        if (card is BuildingCardUiState.Ready) {
            factGroups(card = card, mode = mode, actions = actions, scroll = scroll, first = first)
        } else {
            val state = @Composable { MissingOrActions(card = card, mode = mode, actions = actions, onRetry = onRetry) }
            listOf(CardGroup(key = "stan", content = state))
        }
    val top = if (content == null) 0.dp else Odstepy.m
    CardGrid(
        modifier = Modifier.testTag(CARD_LIST_TAG),
        state = scroll,
        contentPadding = PaddingValues(start = Odstepy.m, top = top, end = Odstepy.m, bottom = Odstepy.m),
    ) {
        content?.let { cardSection(key = "gora") { it() } }
        groups.forEach { group ->
            item(key = group.key) { Box(Modifier.semantics { isTraversalGroup = true }) { group.content() } }
        }
    }
    ScrollLine(scroll)
}

/**
 * Czynności karty [card] bez pełnego opisu i napis o budynku spoza telefonu z „Spróbuj ponownie” ([onRetry]).
 *
 * Wymagania: US2, NFR-10
 */
@Composable
internal fun MissingOrActions(card: BuildingCardUiState, mode: CardMode, actions: FactActions, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Actions(card = card, mode = mode, actions = actions)
        if (card == BuildingCardUiState.Missing) MissingBuilding(onRetry = onRetry)
    }
}

@Composable
private fun factGroups(
    card: BuildingCardUiState.Ready,
    mode: CardMode,
    actions: FactActions,
    scroll: LazyStaggeredGridState,
    first: Int,
): List<CardGroup> {
    val scope = rememberCoroutineScope()
    val facts = card.floors?.takeIf { it.elevator != null || it.toilet != null }
    val hasExits = card.evacuationExits.isNotEmpty()
    val hasBarriers = card.barriers != null
    val liftToilet = first + 1 + listOf(hasExits, hasBarriers).count { it }
    val showFacts: () -> Unit = { scope.launch { scroll.animateScrollToItem(liftToilet) } }
    return buildList {
        add(CardGroup("wejscia") { Entrances(card = card, mode = mode, actions = actions, onShowFacts = showFacts) })
        if (hasExits) add(CardGroup("wyjscia") { EvacuationExits(card) })
        if (hasBarriers) {
            add(CardGroup("bariery") { Barriers(card = card, onReport = actions.onReport, actions = actions.barriers) })
        }
        facts?.let { add(CardGroup("winda-toaleta") { LiftToiletGroup(facts = it) }) }
        add(CardGroup("pietra") { Floors(card = card, actions = actions.floors) })
        actions.floors.onMarkFloors?.let { onMark -> add(CardGroup("oznacz") { MarkFloorsAction(onMark) }) }
    }
}

@Composable
private fun Entrances(card: BuildingCardUiState.Ready, mode: CardMode, actions: FactActions, onShowFacts: () -> Unit) {
    val common = commonAssessment(card.entrances)
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Actions(card = card, mode = mode, actions = actions)
        Column {
            DescriptionLine()
            FactsShortcut(facts = card.floors, onShow = onShowFacts)
            EntrancesGroup(
                card = card,
                withAssessment = common == null,
                onShowEntrance = actions.onShowEntrance,
                onReport = actions.onReport,
                onChangeMarking = actions.onChangeMarking,
            )
        }
        common?.let { AssessmentLine(it) }
    }
}

@Composable
private fun Actions(card: BuildingCardUiState, mode: CardMode, actions: FactActions) =
    ReadyActions(card = card, mode = mode, onShowEntrance = actions.onShowEntrance, onShowOnMap = actions.onShowOnMap)

@Composable
private fun Barriers(card: BuildingCardUiState.Ready, onReport: () -> Unit, actions: BarrierActions) =
    BarriersGroup(
        card = card,
        onReport = onReport,
        onReportRemoval = actions.onReportRemoval,
        onReplaceBarrier = actions.onReplaceBarrier,
    )

@Composable
private fun Floors(card: BuildingCardUiState.Ready, actions: FloorActions) =
    FloorsGroup(
        facts = card.floors,
        isBasic = card.isBasic,
        onShowPlan = actions.onShowPlan,
        onShowSign = actions.onShowSign,
        onShowRoom = { floor, room -> actions.onShowRoom(floor, room.room) },
    )

@Composable
private fun MarkFloorsAction(onMark: () -> Unit) {
    OutlinedAction(onClick = onMark, modifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.minimum)) {
        Text(stringResource(R.string.karta_oznacz_pietra))
    }
}
