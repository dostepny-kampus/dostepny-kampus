/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.layout.CardColumns
import io.github.dostepnykampus.core.designsystem.marking.AssessmentLine
import io.github.dostepnykampus.feature.map.R
import io.github.dostepnykampus.feature.map.building.floor.FactsShortcut
import io.github.dostepnykampus.feature.map.building.floor.FloorsGroup
import io.github.dostepnykampus.feature.map.building.floor.LiftToiletGroup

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

/**
 * Treść karty [card] pod górą: pełny opis gotowej karty poza [CardMode.Compact], a w małej karcie czynności,
 * wystający nagłówek „Wejścia” ([onExpand]) i napis o budynku spoza telefonu z „Spróbuj ponownie” ([onRetry]).
 *
 * Wymagania: US2, US2.8, NFR-10
 */
@Composable
internal fun FactsOrMissing(
    card: BuildingCardUiState,
    mode: CardMode,
    actions: FactActions,
    onRetry: () -> Unit,
    onExpand: () -> Unit,
) {
    val isFullScreen = mode != CardMode.Compact
    if (card is BuildingCardUiState.Ready && isFullScreen) {
        BuildingFacts(card = card, mode = mode, actions = actions)
        return
    }
    Actions(card = card, mode = mode, actions = actions)
    if (card.hasEntrancesPeek(isFullScreen)) {
        Column {
            DescriptionLine()
            EntrancesPeek(card = card, onExpand = onExpand)
        }
    }
    if (card == BuildingCardUiState.Missing) MissingBuilding(onRetry = onRetry)
}

@Composable
private fun BuildingFacts(card: BuildingCardUiState.Ready, mode: CardMode, actions: FactActions) {
    val liftToilet = remember { BringIntoViewRequester() }
    CardColumns {
        group { Entrances(card = card, mode = mode, actions = actions, liftToilet = liftToilet) }
        group { EvacuationExits(card) }
        group { Barriers(card = card, onReport = actions.onReport, actions = actions.barriers) }
        card.floors?.let { facts ->
            group { LiftToiletGroup(facts = facts, modifier = Modifier.bringIntoViewRequester(liftToilet)) }
        }
        group { Floors(card = card, actions = actions.floors) }
        actions.floors.onMarkFloors?.let { onMark -> group { MarkFloorsAction(onMark) } }
    }
}

@Composable
private fun Entrances(
    card: BuildingCardUiState.Ready,
    mode: CardMode,
    actions: FactActions,
    liftToilet: BringIntoViewRequester,
) {
    val common = commonAssessment(card.entrances)
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Actions(card = card, mode = mode, actions = actions)
        Column {
            DescriptionLine()
            FactsShortcut(facts = card.floors, target = liftToilet)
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
