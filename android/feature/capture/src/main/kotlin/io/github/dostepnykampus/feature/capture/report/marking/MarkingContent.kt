/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.marking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.card.GroupFrame
import io.github.dostepnykampus.core.designsystem.choice.ChoiceOption
import io.github.dostepnykampus.core.designsystem.marking.AssessmentLine
import io.github.dostepnykampus.core.designsystem.marking.MarkingSign
import io.github.dostepnykampus.core.designsystem.marking.barrierPlace
import io.github.dostepnykampus.core.designsystem.status.ProblemText
import io.github.dostepnykampus.core.designsystem.text.SectionTitle
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.photo.PhotoPaths
import io.github.dostepnykampus.feature.capture.report.form.ExitDialog
import io.github.dostepnykampus.feature.capture.report.form.PhotoSection
import io.github.dostepnykampus.feature.capture.report.form.ReportFrame
import io.github.dostepnykampus.feature.capture.report.form.SendFailure

private val Choices = listOf(EntranceMarking.ACCESSIBLE, EntranceMarking.INACCESSIBLE)

/**
 * Treść C6 „Zmiana oznaczenia wejścia” dla stanu [state], bez ViewModelu: obecne oznaczenie wejścia, wybór nowego,
 * zdjęcie wejścia, błędy walidacji i zapisu oraz przypięte „Wyślij do sprawdzenia”. „Wstecz” po wyborze albo
 * zdjęciu pyta „Wyjść bez zapisu?” jak C2.
 *
 * Wymagania: US17.2, US17.3, US7.4, BR-24, BR-7, NFR-7, NFR-21, NFR-23, NFR-25, NFR-52
 *
 * @param state stan ekranu
 * @param actions czynności ekranu
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
fun MarkingContent(state: MarkingUiState, actions: MarkingActions, modifier: Modifier = Modifier) {
    val hasInput = state.isEditable && (state.chosen != null || state.photo != null)
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    val back: () -> Unit = { if (hasInput) isLeaving = true else actions.onBack() }
    BackHandler(enabled = hasInput) { isLeaving = true }
    ReportFrame(
        modifier = modifier,
        title = stringResource(R.string.zmiana_oznaczenia_naglowek),
        onBack = back,
        actionText = stringResource(R.string.usuniecie_wyslij),
        onSubmit = actions.onSend,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Odstepy.m),
            verticalArrangement = Arrangement.spacedBy(Odstepy.m),
        ) {
            val isRejected = state.stage == MarkingStage.SAVE_REJECTED
            if (isRejected || state.stage == MarkingStage.SAVE_FAILED) SendFailure(isRejected, actions.onSend)
            state.entrance?.let { CurrentMarking(entrance = it, buildingName = state.buildingName) }
            NewMarking(state = state, onChoose = actions.onChoose)
            PhotoSection(
                photos = PhotoPaths(listOfNotNull(state.photo?.path)),
                camera = actions.camera,
                title = stringResource(R.string.zmiana_oznaczenia_zdjecie),
            ) {
                if (state.isPhotoMissing) ProblemText(stringResource(R.string.zmiana_oznaczenia_brak_zdjecia))
            }
            Text(stringResource(R.string.zmiana_oznaczenia_sprawdzi))
        }
        if (isLeaving) ExitDialog(onConfirmExit = actions.onBack, onStay = { isLeaving = false })
    }
}

@Composable
private fun CurrentMarking(entrance: Entrance, buildingName: String?) {
    GroupFrame {
        Column(
            modifier = Modifier.padding(vertical = Odstepy.s),
            verticalArrangement = Arrangement.spacedBy(Odstepy.s),
        ) {
            Text(
                text = stringResource(R.string.zmiana_oznaczenia_obecne),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MarkingSign(marking = entrance.marking)
            entrance.assessment?.let { AssessmentLine(it) }
            Text(
                text = entrance.name ?: stringResource(R.string.zmiana_oznaczenia_bez_nazwy),
                fontWeight = Typografia.wyroznienieWaga,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(barrierPlace(symbol = entrance.buildingSymbol, name = buildingName, entrance = null, floor = null))
        }
    }
}

@Composable
private fun NewMarking(state: MarkingUiState, onChoose: (EntranceMarking) -> Unit) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        SectionTitle(stringResource(R.string.zmiana_oznaczenia_nowe))
        if (state.isChoiceMissing) {
            ProblemText(stringResource(R.string.zmiana_oznaczenia_wybierz))
        }
        Choices.forEach { option ->
            val isChosen = option == state.chosen
            MarkingOption(
                option = option,
                isChosen = isChosen,
                isConfirming = isChosen && state.isConfirming,
                isError = state.isChoiceMissing,
            ) {
                onChoose(option)
            }
        }
    }
}

@Composable
private fun MarkingOption(
    option: EntranceMarking,
    isChosen: Boolean,
    isConfirming: Boolean,
    isError: Boolean,
    onChoose: () -> Unit,
) {
    ChoiceOption(
        isChosen = isChosen,
        onChoose = onChoose,
        modifier = Modifier.heightIn(min = CeleDotyku.przycisk),
        isError = isError,
        details = {
            if (isConfirming) {
                Text(
                    text = stringResource(R.string.zmiana_oznaczenia_potwierdzasz),
                    modifier = Modifier.padding(top = Odstepy.xs),
                )
            }
        },
    ) {
        MarkingSign(marking = option)
    }
}
