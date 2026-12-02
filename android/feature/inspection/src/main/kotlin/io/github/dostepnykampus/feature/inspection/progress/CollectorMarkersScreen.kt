/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.CardListScreenFrame
import io.github.dostepnykampus.core.designsystem.card.CardAction
import io.github.dostepnykampus.core.designsystem.card.ConfirmChoices
import io.github.dostepnykampus.core.designsystem.card.ListItemCard
import io.github.dostepnykampus.core.designsystem.card.StaffResultMessage
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.layout.cardSection
import io.github.dostepnykampus.core.designsystem.status.FocusedResult
import io.github.dostepnykampus.core.designsystem.status.LoadingMessage
import io.github.dostepnykampus.core.designsystem.status.OfflineLine
import io.github.dostepnykampus.core.designsystem.text.ItemTitle
import io.github.dostepnykampus.feature.inspection.R
import io.github.dostepnykampus.core.designsystem.R as DesignR

/**
 * C5 „Obejrzane piętra” w wariancie Zbierającego budynku [symbol].
 *
 * Wymagania: US15.1, US15.2, US15.3, BR-20, NFR-7
 *
 * @param symbol symbol budynku z trasy C5
 * @param onBack „Wstecz” do karty budynku
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel stan pięter; w aplikacji z grafu Hilt
 */
@Composable
fun CollectorMarkersScreen(
    symbol: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CollectorMarkersViewModel =
        hiltViewModel<CollectorMarkersViewModel, CollectorMarkersViewModel.Factory>(
            key = symbol,
            creationCallback = { factory -> factory.create(symbol) },
        ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        CollectorMarkerActions(
            onMark = viewModel::mark,
            onAsk = viewModel::askRevoke,
            onKeep = viewModel::keepMarker,
            onConfirm = viewModel::confirmRevoke,
        )
    CollectorMarkersContent(
        symbol = symbol,
        state = state,
        actions = actions,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Widok C5 Zbierającego bez modelu widoku: piętra w osobnych kontenerach ze stanem, „Oznacz jako obejrzane”
 * i „Cofnij znacznik” z potwierdzeniem. Bez internetu nad piętrami stoi [OfflineLine] z ostatnią synchronizacją.
 *
 * Wymagania: US15.1, US15.2, US15.3, BR-20, NFR-7, US9.1, NFR-10
 *
 * @param symbol symbol budynku
 * @param state stan ekranu
 * @param actions czynności przy wierszu piętra
 * @param onBack „Wstecz” do karty budynku
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
fun CollectorMarkersContent(
    symbol: String,
    state: CollectorMarkersUiState,
    actions: CollectorMarkerActions,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CardListScreenFrame(title = stringResource(R.string.znaczniki_naglowek), onBack = onBack, modifier = modifier) {
        when (state) {
            CollectorMarkersUiState.Loading -> {
                LoadingMessage(stringResource(R.string.postep_wczytujemy))
            }

            is CollectorMarkersUiState.Ready -> {
                if (!state.isOnline) OfflineLine(syncedAt = null, lastSyncedAt = state.lastSyncedAt)
                FloorRows(symbol, state, actions)
            }
        }
    }
}

private const val TOP_KEY = "gora"
private const val LOGIN_KEY = "logowanie"

@Composable
private fun FloorRows(symbol: String, state: CollectorMarkersUiState.Ready, actions: CollectorMarkerActions) {
    CardGrid(spacing = Odstepy.m) {
        cardSection(key = TOP_KEY) {
            ItemTitle(stringResource(R.string.zbierajacy_budynek, symbol))
        }
        if (state.isLoginExpired) {
            cardSection(key = LOGIN_KEY) {
                StaffResultMessage(
                    title = stringResource(R.string.zbierajacy_logowanie_wygaslo_tytul),
                    message = stringResource(R.string.zbierajacy_logowanie_wygaslo_opis),
                )
            }
        }
        items(state.rows, key = { it.place.toString() }) { row ->
            FloorCard(
                row = row,
                isAsking = row.markerId != null && state.asking == row.markerId,
                isUnsaved = state.unsaved == row.place,
                isOffline = !state.isOnline,
                actions = actions,
            )
        }
    }
}

@Composable
private fun FloorCard(
    row: FloorRow,
    isAsking: Boolean,
    isUnsaved: Boolean,
    isOffline: Boolean,
    actions: CollectorMarkerActions,
) {
    ListItemCard {
        val name = row.label ?: stringResource(R.string.znaczniki_caly_budynek)
        ItemTitle(name)
        FocusedResult(result = row.markerId != null, isNew = false) { FloorState(isInspected = row.markerId != null) }
        if (row.markerId != null) {
            Inspected(row = row, isAsking = isAsking, isUnsaved = isUnsaved, isOffline = isOffline, actions = actions)
        } else {
            if (isUnsaved) Text(stringResource(R.string.zbierajacy_blad_zapisu))
            val action = if (isUnsaved) DesignR.string.sprobuj_ponownie else R.string.zbierajacy_oznacz
            CardAction(text = stringResource(action), onClick = { actions.onMark(row.place) }, itemName = name)
        }
    }
}

@Composable
private fun FloorState(isInspected: Boolean) {
    val style = MaterialTheme.typography.titleMedium
    if (isInspected) {
        InspectedLabel(stringResource(R.string.zbierajacy_obejrzane), style = style)
    } else {
        Text(stringResource(R.string.zbierajacy_nieobejrzane), style = style)
    }
}

@Composable
private fun Inspected(
    row: FloorRow,
    isAsking: Boolean,
    isUnsaved: Boolean,
    isOffline: Boolean,
    actions: CollectorMarkerActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        val authorText =
            if (row.isMine) R.string.zbierajacy_twoj_znacznik else R.string.zbierajacy_znacznik_innej_osoby
        Text(stringResource(authorText))
        if (!row.isMine) return
        if (row.isPending) Text(stringResource(R.string.zbierajacy_czeka), fontWeight = Typografia.wyroznienieWaga)
        if (row.isPending && isOffline) Text(stringResource(R.string.zbierajacy_zapisany_w_telefonie))
        if (isUnsaved) Text(stringResource(R.string.zbierajacy_blad_zapisu))
        if (isAsking) {
            HorizontalDivider()
            Text(collectorQuestionText(row.label), fontWeight = Typografia.wyroznienieWaga)
            ConfirmChoices(
                confirm = stringResource(R.string.znaczniki_cofnij),
                keep = stringResource(R.string.znaczniki_zostaw),
                onConfirm = actions.onConfirm,
                onKeep = actions.onKeep,
            )
        } else {
            val markerId = row.markerId ?: return
            CardAction(
                text = stringResource(R.string.znaczniki_cofnij),
                onClick = { actions.onAsk(markerId) },
                itemName = row.label ?: stringResource(R.string.znaczniki_caly_budynek),
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun collectorQuestionText(label: String?): String =
    if (label != null) {
        stringResource(R.string.zbierajacy_pytanie_pietra, label)
    } else {
        stringResource(R.string.zbierajacy_pytanie_budynku)
    }
