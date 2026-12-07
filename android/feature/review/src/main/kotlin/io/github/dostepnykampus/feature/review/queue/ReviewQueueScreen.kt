/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.queue

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.CardListScreenFrame
import io.github.dostepnykampus.core.designsystem.card.StaffResultMessage
import io.github.dostepnykampus.core.designsystem.layout.CardGrid
import io.github.dostepnykampus.core.designsystem.layout.cardSection
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.designsystem.status.FocusedResult
import io.github.dostepnykampus.core.designsystem.status.LoadingMessage
import io.github.dostepnykampus.core.designsystem.status.StaffProblem
import io.github.dostepnykampus.core.designsystem.status.StaffProblemMessage
import io.github.dostepnykampus.core.designsystem.text.SectionTitle
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.feature.review.R
import io.github.dostepnykampus.feature.review.navigation.ReviewDecision
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * R1 „Zgłoszenia do sprawdzenia” ze stanem z modelu widoku.
 *
 * Wymagania: US10.4, US10.7
 *
 * @param onBack powrót do konta
 * @param onOpen otwarcie wziętego zgłoszenia po identyfikatorze
 * @param modifier wymiary nadane przez aplikację
 * @param decided werdykt zapisany właśnie na R2; `null` bez komunikatu o nim
 * @param viewModel stan kolejki; w aplikacji z grafu Hilt
 * @param mapModel kontury budynków dla mapy; w aplikacji z grafu Hilt
 */
@Composable
fun ReviewQueueScreen(
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
    decided: ReviewDecision? = null,
    viewModel: ReviewQueueViewModel = hiltViewModel(),
    mapModel: QueueMapViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ReviewQueueContent(
        state = state,
        onBack = onBack,
        onOpen = onOpen,
        onClaim = { id -> viewModel.claim(id, onOpen) },
        onRetry = viewModel::refresh,
        modifier = modifier,
        decided = decided,
        buildings = mapModel.buildings.collectAsStateWithLifecycle().value,
    )
}

/**
 * Widok R1 bez modelu widoku: kolejka, wczytywanie, pusta kolejka i stany wspólne.
 *
 * Wymagania: US10.4, US10.7, BR-11, NFR-50
 *
 * @param state stan ekranu
 * @param onBack powrót do konta
 * @param onOpen otwarcie wziętego zgłoszenia po identyfikatorze
 * @param onClaim „Weź do sprawdzenia”; argument to identyfikator zgłoszenia
 * @param onRetry „Spróbuj ponownie”
 * @param modifier wymiary nadane przez aplikację
 * @param decided werdykt zapisany właśnie na R2; nad kolejką stoi wtedy komunikat o nim z fokusem
 * @param buildings kontury budynków jako GeoJSON dla mapy „Do sprawdzenia”
 */
@Composable
fun ReviewQueueContent(
    state: ReviewQueueUiState,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onClaim: (String) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    decided: ReviewDecision? = null,
    buildings: JsonElement = NO_BUILDINGS,
) {
    CardListScreenFrame(title = stringResource(R.string.kolejka_naglowek), onBack = onBack, modifier = modifier) {
        when (state) {
            ReviewQueueUiState.Loading -> {
                LoadingMessage(stringResource(R.string.kolejka_wczytujemy))
            }

            is ReviewQueueUiState.Ready -> {
                Queue(state = state, decided = decided, buildings = buildings, onOpen = onOpen, onClaim = onClaim)
            }

            ReviewQueueUiState.Offline -> {
                StaffProblemMessage(StaffProblem.OFFLINE, onRetry)
            }

            ReviewQueueUiState.ServerError -> {
                StaffProblemMessage(StaffProblem.SERVER, onRetry)
            }

            ReviewQueueUiState.Forbidden -> {
                StaffProblemMessage(StaffProblem.FORBIDDEN, onBack)
            }
        }
    }
}

