/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.CardListScreenFrame
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.layout.cardSection
import io.github.dostepnykampus.core.designsystem.status.LoadingMessage
import io.github.dostepnykampus.core.designsystem.status.StaffProblem
import io.github.dostepnykampus.core.designsystem.status.StaffProblemMessage
import io.github.dostepnykampus.core.designsystem.time.campusMoment
import io.github.dostepnykampus.feature.inspection.R
import java.time.Instant

/**
 * K1 „Postęp inwentaryzacji” ze stanem z modelu widoku.
 *
 * Wymagania: US11.1, US11.2
 *
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel stan listy; w aplikacji z grafu Hilt
 */
@Composable
fun ProgressScreen(
    actions: ProgressActions,
    modifier: Modifier = Modifier,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ProgressContent(state = state, actions = actions, onRefresh = viewModel::refresh, modifier = modifier)
}

/**
 * Widok K1 bez modelu widoku: lista budynków, wczytywanie, bez internetu, błąd serwera i brak uprawnień.
 *
 * Wymagania: US11.1, US11.2, NFR-50
 *
 * @param state stan ekranu
 * @param actions czynności ekranu
 * @param onRefresh „Odśwież” i „Spróbuj ponownie”
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
fun ProgressContent(
    state: ProgressUiState,
    actions: ProgressActions,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CardListScreenFrame(
        title = stringResource(R.string.postep_naglowek),
        onBack = actions.onBack,
        modifier = modifier,
    ) {
        when (state) {
            ProgressUiState.Loading -> LoadingMessage(stringResource(R.string.postep_wczytujemy))
            is ProgressUiState.Ready -> BuildingList(state = state, onOpen = actions.onOpen, onRefresh = onRefresh)
            ProgressUiState.Offline -> StaffProblemMessage(StaffProblem.OFFLINE, onRefresh)
            ProgressUiState.ServerError -> StaffProblemMessage(StaffProblem.SERVER, onRefresh)
            ProgressUiState.Forbidden -> StaffProblemMessage(StaffProblem.FORBIDDEN, actions.onBack)
        }
    }
}

private const val TOP_KEY = "gora"

@Composable
private fun BuildingList(state: ProgressUiState.Ready, onOpen: (String) -> Unit, onRefresh: () -> Unit) {
    CardGrid(spacing = Odstepy.m) {
        cardSection(key = TOP_KEY) {
            ReadLine(readAt = state.readAt, isRefreshing = state.isRefreshing, onRefresh = onRefresh)
        }
        items(state.buildings, key = { it.buildingSymbol }) { building ->
            BuildingCard(
                building = building,
                name = state.names[building.buildingSymbol],
                onOpen = { onOpen(building.buildingSymbol) },
            )
        }
    }
}

/**
 * Chwila odczytu postępu i „Odśwież”; postęp nie odświeża się sam.
 *
 * Wymagania: US11.2
 *
 * @param readAt chwila odczytu
 * @param isRefreshing czy trwa odświeżanie; wyłącza przycisk
 * @param onRefresh „Odśwież”
 */
@Composable
internal fun ReadLine(readAt: Instant, isRefreshing: Boolean, onRefresh: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Text(stringResource(R.string.postep_stan_z, campusMoment(readAt)))
        OutlinedAction(onClick = onRefresh, enabled = !isRefreshing) { Text(stringResource(R.string.postep_odswiez)) }
    }
}
