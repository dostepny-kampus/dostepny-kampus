/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.mine

import io.github.dostepnykampus.core.data.submission.own.OwnSubmission
import io.github.dostepnykampus.core.data.submission.own.RefusalReason
import io.github.dostepnykampus.core.data.submission.own.SendState
import io.github.dostepnykampus.core.data.submission.own.StatusRefresh
import io.github.dostepnykampus.core.data.submission.sync.SyncStatus
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.SubmissionStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant

/** Lista „Moje zgłoszenia” z kolejki w telefonie i statusów z serwera. Wymagania: US8.1, US8.2, US9.1, US9.5 */
@OptIn(ExperimentalCoroutinesApi::class)
class MySubmissionsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val rows = MutableStateFlow<List<OwnSubmission>>(emptyList())
    private val online = MutableStateFlow(true)
    private val synced =
        MutableStateFlow(SyncStatus(submissions = 0, markers = 0, lastSyncedAt = null, isLastRunFailed = false))
    private val refreshes = mutableListOf<CompletableDeferred<StatusRefresh>>()
    private val viewModel by lazy {
        MySubmissionsViewModel(
            history = { rows },
            statuses = { CompletableDeferred<StatusRefresh>().also(refreshes::add).await() },
            networkStatus = { online },
            syncStatus = { synced },
        )
    }

    @BeforeEach
    fun main() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun reset() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsThenShowsEmptyList() =
        runTest(dispatcher) {
            assertEquals(MySubmissionsUiState.Loading, viewModel.state.value)
            collect()

            assertEquals(MySubmissions(emptyList()), list())
        }

    /**
     * Utrata i powrót sieci zmieniają wskaźnik, zachowując lokalne zgłoszenie.
     * Scenariusz (częściowo): synchronizacja.feature: Bez sieci widać wskaźnik,
     *   a zgłoszenie czeka ze statusem „lokalne”
     */
    @Test
    fun keepsItemsOnNetworkChange() =
        runTest(dispatcher) {
            rows.value =
                listOf(
                    row(id = "a", state = SendState.LOCAL),
                    row(id = "b", state = SendState.SENT),
                    row(id = "c", state = SendState.REFUSED, refusal = RefusalReason.NOT_ACCEPTED),
                )
            collect()
            val shown = list()
            assertEquals(true, (viewModel.state.value as MySubmissionsUiState.Ready).isOnline)

            online.value = false
            runCurrent()
            assertEquals(false, (viewModel.state.value as MySubmissionsUiState.Ready).isOnline)
            assertEquals(shown, list())
            assertEquals(listOf(SendState.LOCAL, SendState.SENT, SendState.REFUSED), list().items.map { it.state })

            online.value = true
            runCurrent()
            assertEquals(true, (viewModel.state.value as MySubmissionsUiState.Ready).isOnline)
            assertEquals(shown, list())
        }

    /** Linia „Bez internetu” bierze chwilę ostatniej pełnej wysyłki kolejki. Wymagania: US9.1 */
    @Test
    fun showsLastSyncTime() =
        runTest(dispatcher) {
            collect()
            assertEquals(null, ready().lastSyncedAt)

            val moment = Instant.parse("2026-11-30T09:15:00Z")
            synced.value = synced.value.copy(lastSyncedAt = moment)
            runCurrent()
            assertEquals(moment, ready().lastSyncedAt)
        }

    @Test
    fun mapsTypeBuildingAndFloor() =
        runTest(dispatcher) {
            rows.value = listOf(row(id = "a", state = SendState.LOCAL))
            collect()

            val item = list().items.single()
            assertEquals(BarrierType.fromCode("TB-1"), item.type)
            assertEquals("A-1", item.buildingSymbol)
            assertEquals(2, item.floorNumber)
            assertEquals(Instant.ofEpochMilli(SAVED_AT), item.savedAt)
        }

    @Test
    fun mapsMissingTypeCode() =
        runTest(dispatcher) {
            rows.value = listOf(row(id = "a", state = SendState.SENT).copy(barrierType = null))
            collect()

            assertEquals(null, list().items.single().type)
        }

    @Test
    fun countsLocalSubmissions() =
        runTest(dispatcher) {
            rows.value =
                listOf(
                    row(id = "a", state = SendState.LOCAL),
                    row(id = "b", state = SendState.SENT),
                    row(id = "c", state = SendState.LOCAL),
                    row(id = "d", state = SendState.REFUSED),
                )
            collect()

            assertEquals(2, list().waitingCount)
        }

    @Test
    fun showsRefusalReason() =
        runTest(dispatcher) {
            val reasons = RefusalReason.entries
            rows.value = reasons.map { row(id = it.name, state = SendState.REFUSED, refusal = it) }
            collect()

            assertEquals(reasons, list().items.map { it.refusal })
        }

    /** „Czeka na wysłanie” nie liczy zgłoszeń, których serwer nie przyjął. Wymagania: US9.1, US9.5 */
    @Test
    fun skipsRefusedInCount() =
        runTest(dispatcher) {
            rows.value =
                listOf(
                    row(id = "a", state = SendState.LOCAL),
                    row(id = "b", state = SendState.REFUSED, refusal = RefusalReason.NO_PERMISSION),
                    row(id = "c", state = SendState.REFUSED, refusal = RefusalReason.NOT_ACCEPTED),
                )
            collect()

            assertEquals(1, list().waitingCount)
        }

    /** Wiersz: C3 → „Sprawdzamy statusy…”, błąd z „Spróbuj ponownie”, potem statusy, PW-10. Wymagania: US8.2, NFR-50 */
    @Test
    fun checksAndRetries() =
        runTest(dispatcher) {
            collect()
            assertEquals(StatusCheck.CHECKING, check())

            refreshes.single().complete(StatusRefresh.FAILED)
            runCurrent()
            assertEquals(StatusCheck.FAILED, check())

            viewModel.retry()
            viewModel.retry()
            runCurrent()
            assertEquals(StatusCheck.CHECKING, check())
            refreshes.last().complete(StatusRefresh.OFFLINE)
            runCurrent()
            assertEquals(StatusCheck.DONE, check())
            assertEquals(2, refreshes.size)
        }

    /** Scenariusz (częściowo): zgloszenia-zbierajacego.feature: Zgłoszenie odrzucone pokazuje powód odrzucenia. */
    @Test
    fun takesStatusFromServer() =
        runTest(dispatcher) {
            val rejected = row(id = "a", state = SendState.SENT).copy(serverStatus = SubmissionStatus.REJECTED)
            rows.value = listOf(rejected.copy(rejectionReason = "Nieostre"))
            collect()

            val item = list().items.single()
            assertEquals(SubmissionStatus.REJECTED, item.serverStatus)
            assertEquals("Nieostre", item.rejectionReason)
        }

    private fun check(): StatusCheck = (viewModel.state.value as MySubmissionsUiState.Ready).check

    private fun TestScope.collect() {
        backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
    }

    private fun list(): MySubmissions = ready().list

    private fun ready(): MySubmissionsUiState.Ready = viewModel.state.value as MySubmissionsUiState.Ready
}

private fun row(id: String, state: SendState, refusal: RefusalReason? = null) =
    OwnSubmission(
        id = id,
        savedAt = Instant.ofEpochMilli(SAVED_AT),
        barrierType = "TB-1",
        buildingSymbol = "A-1",
        floorNumber = 2,
        state = state,
        refusal = refusal,
    )

private const val SAVED_AT = 1_762_700_000_000L
