/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.quick

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.building.BuildingFloors
import io.github.dostepnykampus.core.data.location.BuildingLookup
import io.github.dostepnykampus.core.data.location.QuickLocationLookup
import io.github.dostepnykampus.core.data.location.locateQuick
import io.github.dostepnykampus.core.data.location.quickLocationUpdates
import io.github.dostepnykampus.core.data.network.NetworkStatus
import io.github.dostepnykampus.core.location.LocationSwitch
import io.github.dostepnykampus.core.location.PositionSource
import io.github.dostepnykampus.core.location.QuickSource
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.feature.capture.navigation.ReportPlace
import io.github.dostepnykampus.feature.capture.report.ReportSaver
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import java.io.IOException
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

/** Etap kroku 3 V4. Wymagania: US4.1, US4.4 */
enum class QuickSendStage {
    /** Podsumowanie przed „Wyślij”. */
    READY,

    /** Zapis w kolejce trwa; „Wyślij” jest nieczynne, żeby nie wysłać zdjęcia drugi raz. Wymagania: US4.7 */
    SENDING,

    /** Zapisane w kolejce przy internecie; dalej „Dziękujemy…”. Wymagania: US4.4 */
    SENT,

    /**
     * Zapisane w kolejce bez internetu; dalej „Zapisaliśmy zdjęcie w telefonie…”, a wysyła kolejka.
     *
     * Wymagania: US4.2
     */
    SAVED_OFFLINE,

    /** „Za mało miejsca w telefonie” z ponowieniem. Wymagania: NFR-7 */
    FAILED,
}

/** Ustalanie pozycji w kroku 3 V4. Wymagania: NFR-23 */
sealed interface QuickLookup {
    /** „Ustalamy, gdzie jesteś…”; „Wyślij” czeka. */
    data object Locating : QuickLookup

    /** Brak pozycji: brak odczytu w 10 s, błąd odbiornika albo wyłączona lokalizacja. */
    data object Lost : QuickLookup

    /** Pozycja poza terenem PWr: zgłoszenia nie da się wysłać, zdjęcie i grupa zostają. Wymagania: US4.9, BR-G5 */
    data object Outside : QuickLookup

    /**
     * Pozycja do zgłoszenia.
     *
     * @property position bieżąca pozycja albo miejsce wskazane na mapie
     * @property isChosen czy miejsce wskazano na mapie, a nie ustalono z odbiornika
     */
    data class Found(val position: QuickPosition, val isChosen: Boolean = false) : QuickLookup
}

