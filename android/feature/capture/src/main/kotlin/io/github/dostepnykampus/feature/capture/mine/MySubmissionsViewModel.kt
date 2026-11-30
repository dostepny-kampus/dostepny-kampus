/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.mine

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.network.NetworkStatus
import io.github.dostepnykampus.core.data.submission.own.OwnStatuses
import io.github.dostepnykampus.core.data.submission.own.OwnSubmission
import io.github.dostepnykampus.core.data.submission.own.OwnSubmissions
import io.github.dostepnykampus.core.data.submission.own.RefusalReason
import io.github.dostepnykampus.core.data.submission.own.SendState
import io.github.dostepnykampus.core.data.submission.own.StatusRefresh
import io.github.dostepnykampus.core.data.submission.sync.SyncStatusSource
import io.github.dostepnykampus.core.model.building.EntranceMarking
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import io.github.dostepnykampus.core.model.submission.SubmissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

/**
 * Pozycja listy C3.
 *
 * Wymagania: US8.1, US8.3, US8.2, BR-16
 *
 * @property id identyfikator zgłoszenia; „Otwórz” przekazuje go do poprawki w C2
 * @property savedAt chwila ostatniego zapisu w telefonie
 * @property type typ bariery albo `null`, gdy kod nie jest w słowniku
 * @property buildingSymbol budynek; `null` to „poza budynkiem”
 * @property floorNumber numer piętra budynku podstawowego
 * @property state stan wysyłki
 * @property refusal powód przy „Nie wysłano”; `null` w pozostałych stanach
 * @property serverStatus status z serwera po odświeżeniu; `null`, gdy telefon go nie zna
 * @property rejectionReason powód odrzucenia od Weryfikatora
 * @property isChangeWaiting zmiana wysłanego zgłoszenia czeka w telefonie na wysłanie
 * @property kind rodzaj: zgłoszenie albo zmiana oznaczenia wejścia
 * @property isBarrierRemoved zgłoszenie „bariera usunięta”
 * @property entranceMarking nowe oznaczenie wejścia przy zmianie oznaczenia; `null` poza nią
 * @property entranceId wejście zmiany oznaczenia; `null` poza nią
 */
data class OwnSubmissionItem(
    val id: String,
    val savedAt: Instant,
    val type: BarrierType?,
    val buildingSymbol: String?,
    val floorNumber: Int?,
    val state: SendState,
    val refusal: RefusalReason?,
    val serverStatus: SubmissionStatus? = null,
    val rejectionReason: String? = null,
    val isChangeWaiting: Boolean = false,
    val kind: SubmissionKind = SubmissionKind.PRECISE,
    val isBarrierRemoved: Boolean = false,
    val entranceMarking: EntranceMarking? = null,
    val entranceId: String? = null,
)

/**
 * Lista C3 od najnowszego.
 *
 * Wymagania: US8.1
 *
 * @property items zgłoszenia
 */
@Immutable
data class MySubmissions(val items: List<OwnSubmissionItem>) {
    /** Liczba zgłoszeń „W telefonie” do napisu „Czeka na wysłanie: N”. Wymagania: US9.1 */
    val waitingCount: Int get() = items.count { it.state == SendState.LOCAL }
}

/** Sprawdzanie statusów z serwera na C3. Wymagania: US8.2, US9.1, NFR-50 */
enum class StatusCheck {
    /** „Sprawdzamy statusy…” obok listy z telefonu. */
    CHECKING,

    /** Statusy sprawdzone albo brak sieci: lista ze statusami z ostatniej synchronizacji. */
    DONE,

    /** „Nie udało się sprawdzić statusów…” z „Spróbuj ponownie” (PW-10). */
    FAILED,
}

/** Stan ekranu C3. */
sealed interface MySubmissionsUiState {
    /** Pierwszy odczyt z bazy telefonu trwa. */
    data object Loading : MySubmissionsUiState

    /**
     * Lista z telefonu; pusta pokazuje „Nie masz jeszcze zgłoszeń…” (PW-12).
     *
     * @property list zgłoszenia
     * @property check sprawdzanie statusów z serwera
     * @property isOnline czy telefon ma połączenie z internetem
     * @property lastSyncedAt chwila ostatniej pełnej wysyłki kolejki do linii „Bez internetu”; `null` przed pierwszą
     */
    data class Ready(
        val list: MySubmissions,
        val check: StatusCheck = StatusCheck.DONE,
        val isOnline: Boolean = true,
        val lastSyncedAt: Instant? = null,
    ) : MySubmissionsUiState
}

/**
 * C3 „Moje zgłoszenia”: własne zgłoszenia z historii w telefonie, więc lista działa bez sieci.
 * Przy otwarciu i na „Spróbuj ponownie” sprawdza statusy z serwera; brak sieci zostawia ostatnie statusy.
 *
 * Bez sieci nad listą stoi linia „Bez internetu · Ostatnia synchronizacja: …” z chwilą ostatniej pełnej wysyłki.
 *
 * Wymagania: US8.1, US9.1, NFR-5, US8.2
 */
@HiltViewModel
class MySubmissionsViewModel
    @Inject
    constructor(
        history: OwnSubmissions,
        private val statuses: OwnStatuses,
        networkStatus: NetworkStatus,
        syncStatus: SyncStatusSource,
    ) : ViewModel() {
        private val check = MutableStateFlow(StatusCheck.CHECKING)

        /** Lista od najnowszego; zmienia się po każdym zapisie, wysyłce z kolejki i sprawdzeniu statusów. */
        val state: StateFlow<MySubmissionsUiState> =
            combine(
                flow = history.observe(),
                flow2 = check,
                flow3 = networkStatus.isOnline(),
                flow4 = syncStatus.lastSyncedAt(),
            ) { rows, current, online, synced ->
                MySubmissionsUiState.Ready(
                    list = MySubmissions(rows.map { it.toItem() }),
                    check = current,
                    isOnline = online,
                    lastSyncedAt = synced,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), MySubmissionsUiState.Loading)

        init {
            refresh()
        }

        /** „Spróbuj ponownie” po błędzie sprawdzania statusów (PW-10). Wymagania: NFR-50 */
        fun retry() {
            if (check.value != StatusCheck.CHECKING) refresh()
        }

        private fun refresh() {
            check.value = StatusCheck.CHECKING
            viewModelScope.launch {
                check.value = if (statuses.refresh() == StatusRefresh.FAILED) StatusCheck.FAILED else StatusCheck.DONE
            }
        }
    }

/** Chwila ostatniej pełnej wysyłki kolejki; `null` od razu, zanim kolejka poda stan. Wymagania: US9.1 */
internal fun SyncStatusSource.lastSyncedAt(): Flow<Instant?> =
    status()
        .map { it.lastSyncedAt }
        .onStart { emit(null) }
        .distinctUntilChanged()

internal fun OwnSubmission.toItem(): OwnSubmissionItem =
    OwnSubmissionItem(
        id = id,
        savedAt = savedAt,
        type = barrierType?.let { BarrierType.fromCode(it) },
        buildingSymbol = buildingSymbol,
        floorNumber = floorNumber,
        state = state,
        refusal = refusal,
        serverStatus = serverStatus,
        rejectionReason = rejectionReason,
        isChangeWaiting = isChangeWaiting,
        kind = kind,
        isBarrierRemoved = isBarrierRemoved,
        entranceMarking = entranceMarking,
        entranceId = entranceId,
    )
