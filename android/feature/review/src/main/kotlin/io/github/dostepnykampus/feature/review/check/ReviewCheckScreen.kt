/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.review.check

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Obramowania
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.ListScreenFrame
import io.github.dostepnykampus.core.designsystem.card.StaffResultMessage
import io.github.dostepnykampus.core.designsystem.marking.BarrierTypeField
import io.github.dostepnykampus.core.designsystem.marking.SeverityChoice
import io.github.dostepnykampus.core.designsystem.status.LoadingMessage
import io.github.dostepnykampus.core.designsystem.status.OfflinePill
import io.github.dostepnykampus.core.designsystem.status.StaffProblem
import io.github.dostepnykampus.core.designsystem.status.StaffProblemMessage
import io.github.dostepnykampus.core.designsystem.submission.nameRes
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import io.github.dostepnykampus.feature.review.R
import io.github.dostepnykampus.feature.review.navigation.ReviewDecision

/**
 * R2 „Sprawdzenie zgłoszenia” [submissionId] ze stanem z modelu widoku.
 *
 * Wymagania: US10, US10.2, US10.8
 *
 * @param submissionId identyfikator sprawdzanego zgłoszenia
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel stan ekranu; w aplikacji z grafu Hilt
 */
@Composable
fun ReviewCheckScreen(
    submissionId: String,
    actions: ReviewCheckActions,
    modifier: Modifier = Modifier,
    viewModel: ReviewCheckViewModel =
        hiltViewModel<ReviewCheckViewModel, ReviewCheckViewModel.Factory>(
            key = submissionId,
            creationCallback = { factory -> factory.create(submissionId) },
        ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val decision =
        DecisionActions(
            onAccept = { viewModel.accept { actions.onDecided(ReviewDecision.ACCEPTED) } },
            onReject = { choice ->
                val done = { actions.onDecided(ReviewDecision.REJECTED) }
                viewModel.reject(reason = choice.reason, duplicateOf = choice.duplicateOf, onDone = done)
            },
            onType = viewModel::pickType,
            onSeverity = viewModel::pickSeverity,
        )
    ReviewCheckContent(
        state = state,
        actions = actions,
        decision = decision,
        onRetry = viewModel::refresh,
        modifier = modifier,
    )
}

/**
 * Widok R2 bez modelu widoku: dane zgłoszenia, decyzja, komunikaty, wczytywanie i stany wspólne.
 *
 * Wymagania: US10, US10.2, US10.8, BR-3, BR-11, NFR-50
 *
 * @param state stan ekranu
 * @param actions czynności ekranu
 * @param decision „Przyjmij” i „Odrzuć”
 * @param onRetry „Spróbuj ponownie”
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
internal fun ReviewCheckContent(
    state: CheckUiState,
    actions: ReviewCheckActions,
    decision: DecisionActions,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ListScreenFrame(
        title = stringResource(R.string.sprawdzenie_naglowek),
        onBack = actions.onBack,
        modifier = modifier,
    ) {
        when (state) {
            CheckUiState.Loading -> LoadingMessage(stringResource(R.string.sprawdzenie_wczytujemy))
            is CheckUiState.Ready -> Check(state = state, decision = decision, onCover = actions.onCover)
            CheckUiState.Offline -> StaffProblemMessage(StaffProblem.OFFLINE, onRetry)
            CheckUiState.ServerError -> StaffProblemMessage(StaffProblem.SERVER, onRetry)
            CheckUiState.Forbidden -> StaffProblemMessage(StaffProblem.FORBIDDEN, actions.onBack)
        }
    }
}

@Composable
private fun Check(
    state: CheckUiState.Ready,
    decision: DecisionActions,
    onCover: (photoId: String, photoUrl: String) -> Unit,
) {
    val similar = remember(state.similar, state.similarPhotos) { SimilarReports(state.similar, state.similarPhotos) }
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.m),
    ) {
        if (state.notice == CheckNotice.OFFLINE) OfflinePill()
        state.notice?.refusalTexts()?.let { (title, message) ->
            StaffResultMessage(title = stringResource(title), message = stringResource(message), isAnnounced = true)
        }
        if (state.notice == CheckNotice.CHANGED) {
            val names = state.changed.map { stringResource(it.nameRes()).lowercase() }.joinToString(separator = ", ")
            val detail = if (names.isEmpty()) null else stringResource(R.string.sprawdzenie_zmienione_pola, names)
            val lines = listOfNotNull(stringResource(R.string.sprawdzenie_zmienione_sprawdz), detail)
            StaffResultMessage(
                title = stringResource(R.string.sprawdzenie_zmienione),
                message = lines.joinToString(separator = "\n"),
                isAnnounced = false,
            )
        }
        SubmissionDetails(shown = state, onCover = onCover)
        if (state.submission.content.kind == SubmissionKind.QUICK) QuickChoice(state = state, decision = decision)
        SimilarList(similar)
        HorizontalDivider(thickness = Obramowania.ramka, color = MaterialTheme.colorScheme.outlineVariant)
        Decision(
            similar = similar,
            allowsDuplicate = state.submission.content.kind != SubmissionKind.ENTRANCE_MARKING,
            notice = state.notice,
            actions = decision,
        )
    }
}

@Composable
private fun QuickChoice(state: CheckUiState.Ready, decision: DecisionActions) {
    val isMissing = state.notice == CheckNotice.TYPE_MISSING
    val typeField = remember { BringIntoViewRequester() }
    val severityField = remember { BringIntoViewRequester() }
    LaunchedEffect(state.missingAttempts) {
        if (isMissing) (if (state.quickType == null) typeField else severityField).bringIntoView()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
        BarrierTypeField(
            type = state.quickType,
            onPick = decision.onType,
            modifier = Modifier.bringIntoViewRequester(typeField),
            firstGroup = state.submission.content.barrierGroup,
            isError = isMissing && state.quickType == null,
        )
        SeverityChoice(
            severity = state.quickSeverity,
            onPick = decision.onSeverity,
            modifier = Modifier.bringIntoViewRequester(severityField),
            isError = isMissing && state.quickSeverity == null,
        )
    }
}

private fun CheckNotice.refusalTexts(): Pair<Int, Int>? =
    when (this) {
        CheckNotice.TAKEN -> R.string.sprawdzenie_u_innej_osoby to R.string.sprawdzenie_wroc_do_kolejki
        CheckNotice.REFUSED -> R.string.sprawdzenie_nieprzyjeta to R.string.sprawdzenie_sprawdz_pola
        CheckNotice.BUSY -> R.string.sprawdzenie_serwer_zajety to R.string.sprawdzenie_za_chwile
        CheckNotice.REASON_MISSING, CheckNotice.TYPE_MISSING, CheckNotice.CHANGED, CheckNotice.OFFLINE -> null
    }
