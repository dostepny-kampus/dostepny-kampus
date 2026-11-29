/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.building

import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.network.building.ApiBuilding
import io.github.dostepnykampus.core.network.building.BuildingList
import io.github.dostepnykampus.core.network.building.DetailLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Strumień katalogu dla mapy równolegle z `catalog()` i `refresh()` na wstrzymanym serwerze (W2).
 *
 * Wymagania: NFR-10, NFR-11
 */
class MapStreamConcurrencyTest {
    private val calls = AtomicInteger()
    private val gate = CompletableDeferred<Unit>()
    private var isFirstCallFailing = false
    private val repository =
        BuildingCatalogRepository(
            serverCopy = null,
            ioContext = EmptyCoroutineContext,
            listBuildings = ::server,
        ) { FILE_JSON }

    /** Wiersz: mapa zbiera katalog, a inny odbiorca woła catalog() → jedno zapytanie do serwera. Wymagania: NFR-10 */
    @Test
    fun sharesRequest() {
        inRun {
            val map = launch { repository.catalogUpdates().collect {} }
            val card = launch { repository.catalog() }
            settle()
            assertEquals(1, calls.get(), "drugie zapytanie do serwera")
            gate.complete(Unit)
            map.join()
            card.join()
        }
    }

    /**
     * Wiersz: niepustą listę przyjmuje refresh(), a zapytanie mapy pada → ostatni stan mapy to katalog z serwera, W2.
     */
    @Test
    fun seesOtherAnswer() {
        inRun {
            isFirstCallFailing = true
            val seen = mutableListOf<BuildingCatalog>()
            val map = launch { repository.catalogUpdates().collect { seen += it } }
            settle()
            val retry = launch { repository.refresh() }
            settle()
            gate.complete(Unit)
            retry.join()
            withTimeoutOrNull(WAIT_MS) { map.join() }
            map.cancel()
            assertEquals(listOf("S-1"), seen.last().buildings.map { it.symbol }, "mapa została na pliku")
        }
    }

    /**
     * Wiersz: zapytanie mapy pada, a potem, przy wciąż zbieranym strumieniu, osobny refresh() przyjmuje niepustą
     *   listę → ostatni stan mapy to katalog z serwera, dwa zapytania, W2.
     */
    @Test
    fun seesLateRefresh() {
        val offline = ServerReply.Offline
        val answers = ArrayDeque<ServerReply<BuildingList>>(listOf(offline, LIST))
        val ask: suspend () -> ServerReply<BuildingList> = {
            calls.incrementAndGet()
            answers.removeFirst()
        }
        val late =
            BuildingCatalogRepository(
                serverCopy = null,
                ioContext = EmptyCoroutineContext,
                listBuildings = ask,
            ) { FILE_JSON }
        inRun {
            val seen = mutableListOf<BuildingCatalog>()
            val map = launch { late.catalogUpdates().collect { seen += it } }
            settle()
            late.refresh()
            withTimeoutOrNull(WAIT_MS) { map.join() }
            map.cancel()
            assertEquals(listOf("S-1"), seen.last().buildings.map { it.symbol }, "mapa została na pliku")
            assertEquals(2, calls.get(), "liczba zapytań do serwera")
        }
    }

    /**
     * Wiersz: refresh() w toku na wstrzymanym serwerze → pierwsza emisja mapy to plik w ≤ 1 s, W1.
     *
     * Wymagania: NFR-11
     */
    @Test
    fun givesFileWhileRetryRuns() {
        inRun {
            launch { repository.refresh() }
            settle()
            try {
                val first = withTimeoutOrNull(WAIT_MS) { repository.catalogUpdates().first() }
                val symbols = first?.buildings.orEmpty().map { it.symbol }
                assertEquals(listOf("C-1"), symbols, "mapa czeka na trwające pobranie")
            } finally {
                gate.complete(Unit)
            }
        }
    }

    /**
     * Wiersz: katalog z serwera był już pobrany przez `catalog()` → `catalogUpdates()` emituje go raz i kończy
     *   strumień.
     *
     * Wymagania: NFR-10, NFR-11
     */
    @Test
    fun endsAfterAlreadyDownloadedCatalog() {
        inRun {
            gate.complete(Unit)
            repository.catalog()
            val seen = mutableListOf<BuildingCatalog>()
            val ended =
                withTimeoutOrNull(WAIT_MS) {
                    repository.catalogUpdates().collect { seen += it }
                    true
                }
            assertEquals(true, ended, "strumień nie zakończył się po już pobranym katalogu")
            assertEquals(1, seen.size, "liczba emisji po już pobranym katalogu")
            assertEquals(listOf("S-1"), seen.single().buildings.map { it.symbol }, "wyemitowany katalog")
            assertEquals(1, calls.get(), "liczba zapytań do serwera")
        }
    }

    private suspend fun server(): ServerReply<BuildingList> {
        val mine = calls.incrementAndGet()
        gate.await()
        val isFailing = isFirstCallFailing && mine == 1 && calls.get() > 1
        return if (isFailing) ServerReply.Offline else LIST
    }

    private suspend fun settle() = repeat(YIELDS) { yield() }

    private fun inRun(body: suspend CoroutineScope.() -> Unit) = runBlocking { body() }

    private companion object {
        const val WAIT_MS = 1_000L
        const val YIELDS = 5
        const val FILE_JSON =
            """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[""" +
                """{"type":"Feature","properties":{"kind":"building","symbols":["C-1"],"osm_id":"way/1"},""" +
                """"geometry":{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,0]]]}}]}"""
        val LIST =
            ServerReply.Ok(
                BuildingList(
                    source = "© serwer",
                    buildings =
                        listOf(
                            ApiBuilding(
                                building = Building(symbol = "S-1", name = "Serwer", outline = GeoPolygon(emptyList())),
                                detailLevel = DetailLevel.BASIC,
                            ),
                        ),
                ),
            )
    }
}
