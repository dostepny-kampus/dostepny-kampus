/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.designsystem.Typografia
import io.github.dostepnykampus.core.designsystem.bar.PinnedActionBar
import io.github.dostepnykampus.core.designsystem.bar.PinnedButton
import io.github.dostepnykampus.core.designsystem.card.OutlinedAction
import io.github.dostepnykampus.core.designsystem.status.OfflineLine
import io.github.dostepnykampus.core.designsystem.status.ProblemText
import io.github.dostepnykampus.core.location.GnssSystem
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.feature.capture.R
import io.github.dostepnykampus.feature.capture.location.MeasureFrame
import io.github.dostepnykampus.feature.capture.location.WithLocationPermission
import io.github.dostepnykampus.feature.capture.location.locationSettings
import io.github.dostepnykampus.feature.capture.navigation.ReportFormRoute
import java.util.Locale

private val POLISH = Locale.forLanguageTag("pl-PL")

/**
 * C1 Pomiar pozycji: szukanie satelitów, pomiar 30 s i „Pomiar zakończony”. Dokładność i satelity są
 * tekstem, nie tylko na mapie nieba, a dokładność ma dopisek „szacunek”. „Powtórz pomiar”
 * działa w każdym stanie, bez limitu. Bez zgody na lokalizację pokazuje prośbę o nią, a przy
 * wyłączonej lokalizacji w telefonie „Otwórz ustawienia” lokalizacji.
 * Po pomiarze podpowiada budynek, a po decyzji o budynku „Dalej” otwiera C2.
 *
 * Wymagania: US6.1, NFR-18, US6.5, NFR-2, NFR-23, NFR-27, UC7, US6.2, US6, NFR-15
 *
 * @param onBack „Wstecz” do ekranu, z którego otwarto C1
 * @param onNext „Dalej” z trasą C2 i miejscem z pomiaru
 * @param modifier wymiary nadane przez aplikację
 * @param viewModel pomiar; w aplikacji z grafu Hilt, w testach ze źródłami testowymi
 * @param offlineModel połączenie do linii „Bez internetu”; w aplikacji z grafu Hilt
 * @param pathsModel ścieżki dostosowane dla mapy korekty; w aplikacji z grafu Hilt
 */
@Composable
fun MeasureScreen(
    onBack: () -> Unit,
    onNext: (ReportFormRoute) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeasureViewModel = hiltViewModel(),
    offlineModel: MeasureOfflineViewModel = hiltViewModel(),
    pathsModel: MeasurePathsViewModel = hiltViewModel(),
) {
    WithLocationPermission(onBack = onBack) {
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val connection by offlineModel.connection.collectAsStateWithLifecycle()
        val buildings by viewModel.buildings.collectAsStateWithLifecycle()
        val isRestarted by viewModel.restarted.collectAsStateWithLifecycle()
        MeasureContent(
            state = state,
            isRestarted = isRestarted,
            onRepeat = viewModel::repeat,
            onBack = onBack,
            modifier = modifier,
            onNext = onNext,
            buildings = Buildings(buildings),
            placeActions = PlaceActions(viewModel::confirm, viewModel::choose, viewModel::outside),
            connection = connection,
            floorCorrection = { finished ->
                val outlines by viewModel.mapBuildings.collectAsStateWithLifecycle()
                val paths by pathsModel.paths.collectAsStateWithLifecycle()
                MeasureCorrection(finished, viewModel.floorPlans, viewModel::correctOnPlan) {
                    MeasureMapCorrection(
                        state = finished,
                        buildings = outlines,
                        paths = paths,
                        onMove = viewModel::movePoint,
                    )
                }
            },
        )
    }
}

/**
 * Treść C1 dla stanu [state], bez ViewModelu.
 *
 * Wymagania: US6.2, NFR-23, NFR-27, US9.1, NFR-10
 *
 * @param state stan pomiaru
 * @param onRepeat „Powtórz pomiar”
 * @param onBack „Wstecz”
 * @param modifier wymiary nadane przez aplikację
 * @param onNext „Dalej”, widoczne po pomiarze i decyzji o budynku
 * @param buildings budynki do „Wybierz inny”
 * @param placeActions czynności wyboru budynku po pomiarze
 * @param isRestarted pomiar przerwano i zaczął się od nowa
 * @param connection połączenie; bez internetu nad treścią stoi [OfflineLine] z ostatnią synchronizacją
 * @param floorCorrection wybór piętra i korekta położenia dla zakończonego pomiaru
 */
@Composable
fun MeasureContent(
    state: MeasureUiState,
    onRepeat: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: (ReportFormRoute) -> Unit = {},
    buildings: Buildings = Buildings(emptyList()),
    placeActions: PlaceActions = PlaceActions.None,
    isRestarted: Boolean = false,
    connection: MeasureConnection = MeasureConnection(),
    floorCorrection: @Composable (MeasureUiState.Finished) -> Unit = {},
) {
    MeasureFrame(
        onBack = onBack,
        modifier = modifier,
        actions = { MeasureActions(state = state, onRepeat = onRepeat, onNext = onNext) },
        top = { if (!connection.isOnline) OfflineLine(syncedAt = null, lastSyncedAt = connection.lastSyncedAt) },
    ) {
        MeasureBody(
            state = state,
            buildings = buildings,
            placeActions = placeActions,
            onRepeat = onRepeat,
            isRestarted = isRestarted,
            floorCorrection = floorCorrection,
        )
    }
}