private const val DECISION_KEY = "decyzja"
private const val REFUSAL_KEY = "odmowa"
private const val EMPTY_KEY = "pusta"
private const val MAP_KEY = "mapa"
private val NO_BUILDINGS: JsonElement = JsonObject(emptyMap())

@Composable
private fun WaitingHeader(isMap: Boolean, onChange: () -> Unit) {
    val hasIcon = !currentLayoutFit().isLargeText
    val title = @Composable { SectionTitle(stringResource(R.string.kolejka_do_sprawdzenia)) }
    if (hasIcon) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { title() }
            QueueViewSwitch(isMap = isMap, hasIcon = true, onChange = onChange)
        }
    } else {
        Column {
            title()
            QueueViewSwitch(isMap = isMap, hasIcon = false, onChange = onChange)
        }
    }
}

@Composable
private fun Queue(
    state: ReviewQueueUiState.Ready,
    decided: ReviewDecision?,
    buildings: JsonElement,
    onOpen: (String) -> Unit,
    onClaim: (String) -> Unit,
) {
    var isMap by remember { mutableStateOf(false) }
    CardGrid(spacing = Odstepy.m) {
        decided?.let { decision -> cardSection(key = DECISION_KEY) { DecisionMessage(decision) } }
        state.refusal?.let { refusal ->
            cardSection(key = REFUSAL_KEY) {
                StaffResultMessage(
                    title = stringResource(refusal.titleRes()),
                    message = stringResource(refusal.messageRes()),
                    isAnnounced = false,
                )
            }
        }
        section(R.string.kolejka_wziete, state.mine) { mine -> QueueCard(mine, isMine = true) { onOpen(mine.id) } }
        if (state.waiting.isEmpty()) {
            cardSection(key = EMPTY_KEY) {
                Text(stringResource(R.string.kolejka_pusta), style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            cardSection(key = R.string.kolejka_do_sprawdzenia) {
                WaitingHeader(isMap = isMap, onChange = { isMap = !isMap })
            }
            if (isMap) {
                cardSection(key = MAP_KEY) { QueueMap(state = state, buildings = buildings) }
            } else {
                items(state.waiting, key = { it.id }) { waiting ->
                    QueueCard(waiting, isMine = false) { onClaim(waiting.id) }
                }
            }
        }
    }
}

@StringRes
private fun ClaimRefusal.titleRes(): Int =
    when (this) {
        ClaimRefusal.TAKEN -> R.string.kolejka_zajete
        ClaimRefusal.OWN -> R.string.kolejka_wlasne
        ClaimRefusal.TRY_LATER -> R.string.kolejka_nie_wzieto
        ClaimRefusal.PHOTOS_MISSING -> R.string.kolejka_bez_zdjec
    }

@StringRes
private fun ClaimRefusal.messageRes(): Int =
    when (this) {
        ClaimRefusal.TAKEN -> R.string.kolejka_zajete_wybierz
        ClaimRefusal.OWN -> R.string.kolejka_wlasne_wybierz
        ClaimRefusal.TRY_LATER -> R.string.kolejka_za_chwile
        ClaimRefusal.PHOTOS_MISSING -> R.string.kolejka_bez_zdjec_pozniej
    }

@Composable
private fun DecisionMessage(decision: ReviewDecision) {
    val title =
        when (decision) {
            ReviewDecision.ACCEPTED -> R.string.kolejka_przyjete
            ReviewDecision.REJECTED -> R.string.kolejka_odrzucone
        }
    FocusedResult(result = decision, isNew = true) { StaffResultMessage(stringResource(title), isAnnounced = false) }
}

private fun LazyStaggeredGridScope.section(
    @StringRes title: Int,
    submissions: List<Submission>,
    card: @Composable (Submission) -> Unit,
) {
    if (submissions.isEmpty()) return
    cardSection(key = title) {
        SectionTitle(stringResource(title))
    }
    items(submissions, key = { it.id }) { card(it) }
}
