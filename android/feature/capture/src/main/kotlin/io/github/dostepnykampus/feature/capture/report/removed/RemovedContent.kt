/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.removed

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.marking.BarrierPhoto
import io.github.dostepnykampus.core.designsystem.marking.barrierPlace
import io.github.dostepnykampus.core.designsystem.marking.nameRes
import io.github.dostepnykampus.core.designsystem.marking.nearEntrance
import io.github.dostepnykampus.core.designsystem.status.ProblemText
import io.github.dostepnykampus.core.designsystem.time.campusDay
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.photo.PhotoPaths
import io.github.dostepnykampus.feature.capture.report.form.ExitDialog
import io.github.dostepnykampus.feature.capture.report.form.PhotoSection
import io.github.dostepnykampus.feature.capture.report.form.ReportFrame
import io.github.dostepnykampus.feature.capture.report.form.SendFailure

/**
 * Treść C7 „Usunięcie bariery” dla stanu [state], bez ViewModelu: dane zgłoszenia przyjętego bez edycji, nowe
 * zdjęcie miejsca, błąd walidacji albo zapisu i przypięte „Wyślij do sprawdzenia”. „Wstecz” po zrobieniu zdjęcia
 * pyta „Wyjść bez zapisu?” jak C2. Dzień sprawdzenia liczy się
 * w strefie czasu kampusu, nie telefonu.
 *
 * Wymagania: US8.4, US7.4, BR-19, NFR-7, NFR-23, NFR-25, NFR-52
 *
 * @param state stan ekranu
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
fun RemovedContent(state: RemovedUiState, actions: RemovedActions, modifier: Modifier = Modifier) {
    val hasInput = state.isEditable && state.photo != null
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (hasInput) isLeaving = true else actions.onBack() }
    BackHandler(enabled = hasInput) { isLeaving = true }
    ReportFrame(
        modifier = modifier,
        title = stringResource(R.string.usuniecie_naglowek),
        onBack = back,
        actionText = stringResource(R.string.usuniecie_wyslij),
        onSubmit = actions.onSend,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Odstepy.m),
            verticalArrangement = Arrangement.spacedBy(Odstepy.m),
        ) {
            val isRejected = state.stage == RemovedStage.SAVE_REJECTED
            if (isRejected || state.stage == RemovedStage.SAVE_FAILED) SendFailure(isRejected, actions.onSend)
            state.previous?.let { Accepted(barrier = it, state = state) }
            PhotoSection(
                photos = PhotoPaths(listOfNotNull(state.photo?.path)),
                camera = actions.camera,
                title = stringResource(R.string.usuniecie_nowe_zdjecie),
            ) {
                if (state.isPhotoMissing) {
                    ProblemText(text = stringResource(R.string.usuniecie_brak_zdjecia))
                }
            }
            Text(stringResource(R.string.usuniecie_zostaje))
        }
        if (isLeaving) ExitDialog(onConfirmExit = actions.onBack, onStay = { isLeaving = false })
    }
}

@Composable
private fun Accepted(barrier: AcceptedBarrier, state: RemovedUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Text(
            text = stringResource(barrier.type?.nameRes() ?: R.string.moje_typ_nieznany),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = Typografia.wyroznienieWaga,
        )
        val place =
            barrierPlace(
                symbol = barrier.buildingSymbol,
                name = state.buildingName,
                entrance = state.entranceName,
                floor = barrier.floor,
                floorNumberFormat = R.string.zgloszenie_numer_pietra,
            )
        Text(place)
        state.nearest?.let { Text(nearEntrance(entrance = it.entrance, meters = it.meters)) }
        barrier.verifiedAt?.let { verified ->
            val text = stringResource(R.string.usuniecie_sprawdzone, campusDay(verified))
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BarrierPhoto(url = barrier.photoUrl, type = barrier.type)
    }
}
