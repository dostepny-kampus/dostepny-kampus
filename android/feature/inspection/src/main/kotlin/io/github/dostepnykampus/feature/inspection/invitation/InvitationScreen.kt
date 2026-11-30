/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.invitation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.ActionScreenFrame
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.designsystem.card.StaffResultMessage
import io.github.dostepnykampus.core.designsystem.choice.ChoiceOption
import io.github.dostepnykampus.core.designsystem.status.FocusedResult
import io.github.dostepnykampus.core.designsystem.status.ProblemText
import io.github.dostepnykampus.core.designsystem.status.StaffProblem
import io.github.dostepnykampus.core.designsystem.status.StaffProblemMessage
import io.github.dostepnykampus.core.designsystem.text.SectionTitle
import io.github.dostepnykampus.core.model.StaffRole
import io.github.dostepnykampus.feature.inspection.R

/**
 * K2 „Zaproś osobę” ze stanem z modelu widoku.
 *
 * Wymagania: US12.1
 *
 * @param onBack powrót do konta
 * @param onLeave powrót do mapy przy braku uprawnień
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel stan zaproszenia; w aplikacji z grafu Hilt
 */
@Composable
fun InvitationScreen(
    onBack: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: InvitationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    InvitationContent(
        state = state,
        onBack = onBack,
        onLeave = onLeave,
        onEdit = viewModel::edit,
        onChoose = viewModel::choose,
        onSend = viewModel::send,
        modifier = modifier,
    )
}

/**
 * Widok K2 bez modelu widoku: adres, rola, wynik zaproszenia, błędy danych i stany wspólne.
 *
 * Wymagania: US12.1, US12.2, NFR-50, NFR-52
 *
 * @param state stan ekranu
 * @param onBack powrót do konta
 * @param onLeave powrót do mapy przy braku uprawnień
 * @param onEdit zmiana adresu
 * @param onChoose wybór roli
 * @param onSend „Wyślij zaproszenie” i „Spróbuj ponownie”
 * @param modifier wymiary nadane przez aplikację
 */
@Composable
fun InvitationContent(
    state: InvitationUiState,
    onBack: () -> Unit,
    onLeave: () -> Unit,
    onEdit: (String) -> Unit,
    onChoose: (StaffRole) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val problem = problemOf(state.stage)
    ActionScreenFrame(
        title = stringResource(R.string.zaproszenie_naglowek),
        onBack = onBack,
        modifier = modifier,
        actions = { if (problem == null) PinnedActionBar { SendButton(onSend) } },
    ) {
        if (problem != null) {
            val onAction = if (problem == StaffProblem.FORBIDDEN) onLeave else onSend
            StaffProblemMessage(problem = problem, onAction = onAction)
        } else {
            InvitationBody(state = state, onEdit = onEdit, onChoose = onChoose)
        }
    }
}

@Composable
private fun InvitationBody(state: InvitationUiState, onEdit: (String) -> Unit, onChoose: (StaffRole) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(Odstepy.m),
        verticalArrangement = Arrangement.spacedBy(Odstepy.m),
    ) {
        Message(state)
        EmailField(
            email = state.email,
            isWrong = InvitationProblem.EMAIL in state.problems,
            onEdit = onEdit,
        )
        Roles(
            chosen = state.role,
            isMissing = InvitationProblem.ROLE in state.problems,
            isFirstProblem = InvitationProblem.EMAIL !in state.problems,
            onChoose = onChoose,
        )
    }
}

private fun problemOf(stage: InvitationStage): StaffProblem? =
    when (stage) {
        InvitationStage.OFFLINE -> StaffProblem.OFFLINE
        InvitationStage.SERVER_ERROR -> StaffProblem.SERVER
        InvitationStage.FORBIDDEN -> StaffProblem.FORBIDDEN
        InvitationStage.IDLE, InvitationStage.SENDING, InvitationStage.SENT, InvitationStage.ROLE_ADDED -> null
        InvitationStage.ROLE_ALREADY_GRANTED -> null
    }

@Composable
private fun SendButton(onSend: () -> Unit) {
    PinnedButton(
        text = stringResource(R.string.zaproszenie_wyslij),
        onClick = onSend,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Message(state: InvitationUiState) {
    val role = state.addedRole?.let { stringResource(genitiveOf(it)) }
    val title =
        when (state.stage) {
            InvitationStage.SENT -> stringResource(R.string.zaproszenie_wyslane)
            InvitationStage.ROLE_ADDED -> stringResource(R.string.zaproszenie_konto_istnieje)
            InvitationStage.ROLE_ALREADY_GRANTED -> role?.let { stringResource(R.string.zaproszenie_rola_juz_jest, it) }
            InvitationStage.IDLE, InvitationStage.SENDING -> return
            InvitationStage.OFFLINE, InvitationStage.SERVER_ERROR, InvitationStage.FORBIDDEN -> return
        }
    val message =
        when (state.stage) {
            InvitationStage.ROLE_ADDED -> role?.let { stringResource(R.string.zaproszenie_rola_dodana, it) }
            InvitationStage.ROLE_ALREADY_GRANTED -> stringResource(R.string.zaproszenie_nic_nie_zmienione)
            InvitationStage.IDLE, InvitationStage.SENDING, InvitationStage.SENT -> null
            InvitationStage.OFFLINE, InvitationStage.SERVER_ERROR, InvitationStage.FORBIDDEN -> null
        }
    StaffResultMessage(title = title.orEmpty(), message = message)
}

@Composable
private fun EmailField(email: String, isWrong: Boolean, onEdit: (String) -> Unit) {
    val title = stringResource(R.string.zaproszenie_adres)
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        SectionTitle(title)
        if (isWrong) {
            FocusedResult(result = Unit, isNew = true) {
                ProblemText(stringResource(R.string.zaproszenie_adres_niepelny))
            }
        }
        OutlinedTextField(
            value = email,
            onValueChange = onEdit,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
            isError = isWrong,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
    }
}

@Composable
private fun Roles(chosen: StaffRole?, isMissing: Boolean, isFirstProblem: Boolean, onChoose: (StaffRole) -> Unit) {
    Column(modifier = Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        SectionTitle(stringResource(R.string.zaproszenie_rola))
        if (isMissing) {
            FocusedResult(result = Unit, isNew = isFirstProblem) {
                ProblemText(stringResource(R.string.zaproszenie_wybierz_role))
            }
        }
        StaffRole.entries.forEach { role ->
            RoleOption(role = role, isChosen = role == chosen, isMissing = isMissing) { onChoose(role) }
        }
    }
}

@Composable
private fun RoleOption(role: StaffRole, isChosen: Boolean, isMissing: Boolean, onClick: () -> Unit) {
    ChoiceOption(isChosen = isChosen, onChoose = onClick, isError = isMissing) {
        Text(
            text = stringResource(nameOf(role)),
            fontWeight = Typografia.wyroznienieWaga,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
