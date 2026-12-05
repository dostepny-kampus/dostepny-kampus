/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.mine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.CardListScreenFrame
import io.github.dostepnykampus.core.designsystem.card.CardAction
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.designsystem.card.StaffResultMessage
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.layout.cardSection
import io.github.dostepnykampus.core.designsystem.status.OfflineLine
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.navigation.MarkingRoute

/**
 * C3 „Moje zgłoszenia” z listą z telefonu.
 *
 * Wymagania: US8.1, NFR-5
 *
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel lista; w aplikacji z grafu Hilt
 * @param hasJustSaved czy ekran otworzył się po zapisie zgłoszenia
 * @param isRemovalSaved czy zapisano usunięcie bariery (C7), a nie zmianę oznaczenia
 */
@Composable
fun MySubmissionsScreen(
    actions: MySubmissionsActions,
    modifier: Modifier = Modifier,
    viewModel: MySubmissionsViewModel = hiltViewModel(),
    hasJustSaved: Boolean = false,
    isRemovalSaved: Boolean = false,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    MySubmissionsContent(
        state = state,
        actions = actions,
        modifier = modifier,
        onRetry = viewModel::retry,
        hasJustSaved = hasJustSaved,
        isRemovalSaved = isRemovalSaved,
    )
}

/**
 * Widok C3 bez modelu widoku: lista od najnowszego albo stan pusty (PW-12), nad listą sprawdzanie
 * statusów z serwera. Bez sieci pod nagłówkiem stoi linia „Bez internetu · Ostatnia synchronizacja: …”.
 *
 * Wymagania: US8.1, US8.2, NFR-50
 *
 * @param state stan ekranu
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 * @param onRetry „Spróbuj ponownie” po błędzie sprawdzania statusów
 * @param hasJustSaved czy zgłoszenie właśnie zapisano
 * @param isRemovalSaved czy zapisano usunięcie bariery (C7), a nie zmianę oznaczenia
 */
@Composable
fun MySubmissionsContent(
    state: MySubmissionsUiState,
    actions: MySubmissionsActions,
    modifier: Modifier = Modifier,
    onRetry: () -> Unit = {},
    hasJustSaved: Boolean = false,
    isRemovalSaved: Boolean = false,
) {
    CardListScreenFrame(title = stringResource(R.string.moje_naglowek), onBack = actions.onBack, modifier = modifier) {
        if (state is MySubmissionsUiState.Ready) {
            if (!state.isOnline) OfflineLine(syncedAt = null, lastSyncedAt = state.lastSyncedAt)
            SubmissionList(
                state = state,
                actions = actions,
                onRetry = onRetry,
                hasJustSaved = hasJustSaved,
                isRemovalSaved = isRemovalSaved,
            )
        }
    }
}

private const val TOP_KEY = "gora"
private const val CHECK_KEY = "statusy"
private const val SAVED_KEY = "zapisane"

@Composable
private fun SubmissionList(
    state: MySubmissionsUiState.Ready,
    actions: MySubmissionsActions,
    onRetry: () -> Unit,
    hasJustSaved: Boolean,
    isRemovalSaved: Boolean,
) {
    CardGrid(spacing = Odstepy.m) {
        cardSection(key = TOP_KEY) {
            ListTop(list = state.list, onMeasure = actions.onMeasure, onSync = actions.onSync)
        }
        cardSection(key = CHECK_KEY) {
            StatusCheckLine(check = state.check, onRetry = onRetry)
        }
        if (hasJustSaved && !state.isOnline) {
            cardSection(key = SAVED_KEY) { OfflineSaveConfirmation(isRemoval = isRemovalSaved) }
        }
        items(state.list.items, key = { it.id }) { item ->
            val conflict = actions.onConflict.takeIf { item.hasVersionConflict }
            SubmissionCard(
                item = item,
                onOpen = openAction(item, actions),
                onMeasure = actions.onMeasure,
                onConflict = conflict?.let { { it(item.id) } },
            )
        }
    }
}

@Composable
private fun OfflineSaveConfirmation(isRemoval: Boolean) {
    StaffResultMessage(
        title = stringResource(if (isRemoval) R.string.moje_usuniecie_zapisane else R.string.moje_zapisano_w_telefonie),
        message =
            stringResource(
                if (isRemoval) R.string.moje_wyslemy_je_po_powrocie_sieci else R.string.moje_wyslemy_po_powrocie_sieci,
            ),
    )
}

@Composable
private fun ListTop(list: MySubmissions, onMeasure: () -> Unit, onSync: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (list.items.isEmpty()) {
            Text(stringResource(R.string.moje_pusty), style = MaterialTheme.typography.bodyLarge)
        }
        if (list.waitingCount > 0) {
            val waiting = stringResource(R.string.moje_czeka, list.waitingCount)
            if (onSync == null) {
                Text(waiting, style = MaterialTheme.typography.titleMedium)
            } else {
                CardAction(text = waiting, onClick = onSync, opensScreen = true)
            }
        }
        val label: @Composable RowScope.() -> Unit = { Text(stringResource(R.string.pomiar_naglowek)) }
        if (list.items.isEmpty()) {
            PrimaryAction(onClick = onMeasure, content = label)
        } else {
            OutlinedAction(onClick = onMeasure, content = label)
        }
    }
}

@Composable
private fun StatusCheckLine(check: StatusCheck, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(Odstepy.s),
    ) {
        when (check) {
            StatusCheck.CHECKING -> {
                Text(stringResource(R.string.moje_sprawdzamy), style = MaterialTheme.typography.bodyMedium)
            }

            StatusCheck.FAILED -> {
                Text(stringResource(R.string.moje_blad_statusow), style = MaterialTheme.typography.bodyMedium)
                OutlinedAction(onClick = onRetry) { Text(stringResource(R.string.formularz_sprobuj_ponownie)) }
            }

            StatusCheck.DONE -> {}
        }
    }
}

/**
 * „Otwórz” albo „Wyślij ponownie” pozycji [item]: zmiana oznaczenia wejścia otwiera C6 (po „nieaktualne” jako nową
 * zmianę tego wejścia), nieaktualna zmiana bariery C2 jako nową zmianę bieżącego przyjętego zgłoszenia, reszta
 * poprawkę w C2; `null`, gdy pozycji nie da się otworzyć albo czeka na wybór wersji, bo poprawka nie rozstrzyga
 * konfliktu.
 *
 * Wymagania: US8.3, US17.2, BR-18, BR-23, BR-10
 */
internal fun openAction(item: OwnSubmissionItem, actions: MySubmissionsActions): (() -> Unit)? {
    val marking = item.markingRoute()
    val isBarrier = item.kind != SubmissionKind.ENTRANCE_MARKING
    return when {
        !item.canOpenHere() || item.hasVersionConflict -> null
        item.isBarrierRemoved -> actions.onOpenRemoval?.boundTo(item.id)
        isBarrier && item.isOutdated -> actions.onResendChange?.boundTo(item.id)
        isBarrier -> actions.onOpen?.boundTo(item.id)
        marking == null -> null
        else -> actions.onOpenMarking?.boundTo(marking)
    }
}

private fun <T> ((T) -> Unit).boundTo(value: T): () -> Unit = { this(value) }

private fun OwnSubmissionItem.markingRoute(): MarkingRoute? =
    if (entranceId == null || buildingSymbol == null) {
        null
    } else {
        MarkingRoute(
            entranceId = entranceId,
            buildingSymbol = buildingSymbol,
            submissionId = id.takeUnless { isOutdated },
        )
    }
