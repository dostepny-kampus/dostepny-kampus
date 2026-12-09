/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.inspection.progress

import io.github.dostepnykampus.core.data.inspection.FloorMarkers
import io.github.dostepnykampus.core.data.inspection.NotSignedInException
import io.github.dostepnykampus.core.data.inspection.PendingMarkerChange
import io.github.dostepnykampus.core.data.inspection.ServerFloorMarkers
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.inspection.InspectionMarker
import io.github.dostepnykampus.core.model.inspection.MarkerPlace
import io.github.dostepnykampus.core.model.room.RoomList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Instant

/**
 * C5 Zbierającego: piętra budynku od najniższego, cały budynek bez planu, znacznik w kolejce telefonu i błąd zapisu.
 *
 * Wymagania: US15.1, US15.3, BR-G3, NFR-7
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CollectorMarkersViewModelTest {
    @Test
    fun listsFloorsFromLowest() =
        viewModelTest(FakePlans(stored = A1_FLOORS)) { viewModel, _ ->
            assertEquals(CollectorMarkersUiState.Ready(listOf(GROUND, FIRST)), viewModel.state.value, "piętra A-1")
        }

    /** Przykład „jedno z 5 pięter jako obejrzane”: znacznik czeka w telefonie, a wiersz jest obejrzany. */
    @Test
    fun marksFloorInPhone() =
        viewModelTest(FakePlans(stored = A1_FLOORS)) { viewModel, markers ->
            viewModel.mark(MarkerPlace.Floor("p1"))
            runCurrent()
            val marked = FIRST.copy(markerId = "m-1", isPending = true)
            assertEquals(CollectorMarkersUiState.Ready(listOf(GROUND, marked)), viewModel.state.value, "piętro 1")
            assertEquals(listOf("A-1" to "p1"), markers.saved, "kolejka w telefonie")
        }

    /** Przykład „cały budynek jako obejrzany”: budynek bez pięter w kopii i bez sieci ma jeden wiersz. */
    @Test
    fun marksWholeBuilding() =
        viewModelTest(FakePlans(stored = null, downloaded = null)) { viewModel, markers ->
            viewModel.mark(MarkerPlace.WholeBuilding)
            runCurrent()
            val row = FloorRow(place = MarkerPlace.WholeBuilding, label = null, markerId = "m-1", isPending = true)
            assertEquals(CollectorMarkersUiState.Ready(listOf(row)), viewModel.state.value, "cały budynek")
            assertEquals(listOf("A-1" to null), markers.saved, "znacznik bez piętra")
        }

    @Test
    fun downloadsMissingFloors() =
        viewModelTest(FakePlans(stored = null, downloaded = A1_FLOORS)) { viewModel, _ ->
            assertEquals(CollectorMarkersUiState.Ready(listOf(GROUND, FIRST)), viewModel.state.value, "pobrane piętra")
        }

    @Test
    fun retriesFailedSave() =
        viewModelTest(FakePlans(stored = A1_FLOORS), FakeMarkers(failures = 1)) { viewModel, _ ->
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            val failed = CollectorMarkersUiState.Ready(listOf(GROUND, FIRST), unsaved = MarkerPlace.Floor("p0"))
            assertEquals(failed, viewModel.state.value, "błąd zapisu")
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            val marked = GROUND.copy(markerId = "m-1", isPending = true)
            assertEquals(CollectorMarkersUiState.Ready(listOf(marked, FIRST)), viewModel.state.value, "po ponowieniu")
        }

    /**
     * Potwierdzenie cofnięcia kasuje własny znacznik Zbierającego.
     *
     * Scenariusz: postep-inwentaryzacji.feature: Zbierający cofa własny znacznik po potwierdzeniu
     *
     * Wymagania: US15.2, BR-20
     */
    @Test
    fun revokesOwnMarkerAfterConfirm() =
        viewModelTest(FakePlans(stored = A1_FLOORS)) { viewModel, markers ->
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            viewModel.askRevoke("m-1")
            runCurrent()
            val marked = GROUND.copy(markerId = "m-1", isPending = true)
            assertEquals(
                CollectorMarkersUiState.Ready(listOf(marked, FIRST), asking = "m-1"),
                viewModel.state.value,
                "pytanie o potwierdzenie",
            )
            assertEquals(emptyList<RevokedCall>(), markers.revoked, "bez cofnięcia przed zgodą")
            viewModel.confirmRevoke()
            runCurrent()
            assertEquals(
                CollectorMarkersUiState.Ready(listOf(GROUND, FIRST)),
                viewModel.state.value,
                "po potwierdzeniu cofnięcia",
            )
            assertEquals(
                listOf(RevokedCall(markerId = "m-1", symbol = "A-1", floorId = "p0")),
                markers.revoked,
                "zapisane cofnięcie",
            )
        }

    /**
     * Bez potwierdzenia własny znacznik Zbierającego zostaje na piętrze.
     *
     * Scenariusz: postep-inwentaryzacji.feature: Bez potwierdzenia znacznik zostaje
     *
     * Wymagania: US15.2, BR-20
     */
    @Test
    fun keepsMarkerWhenCancelled() =
        viewModelTest(FakePlans(stored = A1_FLOORS)) { viewModel, markers ->
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            viewModel.askRevoke("m-1")
            runCurrent()
            viewModel.keepMarker()
            runCurrent()
            val marked = GROUND.copy(markerId = "m-1", isPending = true)
            assertEquals(
                CollectorMarkersUiState.Ready(listOf(marked, FIRST), asking = null),
                viewModel.state.value,
                "znacznik zostaje",
            )
            assertEquals(emptyList<RevokedCall>(), markers.revoked, "brak cofnięcia")
        }

    @Test
    fun reportsFailedRevoke() =
        viewModelTest(FakePlans(stored = A1_FLOORS), FakeMarkers(revokeFailures = 1)) { viewModel, _ ->
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            viewModel.askRevoke("m-1")
            runCurrent()
            viewModel.confirmRevoke()
            runCurrent()
            val marked = GROUND.copy(markerId = "m-1", isPending = true)
            assertEquals(
                CollectorMarkersUiState.Ready(listOf(marked, FIRST), unsaved = MarkerPlace.Floor("p0")),
                viewModel.state.value,
                "błąd zapisu cofnięcia",
            )
        }

    @Test
    fun showsSyncedOwnAndOtherMarkers() =
        viewModelTest(
            plans = FakePlans(stored = A1_FLOORS),
            server = FakeServerMarkers(listOf(SYNCED_OWN, SYNCED_OTHER)),
        ) { viewModel, _ ->
            val expected =
                listOf(
                    GROUND.copy(markerId = "s-1", isPending = false, isMine = true),
                    FIRST.copy(markerId = "s-2", isPending = false, isMine = false),
                )
            assertEquals(CollectorMarkersUiState.Ready(expected), viewModel.state.value, "znaczniki z serwera")
        }

    /** Po wysyłce z kolejki piętro zostaje „Obejrzane” jako znacznik z serwera, bez ponownego wejścia. */
    @Test
    fun keepsMarkerAfterSend() {
        val server = FakeServerMarkers()
        val markers = FakeMarkers()
        viewModelTest(FakePlans(stored = A1_FLOORS), markers = markers, server = server) { viewModel, _ ->
            viewModel.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            server.remote = listOf(SYNCED_OWN)
            markers.send()
            runCurrent()

            val expected = listOf(GROUND.copy(markerId = "s-1", isPending = false, isMine = true), FIRST)
            assertEquals(CollectorMarkersUiState.Ready(expected), viewModel.state.value, "znacznik po wysyłce")
        }
    }

    @Test
    fun reportsOffline() =
        viewModelTest(plans = FakePlans(stored = A1_FLOORS), online = flowOf(false)) { viewModel, _ ->
            val state = viewModel.state.value as CollectorMarkersUiState.Ready
            assertEquals(false, state.isOnline, "brak internetu w stanie ekranu")
        }

    /** Gdy logowanie wygasło, oznaczenie piętra ustawia stan wygasłego logowania zamiast błędu zapisu. */
    @Test
    fun reportsExpiredLoginOnMark() =
        viewModelTest(plans = FakePlans(stored = A1_FLOORS), markers = FakeMarkers(isSignedOut = true)) { vm, _ ->
            vm.mark(MarkerPlace.Floor("p0"))
            runCurrent()
            val expected = CollectorMarkersUiState.Ready(listOf(GROUND, FIRST), isLoginExpired = true)
            assertEquals(expected, vm.state.value, "wygasłe logowanie przy oznaczaniu piętra")
        }

    /** Gdy logowanie wygasło, cofnięcie znacznika ustawia stan wygasłego logowania zamiast błędu zapisu. */
    @Test
    fun reportsExpiredLoginOnRevoke() =
        viewModelTest(
            plans = FakePlans(stored = A1_FLOORS),
            markers = FakeMarkers(isSignedOut = true),
            server = FakeServerMarkers(listOf(SYNCED_OWN)),
        ) { vm, _ ->
            vm.askRevoke("s-1")
            runCurrent()
            vm.confirmRevoke()
            runCurrent()
            val state = vm.state.value as CollectorMarkersUiState.Ready
            assertEquals(true, state.isLoginExpired, "wygasłe logowanie przy cofnięciu znacznika")
            assertEquals(null, state.unsaved, "brak błędu zapisu przy wygasłym logowaniu")
        }

    private fun viewModelTest(
        plans: FloorPlans,
        markers: FakeMarkers = FakeMarkers(),
        server: FakeServerMarkers = FakeServerMarkers(),
        online: Flow<Boolean> = flowOf(true),
        block: suspend TestScope.(CollectorMarkersViewModel, FakeMarkers) -> Unit,
    ) {
        val dispatcher = StandardTestDispatcher()
        Dispatchers.setMain(dispatcher)
        try {
            runTest(dispatcher) {
                val viewModel =
                    CollectorMarkersViewModel(
                        symbol = "A-1",
                        plans = plans,
                        markers = markers,
                        serverMarkers = server,
                        network = { online },
                        sync = { emptyFlow() },
                    )
                runCurrent()
                block(viewModel, markers)
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    private companion object {
        val TIME: Instant = Instant.parse("2026-11-18T10:00:00Z")
        val SYNCED_OWN =
            InspectionMarker(
                id = "s-1",
                buildingSymbol = "A-1",
                place = MarkerPlace.Floor("p0"),
                createdAt = TIME,
                isRevoked = false,
                isMine = true,
            )
        val SYNCED_OTHER =
            InspectionMarker(
                id = "s-2",
                buildingSymbol = "A-1",
                place = MarkerPlace.Floor("p1"),
                createdAt = TIME,
                isRevoked = false,
                isMine = false,
            )
        val A1_FLOORS =
            FloorList(
                source = "PWr",
                floors =
                    listOf(
                        Floor(id = "p1", label = "Piętro 1", order = 1),
                        Floor(id = "p0", label = "Parter", order = 0),
                    ),
            )
        val GROUND = FloorRow(MarkerPlace.Floor("p0"), label = "Parter")
        val FIRST = FloorRow(MarkerPlace.Floor("p1"), label = "Piętro 1")
    }
}

/** Kopia znaczników z serwera w testach modelu widoku. */
private class FakeServerMarkers(initial: List<InspectionMarker> = emptyList()) : ServerFloorMarkers {
    private val stored = MutableStateFlow(initial)

    /** Znaczniki na serwerze, które telefon dostanie przy następnym [pull]. */
    var remote: List<InspectionMarker> = initial

    override fun markers(buildingSymbol: String): Flow<List<InspectionMarker>> = stored

    override suspend fun pull(): Boolean {
        stored.value = remote
        return true
    }
}

/** Kopia planów z piętrami w telefonie [stored] i piętrami, które daje pobranie z serwera [downloaded]. */
private class FakePlans(private var stored: FloorList?, private val downloaded: FloorList? = null) : FloorPlans {
    override suspend fun download(symbol: String): Boolean {
        stored = downloaded
        return downloaded != null
    }

    override suspend fun floors(symbol: String): FloorList? = stored

    override suspend fun rooms(symbol: String, floor: String): RoomList? = null
}

/** Zapisane wywołanie cofnięcia znacznika w atrapie kolejki. */
private data class RevokedCall(val markerId: String, val symbol: String, val floorId: String?)

/** Kolejka znaczników w telefonie; pierwsze [failures] zapisy i [revokeFailures] cofnięcia kończą się błędem. */
private class FakeMarkers(
    private var failures: Int = 0,
    private var revokeFailures: Int = 0,
    private val isSignedOut: Boolean = false,
) : FloorMarkers {
    private val queue = MutableStateFlow(emptyList<PendingMarkerChange>())
    val saved = mutableListOf<Pair<String, String?>>()
    val revoked = mutableListOf<RevokedCall>()

    override fun pending(): Flow<List<PendingMarkerChange>> = queue

    /** Udana wysyłka kolejki na serwer: kolejka pustoszeje. */
    fun send() {
        queue.value = emptyList()
    }

    override suspend fun mark(buildingSymbol: String, floorId: String?): String {
        if (isSignedOut) throw NotSignedInException()
        if (failures-- > 0) throw IOException("brak miejsca")
        val markerId = "m-${saved.size + 1}"
        saved += buildingSymbol to floorId
        queue.value +=
            PendingMarkerChange(
                markerId = markerId,
                buildingSymbol = buildingSymbol,
                floorId = floorId,
                isRevoke = false,
            )
        return markerId
    }

    override suspend fun revoke(markerId: String, buildingSymbol: String, floorId: String?) {
        if (isSignedOut) throw NotSignedInException()
        if (revokeFailures-- > 0) throw IOException("brak miejsca")
        revoked += RevokedCall(markerId = markerId, symbol = buildingSymbol, floorId = floorId)
        queue.value +=
            PendingMarkerChange(
                markerId = markerId,
                buildingSymbol = buildingSymbol,
                floorId = floorId,
                isRevoke = true,
            )
    }
}
