/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.room.FloorPlanDao
import io.github.dostepnykampus.core.database.room.FloorPlanEntity
import io.github.dostepnykampus.core.database.room.FloorPlanTagEntity
import io.github.dostepnykampus.core.database.room.FloorRoomEntity
import io.github.dostepnykampus.core.database.room.FloorRoomFact
import io.github.dostepnykampus.core.model.GeoMultiPolygon
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.BuildingPlan
import io.github.dostepnykampus.core.model.room.FloorPlan
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.network.building.PlanReply
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Kopia planu budynku: pobranie całości z piętrami windy, odczyt bez sieci, stara kopia przy błędzie i 429,
 * zapytanie warunkowe ze znacznikiem kopii.
 *
 * Wymagania: US16.1, NFR-10, NFR-34, NFR-48
 */
class FloorPlanCopyTest {
    @TempDir
    lateinit var temp: File

    private var storeJob = Job()
    private var damage: FloorPlanDamage? = null

    @AfterEach
    fun closeDataStore() {
        runBlocking { storeJob.cancelAndJoin() }
    }

    @Test
    fun readsCopyWithoutNetwork() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            val online = dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) })
            val offline = dao.copy(floors = { ServerReply.Offline }, rooms = { _, _ -> ServerReply.Offline })
            assertEquals(true, online.download(C13), "Pobranie planu z serwera się nie udało")
            assertEquals(false, offline.download(C13), "Pobranie bez sieci zgłosiło sukces")
            val read = listOf("P0", "P1", "P9").map { offline.rooms(symbol = C13, floor = it) }
            val expected = listOf(FLOORS, plan("P0"), plan("P1"), null)
            assertEquals(expected, listOf(offline.floors(C13)) + read, "Odczyt kopii bez sieci nie zgadza się")
        }

    @Test
    fun keepsCopyWhenFloorFails() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            val broken =
                dao.copy(rooms = { _, floor -> if (floor == "P1") ServerReply.Offline else ServerReply.Ok(EMPTY) })
            assertEquals(false, broken.download(C13), "Błąd piętra zgłosił sukces")
            assertEquals(plan("P0"), broken.rooms(symbol = C13, floor = "P0"), "Błąd piętra zmienił kopię")
        }

    @Test
    fun clearsCopyOfBasicBuilding() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            val basic = dao.copy(floors = { ServerReply.Ok(FloorList(SOURCE, emptyList())) })
            assertEquals(true, basic.download(C13), "Budynek bez pięter nie dał sukcesu")
            val left = listOf(basic.floors(C13), basic.rooms(symbol = C13, floor = "P0"))
            assertEquals(listOf(null, null), left, "Kopia budynku bez pięter została")
        }

    @Test
    fun givesNothingForBrokenCopy() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            dao.rooms.replaceAll { it.copy(category = "GARAGE") }
            assertEquals(null, dao.copy().rooms(symbol = C13, floor = "P0"), "Zepsuta kopia dała plan")
        }

    /** Wiersz: piętro odczytane raz idzie z pamięci, a nowe pobranie planu budynku daje nowe pomieszczenia. */
    @Test
    fun keepsReadFloorInMemory() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            var floor = plan("P0")
            val copy = dao.copy(rooms = { _, _ -> ServerReply.Ok(floor) })
            copy.download(C13)
            val first = copy.rooms(symbol = C13, floor = "P0")
            dao.rooms.clear()
            val kept = copy.rooms(symbol = C13, floor = "P0")
            floor = plan("P1")
            copy.download(C13)
            val fresh = copy.rooms(symbol = C13, floor = "P0")

            assertEquals(listOf(first, plan("P1")), listOf(kept, fresh), "Pamięć piętra")
        }

    @Test
    fun readsRoomFactsWithoutGeometry() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            dao.plans.replaceAll { it.copy(outlineJson = "{zepsute") }
            dao.rooms.replaceAll { it.copy(geometryJson = "{zepsute") }
            val expected = mapOf("P0" to floorSummaries("P0"), "P1" to floorSummaries("P1"))
            assertEquals(expected, dao.copy().roomFacts(C13), "Fakty o piętrach nie powinny dekodować geometrii")
        }

    @Test
    fun skipsBrokenRoomCategory() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            dao.rooms.replaceAll { if (it.floor == "P0") it.copy(category = "GARAGE") else it }
            val expected = mapOf("P1" to floorSummaries("P1"))
            assertEquals(expected, dao.copy().roomFacts(C13), "Zepsute piętro powinno zostać pominięte")
        }

    @Test
    fun dropsCopyOfDamagedBuilding() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).download(C13)
            val damaged = dao.copy(rooms = { _, floor -> damagedFloor(floor) })
            assertEquals(false, damaged.download(C13), "Uszkodzony plan zgłosił sukces")
            val left = listOf(damaged.floors(C13), damaged.rooms(symbol = C13, floor = "P0"))
            assertEquals(listOf(null, null), left, "Kopia budynku z uszkodzonym planem została")
            storeJob.cancelAndJoin()
            storeJob = Job()
            damage = null
            val restarted = dao.copy(floors = { ServerReply.Offline })
            assertEquals(true, restarted.isDamaged(C13), "Odtworzona kopia zgubiła oznaczenie uszkodzenia")
            assertEquals(false, restarted.download(C13), "Pobranie bez sieci zgłosiło sukces")
            assertEquals(true, restarted.isDamaged(C13), "Brak sieci usunął oznaczenie uszkodzenia")
            val repaired = dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) })
            assertEquals(true, repaired.download(C13), "Poprawny plan nie dał sukcesu")
            assertEquals(false, dao.copy().isDamaged(C13), "Poprawny plan zostawił oznaczenie uszkodzenia")
        }

    @Test
    fun reportsDamagedBuilding() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            val copy =
                dao.copy(
                    floors = { symbol -> if (symbol == "B-1") ServerReply.Fault(200) else ServerReply.Ok(FLOORS) },
                    rooms = { _, floor -> ServerReply.Ok(plan(floor)) },
                )
            val report = copy.importAll(BUILDINGS)
            val hasPlans = BUILDINGS.map { copy.floors(it) != null }
            assertEquals(listOf("B-1"), report.failed, "Raport importu nie wskazuje uszkodzonego budynku")
            assertEquals(listOf(true, false, true, true, true), hasPlans, "Plany pozostałych budynków")
        }

    /** Wiersz: drugi start z niezmienionymi planami pyta raz o każdy budynek ze znacznikiem i nic nie zapisuje. */
    @Test
    fun skipsUnchangedPlansOnRestart() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            val asked = mutableListOf<Pair<String, String?>>()
            val server: suspend (String, String?) -> ServerReply<PlanReply> = { symbol, tag ->
                asked += symbol to tag
                val fresh = PlanReply.Changed(plan = BuildingPlan(SOURCE, FLOORS.floors.map(::floorPlan)), "t-$symbol")
                ServerReply.Ok(if (tag == "t-$symbol") PlanReply.Unchanged else fresh)
            }
            val symbols = (1..26).map { "B-$it" }
            dao.copy(plan = server).importAll(symbols)
            val written = dao.writes
            asked.clear()
            val second = dao.copy(plan = server)
            val report = second.importAll(symbols)
            assertEquals(symbols.map { it to "t-$it" }, asked, "Drugi start nie pyta warunkowo raz o każdy budynek")
            assertEquals(listOf(emptyList<String>(), written), listOf(report.failed, dao.writes), "Zapis albo błąd")
            assertEquals(plan("P1"), second.rooms(symbol = "B-26", floor = "P1"), "Kopia planu bez zmian zniknęła")
        }

    @Test
    fun keepsCopyWhenThrottled() =
        runBlocking {
            val dao = FakeFloorPlanDao()
            dao.copy(rooms = { _, floor -> ServerReply.Ok(plan(floor)) }).importAll(BUILDINGS)
            val throttled =
                dao.copy(plan = { symbol, _ -> if (symbol == C13) ServerReply.Fault(THROTTLED) else UNCHANGED })
            val report = throttled.importAll(BUILDINGS)
            assertEquals(listOf(C13), report.failed, "429 nie trafił do raportu albo zatrzymał pozostałe budynki")
            val left = listOf(throttled.isDamaged(C13), throttled.rooms(symbol = C13, floor = "P0"))
            assertEquals(listOf(false, plan("P0")), left, "429 oznaczył plan jako uszkodzony albo zmienił kopię")
        }

    private fun floorPlan(floor: Floor): FloorPlan = FloorPlan(floor = floor, rooms = plan(floor.id))

    private suspend fun composedPlan(
        symbol: String,
        floors: suspend (String) -> ServerReply<FloorList>,
        rooms: suspend (String, String) -> ServerReply<RoomList>,
    ): ServerReply<PlanReply> {
        val listed = floors(symbol)
        if (listed !is ServerReply.Ok) return listed.failure()
        val replies = listed.value.floors.map { it to rooms(symbol, it.id) }
        val failed = replies.firstOrNull { it.second !is ServerReply.Ok }?.second
        return failed?.failure() ?: run {
            val planned = replies.map { (floor, reply) -> FloorPlan(floor, reply.value()) }
            ServerReply.Ok(PlanReply.Changed(plan = BuildingPlan(listed.value.source, planned), tag = null))
        }
    }

    private fun ServerReply<*>.failure(): ServerReply<Nothing> =
        when (this) {
            is ServerReply.Ok -> error("Odpowiedź udana nie jest błędem")
            ServerReply.Offline -> ServerReply.Offline
            ServerReply.Missing -> ServerReply.Missing
            is ServerReply.Fault -> this
        }

    private fun <T> ServerReply<T>.value(): T = (this as ServerReply.Ok<T>).value

    private fun damagedFloor(floor: String): ServerReply<RoomList> =
        if (floor == "P1") ServerReply.Fault(200) else ServerReply.Ok(plan(floor))

    private fun floorSummaries(floor: String): List<RoomSummary> =
        listOf(
            summary(id = "$floor.1", number = "101", category = RoomCategory.ELEVATOR, liftFloors = listOf("P0", "P1")),
            summary(id = "$floor.2", number = null, category = RoomCategory.CORRIDOR, liftFloors = emptyList()),
        )

    private fun summary(id: String, number: String?, category: RoomCategory, liftFloors: List<String>) =
        RoomSummary(
            id = id,
            number = number,
            function = category.name.lowercase(),
            category = category,
            labelPoint = point(17.05 to 51.05),
            liftFloors = liftFloors,
        )

    private fun FakeFloorPlanDao.copy(
        floors: suspend (String) -> ServerReply<FloorList> = { ServerReply.Ok(FLOORS) },
        rooms: suspend (String, String) -> ServerReply<RoomList> = { _, _ -> ServerReply.Offline },
        plan: suspend (String, String?) -> ServerReply<PlanReply> = { symbol, _ ->
            composedPlan(symbol, floors, rooms)
        },
    ): FloorPlans =
        FloorPlanCopy(
            dao = this,
            damage = damageStore(),
            fetchPlan = plan,
            ioContext = EmptyCoroutineContext,
            now = { 42 },
        )

    private fun damageStore(): FloorPlanDamage {
        val stored = damage
        if (stored != null) return stored
        val store =
            PreferenceDataStoreFactory.create(scope = CoroutineScope(storeJob)) {
                temp.resolve("plany-pieter.preferences_pb")
            }
        return FloorPlanDamage(store).also { damage = it }
    }

    private fun plan(floor: String): RoomList =
        RoomList(
            source = SOURCE,
            floorOutline = AREA,
            rooms =
                listOf(
                    room("$floor.1", RoomCategory.ELEVATOR, "101").copy(liftId = "w1", liftFloors = listOf("P0", "P1")),
                    room("$floor.2", RoomCategory.CORRIDOR, null),
                ),
        )

    private fun room(id: String, category: RoomCategory, number: String?): Room =
        Room(
            id = id,
            number = number,
            function = category.name.lowercase(),
            category = category,
            geometry = AREA,
            labelPoint = point(17.05 to 51.05),
            isLabelled = number != null,
        )

    private companion object {
        const val SOURCE = "Politechnika Wrocławska"
        const val C13 = "C-13"
        const val THROTTLED = 429
        val UNCHANGED = ServerReply.Ok(PlanReply.Unchanged)
        val BUILDINGS = listOf("A-1", "B-1", C13, "D-1", "D-2")
        val FLOORS = FloorList(source = SOURCE, floors = listOf(floor(0, "Parter"), floor(1, "1 piętro")))
        val EMPTY = RoomList(SOURCE, GeoMultiPolygon(emptyList()), emptyList())
        val AREA =
            GeoMultiPolygon(
                listOf(GeoPolygon(listOf(listOf(17.0 to 51.0, 17.1 to 51.0, 17.1 to 51.1, 17.0 to 51.0).map(::point)))),
            )

        fun floor(order: Int, label: String): Floor = Floor(id = "P$order", label = label, order = order)

        fun point(lonLat: Pair<Double, Double>): GeoPoint = GeoPoint(longitude = lonLat.first, latitude = lonLat.second)
    }
}