@Composable
private fun MeasureBody(
    state: MeasureUiState,
    buildings: Buildings,
    placeActions: PlaceActions,
    onRepeat: () -> Unit,
    isRestarted: Boolean,
    floorCorrection: @Composable (MeasureUiState.Finished) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        if (isRestarted && (state == MeasureUiState.Searching || state is MeasureUiState.Measuring)) {
            Text(
                text = stringResource(R.string.pomiar_od_nowa),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        val resources = LocalResources.current
        when (state) {
            MeasureUiState.Searching -> {
                Text(
                    text = stringResource(R.string.pomiar_szukanie),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            MeasureUiState.LocationOff -> {
                ProblemText(text = stringResource(R.string.pomiar_lokalizacja_wylaczona), isUrgent = false)
            }

            MeasureUiState.Failed -> {
                ProblemText(text = stringResource(R.string.pomiar_blad), isUrgent = false)
            }

            is MeasureUiState.Measuring -> {
                Headline(stringResource(R.string.pomiar_zostalo, state.remainingSeconds))
                Result(state.average, resources.satellitesLine(state.satellites), onRepeat = onRepeat)
                SkyMap(Sky(state.sky))
            }

            is MeasureUiState.Finished -> {
                Headline(stringResource(R.string.pomiar_zakonczony), isAnnounced = true)
                Result(state.average, resources.satellitesLine(state.satellites), onRepeat = onRepeat)
                PlaceSection(place = state.place, buildings = buildings, actions = placeActions)
                floorCorrection(state)
                SkyMap(Sky(state.sky))
            }
        }
    }
}

@Composable
private fun MeasureActions(state: MeasureUiState, onRepeat: () -> Unit, onNext: (ReportFormRoute) -> Unit) {
    val context = LocalContext.current
    when {
        state == MeasureUiState.LocationOff -> {
            PinnedActionBar {
                PinnedButton(
                    text = stringResource(R.string.pomiar_otworz_ustawienia),
                    onClick = { context.startActivity(locationSettings()) },
                )
            }
        }

        state == MeasureUiState.Searching || state == MeasureUiState.Failed -> {
            PinnedActionBar {
                PinnedButton(text = stringResource(R.string.pomiar_powtorz), onClick = onRepeat)
            }
        }

        else -> {
            state.reportFormRoute()?.let { route ->
                PinnedActionBar {
                    PinnedButton(text = stringResource(R.string.pomiar_dalej), onClick = { onNext(route) })
                }
            }
        }
    }
}

@Composable
private fun Headline(text: String, isAnnounced: Boolean = false) {
    Text(
        text = text,
        modifier =
            Modifier.semantics {
                heading()
                if (isAnnounced) liveRegion = LiveRegionMode.Polite
            },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = Typografia.wyroznienieWaga,
    )
}

@Composable
private fun Result(average: PositionAverage, satellitesLine: String, onRepeat: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Odstepy.s)) {
        Text(stringResource(R.string.pomiar_dokladnosc, String.format(POLISH, "%.1f", average.accuracyMeters)))
        Text(satellitesLine)
        OutlinedAction(onClick = onRepeat, modifier = Modifier.heightIn(min = CeleDotyku.przycisk)) {
            Text(stringResource(R.string.pomiar_powtorz))
        }
    }
}

/** „Satelity: GPS 7, Galileo 5, GLONASS 4” w kolejności systemów. Wymagania: US6.1 */
internal fun Resources.satellitesLine(satellites: Map<GnssSystem, Int>): String {
    if (satellites.isEmpty()) return getString(R.string.pomiar_satelity_brak)
    return getString(R.string.pomiar_satelity, systemCounts(satellites))
}

/** „GPS 7, Galileo 5” w kolejności mapy [satellites]. */
internal fun Resources.systemCounts(satellites: Map<GnssSystem, Int>): String =
    satellites.entries.joinToString(", ") { (system, count) -> "${systemName(system)} $count" }

/** Nazwa systemu GNSS z napisów modułu. */
internal fun Resources.systemName(system: GnssSystem): String =
    getString(
        when (system) {
            GnssSystem.GPS -> R.string.system_gps
            GnssSystem.GALILEO -> R.string.system_galileo
            GnssSystem.GLONASS -> R.string.system_glonass
            GnssSystem.BEIDOU -> R.string.system_beidou
            GnssSystem.QZSS -> R.string.system_qzss
            GnssSystem.NAVIC -> R.string.system_navic
            GnssSystem.SBAS -> R.string.system_sbas
            GnssSystem.UNKNOWN -> R.string.system_inny
        },
    )
