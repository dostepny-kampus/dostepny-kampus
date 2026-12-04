/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.bar.ActionScreenFrame
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.card.PrimaryAction
import io.github.dostepnykampus.core.designsystem.status.FocusedResult
import io.github.dostepnykampus.core.designsystem.status.ProblemText
import io.github.dostepnykampus.core.designsystem.step.StepProgress
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.location.LocationPermissionGate
import io.github.dostepnykampus.feature.capture.navigation.ReportRoute
import io.github.dostepnykampus.feature.capture.navigation.ReportStep
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filter
import java.io.File

private const val STEPS_BEFORE_SENDING = 3

/**
 * V4 Zgłoszenie szybkie na kroku z [route]: zdjęcie, grupa barier z piętrem, wysłanie i potwierdzenie (`SENT`).
 * Kroki przed wysłaniem wymagają zgody na dokładną lokalizację, a pozycja jest ustalana od kroku 1; zgłoszenie
 * przy wejściu albo obiekcie planu wybranym w arkuszu bierze miejsce z niego, bez tej zgody i bez pytania o piętro.
 * „Wstecz” z kroku 1 ze zdjęciem i „Zrezygnuj” przy „Brak pozycji” pytają o rezygnację; „Tak, zrezygnuj” usuwa
 * zdjęcie i wraca z kroku 1 do ekranu sprzed V4, a z kroku 3 na mapę.
 *
 * Wymagania: US4.1, NFR-27, BR-8, BR-14, BR-G2, UC7
 *
 * @param route krok z danymi wcześniejszych kroków
 * @param actions czynności nawigatora
 * @param modifier wymiary nadane przez aplikację
 * @param models modele widoku podane z zewnątrz; brakujące z grafu Hilt
 */
@Composable
fun QuickReportScreen(
    route: ReportRoute,
    actions: QuickReportActions,
    modifier: Modifier = Modifier,
    models: QuickReportModels = QuickReportModels(),
) {
    val isPhotoTaken = route.step == ReportStep.PHOTO && route.photoPath != null
    var isLeaving by rememberSaveable { mutableStateOf(false) }
    var isPickingPlace by rememberSaveable { mutableStateOf(false) }
    if (isPickingPlace && route.step == ReportStep.SEND) {
        BackHandler { isPickingPlace = false }
        val send = models.sendModel()
        QuickPlaceMap(
            onConfirm = { point ->
                send.choose(point)
                isPickingPlace = false
            },
            onBack = { isPickingPlace = false },
            modifier = modifier,
            given = models.map,
        )
        return
    }
    BackHandler(enabled = isPhotoTaken) { isLeaving = true }
    val slot = remember { QuickPinnedSlot() }
    ActionScreenFrame(
        title = stringResource(R.string.szybkie_naglowek),
        onBack = { if (isPhotoTaken) isLeaving = true else actions.onBack() },
        modifier = modifier,
        actions = { slot.content?.let { PinnedActionBar(content = it) } },
    ) {
        if (route.step == ReportStep.SENT && route.isSavedOffline) QuickOfflineLine(models.offline)
        Column(
            modifier = Modifier.fillMaxWidth().padding(Odstepy.m),
            verticalArrangement = Arrangement.spacedBy(Odstepy.m),
        ) {
            if (route.step == ReportStep.SENT) {
                FocusedResult(result = route.isSavedOffline, isNew = true) {
                    QuickSentMessage(isSavedOffline = route.isSavedOffline)
                }
                MainButton(text = stringResource(R.string.szybkie_wroc_do_mapy), onClick = actions.onBackToMap)
            } else {
                QuickSteps(
                    route = route,
                    actions = actions,
                    models = models,
                    slot = slot,
                    onGiveUp = { isLeaving = true },
                    onPickPlace = { isPickingPlace = true },
                )
            }
        }
        if (isLeaving) {
            QuickLeaveQuestion(onLeave = { leave(route, actions) }, onStay = { isLeaving = false })
        }
    }
}

@Composable
private fun QuickSteps(
    route: ReportRoute,
    actions: QuickReportActions,
    models: QuickReportModels,
    slot: QuickPinnedSlot,
    onGiveUp: () -> Unit,
    onPickPlace: () -> Unit,
) {
    val onBackToMap = if (route.photoPath == null) actions.onBackToMap else onGiveUp
    val step: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(Odstepy.m)) {
            QuickStep(
                route = route,
                actions = actions,
                models = models,
                slot = slot,
                onGiveUp = onGiveUp,
                onPickPlace = onPickPlace,
                onBackToMap = onBackToMap,
            )
        }
    }
    if (route.isPlaceChosen) {
        step()
    } else {
        LocationPermissionGate(
            permission = { state, onAllow, onOpenSettings ->
                QuickLocationPermission(
                    slot = slot,
                    state = state,
                    onAllow = onAllow,
                    onOpenSettings = onOpenSettings,
                    onBackToMap = onBackToMap,
                )
            },
            content = step,
        )
    }
}

private fun leave(route: ReportRoute, actions: QuickReportActions) {
    route.photoPath?.let { File(it).delete() }
    if (route.step == ReportStep.PHOTO) actions.onBack() else actions.onBackToMap()
}