/**
 * Pozycja w krokach 1–2 V4 i krok 3: bieżąca pozycja i „Wyślij”. Krok 2 pomija pytanie o piętro,
 * gdy pozycja jest już znana i leży poza konturem, a w budynku szczegółowym pokazuje jego piętra z serwera.
 * Pozycja to pierwszy odczyt ze znaną dokładnością, a budynek z konturu w katalogu bez sieci decyduje, czy piętro
 * idzie do zgłoszenia. Odbiornik nasłuchuje, gdy ekran jest widoczny. „Brak pozycji” daje brak odczytu w 10 s,
 * zdarzenie odbiornika albo wyłączenie lokalizacji; wtedy miejsce można wskazać na mapie, a „Spróbuj ponownie”
 * ustala pozycję od nowa. Pozycja poza terenem PWr nie trafia do zgłoszenia.
 *
 * Wymagania: US4.1, NFR-27, US4.5, BR-14, BR-G2, NFR-23, US4.9, BR-G5
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuickSendViewModel
    @Inject
    constructor(
        @QuickSource private val positions: PositionSource,
        @QuickSource locationSwitch: LocationSwitch,
        private val saver: ReportSaver,
        private val networkStatus: NetworkStatus,
        private val buildingFloors: BuildingFloors,
        private val buildingLookup: BuildingLookup,
    ) : ViewModel() {
        private val state = MutableStateFlow(QuickSendStage.READY)

        /** Etap zapisu. */
        val stage: StateFlow<QuickSendStage> = state.asStateFlow()

        private val attempts = MutableStateFlow(0)

        /** Stan dostawcy lokalizacji; `null` do pierwszego odczytu. Wymagania: UC7, NFR-27 */
        internal val locationEnabled: StateFlow<Boolean?> =
            locationSwitch.isEnabled().stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

        private val origins = MutableStateFlow<QuickOrigin?>(null)

        private val chosen = MutableStateFlow<GeoPoint?>(null)

        private val lookups: Flow<QuickLookup> =
            origins.filterNotNull().flatMapLatest { origin ->
                origin.place?.let { flowOf(QuickLookup.Found(placePosition(it))) }
                    ?: origin.entranceId?.let(::atEntrance)
                    ?: chosen.flatMapLatest { point ->
                        point?.let(::atChosen) ?: attempts.flatMapLatest { whenLocationOn() }
                    }
            }

        /** Bieżąca pozycja, jej ustalanie, „Brak pozycji” albo pozycja poza terenem PWr. */
        val lookup: StateFlow<QuickLookup> =
            lookups.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), QuickLookup.Locating)

        /** Piętra budynku z pozycji od najniższego; pusta lista to budynek podstawowy albo pozycja nieznana. */
        val floorChoices: StateFlow<List<Floor>> =
            lookup
                .map { (it as? QuickLookup.Found)?.run { position.buildingSymbol } }
                .distinctUntilChanged()
                .mapLatest { symbol -> floorsOf(symbol) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

        /**
         * Skąd zgłoszenie bierze miejsce: z obiektu planu [place] albo z wejścia [entranceId] wybranego w arkuszu,
         * bez odbiornika pozycji, albo z bieżącej pozycji, gdy oba to `null`. Do pierwszego wywołania pozycja nie
         * jest ustalana.
         *
         * Wymagania: BR-8, US4.6
         */
        fun start(entranceId: String?, place: ReportPlace? = null) {
            origins.value = QuickOrigin(entranceId, place)
        }

        /** „Spróbuj ponownie” po „Brak pozycji” albo poza terenem PWr: ustalanie od nowa; zdjęcie i grupa zostają. */
        fun retry() {
            if (chosen.value == null) attempts.value++ else chosen.value = null
        }

        /**
         * „Wybierz miejsce na mapie”: [point] zastępuje bieżącą pozycję, a budynek bierze z konturu; poza terenem PWr
         * daje [QuickLookup.Outside]. „Spróbuj ponownie” wraca do ustalania pozycji.
         *
         * Wymagania: NFR-23, US4.1, US4.9
         */
        fun choose(point: GeoPoint) {
            chosen.value = point
        }

        /** „Wyślij”: zapis w kolejce z bieżącą pozycją; bez pozycji i w czasie zapisu nic nie robi. */
        fun send(report: QuickReport) {
            val current = (lookup.value as? QuickLookup.Found)?.position ?: return
            if (state.value != QuickSendStage.READY && state.value != QuickSendStage.FAILED) return
            state.value = QuickSendStage.SENDING
            viewModelScope.launch {
                state.value =
                    try {
                        saver.save(report.content(current), listOf(report.photo), null)
                        if (networkStatus.isOnline().first()) QuickSendStage.SENT else QuickSendStage.SAVED_OFFLINE
                    } catch (error: IOException) {
                        Timber.w("Zapis zgłoszenia szybkiego nieudany: %s", error.javaClass.simpleName)
                        QuickSendStage.FAILED
                    } catch (error: SQLiteException) {
                        Timber.w("Zapis zgłoszenia szybkiego nieudany: %s", error.javaClass.simpleName)
                        QuickSendStage.FAILED
                    }
            }
        }

        private fun atEntrance(id: String): Flow<QuickLookup> =
            flow { buildingLookup.entrance(id)?.let { emit(QuickLookup.Found(entrancePosition(it))) } }

        private fun atChosen(point: GeoPoint): Flow<QuickLookup> =
            flow {
                val lookup = buildingLookup.locateQuick(point, accuracyMeters = null).toQuickLookup()
                emit(if (lookup is QuickLookup.Found) lookup.copy(isChosen = true) else lookup)
            }

        private fun whenLocationOn(): Flow<QuickLookup> =
            quickLocationUpdates(
                positions = positions,
                locationEnabled = locationEnabled,
                buildingLookup = buildingLookup,
            ).map { result -> result.toQuickLookup() }

        private suspend fun floorsOf(symbol: String?): List<Floor> =
            if (symbol == null) emptyList() else buildingFloors.floors(symbol)?.floors.orEmpty()

        private fun QuickLocationLookup.toQuickLookup(): QuickLookup =
            when (this) {
                QuickLocationLookup.Locating -> QuickLookup.Locating
                QuickLocationLookup.Lost -> QuickLookup.Lost
                QuickLocationLookup.Outside -> QuickLookup.Outside
                is QuickLocationLookup.Found -> QuickLookup.Found(location.toQuickPosition())
            }
    }

/** Wejście albo obiekt planu, od którego zgłoszenie bierze miejsce; oba `null` to bieżąca pozycja. */
private data class QuickOrigin(val entranceId: String?, val place: ReportPlace?)