/** Tabele kopii planów w pamięci; `replace` zastępuje cały budynek jak transakcja w Room. */
private class FakeFloorPlanDao : FloorPlanDao {
    val plans = mutableListOf<FloorPlanEntity>()
    val rooms = mutableListOf<FloorRoomEntity>()
    val tags = mutableMapOf<String, String>()
    var writes = 0

    override suspend fun tag(building: String): String? = tags[building]

    override suspend fun deleteTag(building: String) {
        tags.remove(building)
    }

    override suspend fun insertTag(tag: FloorPlanTagEntity) {
        tags[tag.building] = tag.tag
    }

    override suspend fun floors(building: String): List<FloorPlanEntity> =
        plans.filter { it.building == building }.sortedBy { it.order }

    override suspend fun plan(building: String, floor: String): FloorPlanEntity? =
        plans.firstOrNull { it.building == building && it.floor == floor }

    override suspend fun rooms(building: String, floor: String): List<FloorRoomEntity> =
        rooms.filter { it.building == building && it.floor == floor }.sortedBy { it.id }

    override suspend fun roomFacts(building: String): List<FloorRoomFact> =
        rooms
            .asSequence()
            .filter { it.building == building }
            .sortedWith(compareBy({ it.floor }, { it.id }))
            .map { it.fact() }
            .toList()

    private fun FloorRoomEntity.fact() =
        FloorRoomFact(
            floor = floor,
            id = id,
            number = number,
            category = category,
            function = function,
            labelLongitude = labelLongitude,
            labelLatitude = labelLatitude,
            liftFloorsJson = liftFloorsJson,
        )

    override suspend fun deleteRooms(building: String) {
        rooms.removeAll { it.building == building }
    }

    override suspend fun deletePlans(building: String) {
        writes += 1
        plans.removeAll { it.building == building }
    }

    override suspend fun insertPlans(plans: List<FloorPlanEntity>) {
        this.plans += plans
    }

    override suspend fun insertRooms(rooms: List<FloorRoomEntity>) {
        this.rooms += rooms
    }
}