@Composable
private fun ColumnScope.QuickStep(
    route: ReportRoute,
    actions: QuickReportActions,
    models: QuickReportModels,
    slot: QuickPinnedSlot,
    onGiveUp: () -> Unit,
    onPickPlace: () -> Unit,
    onBackToMap: () -> Unit,
) {
    val where = models.sendModel()
    if (route.step == ReportStep.SEND) ObserveQuickSend(stage = where.stage, onComplete = actions.onSent)
    val isEnabled = if (route.isPlaceChosen) true else where.locationEnabled.collectAsStateWithLifecycle().value
    if (isEnabled != true) {
        if (isEnabled == false) QuickLocationOff(slot = slot, onBackToMap = onBackToMap)
        return
    }
    SideEffect { where.start(route.entranceId, route.place) }
    val step = route.step.ordinal + 1
    StepProgress(step = step, count = STEPS_BEFORE_SENDING, label = stringResource(R.string.szybkie_krok, step))
    when (route.step) {
        ReportStep.PHOTO -> {
            val lookup by where.lookup.collectAsStateWithLifecycle()
            if (route.photoPath == null && lookup == QuickLookup.Outside) {
                QuickOutsideGrounds(slot = slot, onRetry = where::retry, onBackToMap = onBackToMap)
            } else {
                QuickPhotoContent(route = route, actions = actions, models = models, slot = slot)
            }
        }

        ReportStep.GROUP -> {
            QuickGroupStep(route = route, onNext = actions.onNext, where = where)
        }

        ReportStep.SEND, ReportStep.SENT -> {
            route.quickReport()?.let { report ->
                QuickSendStep(
                    route = route,
                    report = report,
                    onGiveUp = onGiveUp,
                    onPickPlace = onPickPlace,
                    viewModel = where,
                )
            }
        }
    }
}

@Composable
private fun QuickPhotoContent(
    route: ReportRoute,
    actions: QuickReportActions,
    models: QuickReportModels,
    slot: QuickPinnedSlot,
) {
    val entrances = models.entrances
    val photoTranscoder = models.photoTranscoder
    route.entranceId?.let { id ->
        if (entrances == null) QuickEntranceLine(id = id) else QuickEntranceLine(id = id, entrances = entrances)
    }
    route.place?.let { Text(placeLine(it)) }
    if (photoTranscoder == null) {
        QuickPhotoStep(route = route, onNext = actions.onNext, slot = slot)
    } else {
        QuickPhotoStep(route = route, onNext = actions.onNext, slot = slot, transcoder = photoTranscoder)
    }
}

@Composable
private fun ObserveQuickSend(stage: StateFlow<QuickSendStage>, onComplete: (Boolean) -> Unit) {
    val sent by rememberUpdatedState(onComplete)
    LaunchedEffect(stage) {
        stage
            .filter { it == QuickSendStage.SENT || it == QuickSendStage.SAVED_OFFLINE }
            .collect { sent(it == QuickSendStage.SAVED_OFFLINE) }
    }
}

@Composable
private fun QuickReportModels.sendModel(): QuickSendViewModel = send ?: hiltViewModel()

@Composable
private fun QuickEntranceLine(id: String, entrances: QuickEntranceViewModel = hiltViewModel()) {
    val updates = remember(entrances, id) { entrances.entrance(id) }
    val entrance by updates.collectAsStateWithLifecycle(initialValue = null)
    entrance?.let { Text(entranceLine(it)) }
}

@Composable
private fun QuickGroupStep(route: ReportRoute, onNext: (ReportRoute) -> Unit, where: QuickSendViewModel) {
    var asked by rememberSaveable { mutableStateOf<BarrierGroup?>(null) }
    val lookup by where.lookup.collectAsStateWithLifecycle()
    val isInBuilding =
        when (val found = lookup) {
            is QuickLookup.Found -> found.position.isInBuilding
            QuickLookup.Outside -> false
            else -> null
        }
    val building = (lookup as? QuickLookup.Found)?.position?.takeIf { it.isInBuilding }?.buildingSymbol
    val floors by where.floorChoices.collectAsStateWithLifecycle()
    val group = asked
    if (group == null) {
        QuickGroupQuestion(selected = route.group, onGroup = { chosen ->
            val isAskingFloor = !route.isPlaceChosen && chosen.asksFloor(isInBuilding)
            if (isAskingFloor) asked = chosen else onNext(route.copy(group = chosen))
        })
    } else {
        BackHandler { asked = null }
        QuickFloorQuestion(group = group, floors = QuickFloors(floors), building = building, onFloor = { answer ->
            val floor = answer.floor
            val answered = route.copy(floorNumber = answer.number, floorId = floor?.id, floorLabel = floor?.label)
            onNext(answered.copy(group = group, isFloorAsked = true))
        })
    }
}

@Composable
private fun ColumnScope.QuickSendStep(
    route: ReportRoute,
    report: QuickReport,
    onGiveUp: () -> Unit,
    onPickPlace: () -> Unit,
    viewModel: QuickSendViewModel,
) {
    val lookup by viewModel.lookup.collectAsStateWithLifecycle()
    val stage by viewModel.stage.collectAsStateWithLifecycle()
    QuickSendSummary(report = report, isFloorAsked = route.isFloorAsked, lookup = lookup)
    if (lookup == QuickLookup.Lost || lookup == QuickLookup.Outside) {
        val outlineModifier = Modifier.fillMaxWidth().heightIn(min = CeleDotyku.przycisk)
        MainButton(text = stringResource(R.string.szybkie_wybierz_na_mapie), onClick = onPickPlace)
        OutlinedAction(viewModel::retry, outlineModifier) { Text(stringResource(R.string.formularz_sprobuj_ponownie)) }
        OutlinedAction(onGiveUp, outlineModifier) { Text(stringResource(R.string.szybkie_zrezygnuj)) }
    } else {
        if (stage == QuickSendStage.FAILED) ProblemText(text = stringResource(R.string.formularz_blad_zapisu))
        MainButton(
            text = stringResource(R.string.szybkie_wyslij),
            onClick = { viewModel.send(report) },
            isEnabled = lookup is QuickLookup.Found && stage != QuickSendStage.SENDING,
        )
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit, isEnabled: Boolean = true) {
    PrimaryAction(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text)
    }
}
