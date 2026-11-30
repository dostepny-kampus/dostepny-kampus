/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.room.FloorPlanDao
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.CoroutineContext

/**
 * Pomieszczenie z kopii planu bez geometrii.
 *
 * Wymagania: US2.4, US16.3, NFR-56
 *
 * @property id identyfikator pomieszczenia
 * @property number numer z danych PWr; `null`, gdy plan go nie podaje
 * @property function funkcja z danych PWr
 * @property category grupa funkcji pomieszczenia
 * @property liftFloors identyfikatory pięter windy; pusta lista poza windą
 */
public data class RoomSummary(
    val id: String,
    val number: String?,
    val function: String,
    val category: RoomCategory,
    val liftFloors: List<String> = emptyList(),
)

/** Pomieszczenie [Room] bez geometrii. Wymagania: US2.4, US16.3, NFR-56 */
public fun Room.toSummary(): RoomSummary =
    RoomSummary(id = id, number = number, function = function, category = category, liftFloors = liftFloors)

/**
 * Raport importu planów pięter.
 *
 * Wymagania: BR-G3, NFR-48
 *
 * @property failed symbole budynków, których planów nie udało się pobrać, w kolejności importu
 */
public data class FloorPlanImportReport(val failed: List<String>)

/**
 * Plany pięter budynków z kopią w telefonie, do rysowania planu bez sieci.
 *
 * Wymagania: US16.1, NFR-10, NFR-40
 */
public interface FloorPlans {
    /**
     * Pobiera piętra i pomieszczenia wszystkich pięter budynku [symbol] i zastępuje nimi jego kopię. Gdy pobranie
     * któregokolwiek piętra się nie uda, kopia zostaje w całości bez zmian; gdy serwer odpowie nieczytelnymi danymi
     * planu, kopia budynku jest usuwana, a budynek zgłasza [isDamaged].
     *
     * @param symbol symbol budynku
     * @return `true`, gdy kopia jest właśnie pobrana z serwera
     */
    public suspend fun download(symbol: String): Boolean

    /**
     * Pobiera plany budynków [symbols] jeden po drugim; błąd jednego budynku nie zatrzymuje pozostałych. Każdy
     * nieudany budynek trafia do raportu i do dziennika.
     *
     * Wymagania: BR-G3, NFR-48
     *
     * @param symbols symbole budynków
     * @return raport z budynkami, których plany się nie pobrały
     */
    public suspend fun importAll(symbols: List<String>): FloorPlanImportReport {
        val failed = symbols.filterNot { download(it) }
        failed.forEach { Timber.w("Import planów pięter nie udał się dla budynku %s", it) }
        return FloorPlanImportReport(failed)
    }

    /** Czy ostatnie pobranie planów budynku [symbol] zwróciło nieczytelne dane; wtedy budynek działa jak podstawowy. */
    public suspend fun isDamaged(symbol: String): Boolean = false

    /** Piętra budynku [symbol] z kopii od najniższego; `null`, gdy kopia nie ma jego pięter. */
    public suspend fun floors(symbol: String): FloorList?

    /** Pomieszczenia piętra [floor] budynku [symbol] z kopii; `null`, gdy kopia nie ma piętra albo jest zepsuta. */
    public suspend fun rooms(symbol: String, floor: String): RoomList?

    /**
     * Pomieszczenia budynku [symbol] z kopii według identyfikatora piętra, bez geometrii; piętro z zepsutą kopią
     * jest pomijane.
     *
     * Wymagania: US2.4, US16.3, NFR-56
     */
    public suspend fun roomFacts(symbol: String): Map<String, List<RoomSummary>> =
        floors(symbol)
            ?.floors
            .orEmpty()
            .mapNotNull { floor ->
                rooms(symbol, floor.id)?.let { list -> floor.id to list.rooms.map(Room::toSummary) }
            }.toMap()
}

/**
 * [FloorPlans] z serwera (`listFloors`, `listFloorRooms`) z kopią w tabelach `floor_plans` i `floor_rooms`.
 * Pomieszczenia piętra odczytane raz zostają w pamięci do następnego pobrania planu budynku.
 *
 * @param dao tabele kopii planów
 * @param damage trwałe oznaczenia nieczytelnych planów
 * @param fetchFloors piętra budynku z serwera
 * @param fetchRooms pomieszczenia piętra budynku z serwera
 * @param ioContext kontekst zapisu i odczytu bazy
 * @param now chwila pobrania w milisekundach epoki
 */
internal class FloorPlanCopy(
    private val dao: FloorPlanDao,
    private val damage: FloorPlanDamage,
    private val fetchFloors: suspend (String) -> ServerReply<FloorList>,
    private val fetchRooms: suspend (String, String) -> ServerReply<RoomList>,
    private val ioContext: CoroutineContext = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) : FloorPlans {
    private val read = ConcurrentHashMap<Pair<String, String>, RoomList>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    override suspend fun download(symbol: String): Boolean {
        val fetched = fetchPlans(symbol)
        if (fetched is PlanFetch.Failed) return false
        val isDamaged = fetched is PlanFetch.Damaged
        val plans = (fetched as? PlanFetch.Plans)?.floors.orEmpty()
        return lockFor(symbol).withLock {
            if (isDamaged) damage.set(symbol, isDamaged = true)
            store(symbol = symbol, plans = plans)
            if (!isDamaged) damage.set(symbol, isDamaged = false)
            !isDamaged
        }
    }

    override suspend fun isDamaged(symbol: String): Boolean = damage.contains(symbol)

    private fun lockFor(symbol: String): Mutex = locks.getOrPut(symbol) { Mutex() }

    private suspend fun <T> withReadablePlan(symbol: String, fallback: T, readPlan: suspend () -> T): T =
        lockFor(symbol).withLock {
            if (isDamaged(symbol)) fallback else readPlan()
        }

    private suspend fun store(symbol: String, plans: List<Pair<Floor, RoomList>>) {
        val syncedAt = now()
        withContext(ioContext) {
            dao.replace(
                building = symbol,
                plans = plans.map { (floor, list) -> list.toPlanEntity(symbol, floor, syncedAt) },
                rooms =
                    plans.flatMap { (floor, list) ->
                        list.rooms.map { it.toEntity(building = symbol, floor = floor.id) }
                    },
            )
        }
        read.keys.removeAll { it.first == symbol }
    }

    private suspend fun fetchPlans(symbol: String): PlanFetch {
        val listed = fetchFloors(symbol)
        val floors = (listed as? ServerReply.Ok)?.run { value.floors }
        return when {
            listed.isUnreadable() -> PlanFetch.Damaged
            floors == null -> PlanFetch.Failed
            else -> fetchRoomsOf(symbol, floors)
        }
    }

    private suspend fun fetchRoomsOf(symbol: String, floors: List<Floor>): PlanFetch {
        val plans = mutableListOf<Pair<Floor, RoomList>>()
        var stop: PlanFetch? = null
        for (floor in floors) {
            val reply = fetchRooms(symbol, floor.id)
            val rooms = (reply as? ServerReply.Ok)?.value
            stop =
                when {
                    reply.isUnreadable() -> PlanFetch.Damaged
                    rooms == null -> PlanFetch.Failed
                    else -> null.also { plans += floor to rooms }
                }
            if (stop != null) break
        }
        return stop ?: PlanFetch.Plans(plans)
    }

    override suspend fun floors(symbol: String): FloorList? =
        withReadablePlan(symbol, null) {
            withContext(ioContext) { dao.floors(symbol) }.takeIf { it.isNotEmpty() }?.let { rows ->
                FloorList(
                    source = rows.first().source,
                    floors = rows.map { Floor(id = it.floor, label = it.label, order = it.order) },
                )
            }
        }

    override suspend fun rooms(symbol: String, floor: String): RoomList? =
        withReadablePlan(symbol, null) {
            read[symbol to floor] ?: withContext(ioContext) {
                dao.plan(building = symbol, floor = floor)?.toRoomList(dao.rooms(building = symbol, floor = floor))
            }?.also { read[symbol to floor] = it }
        }

    override suspend fun roomFacts(symbol: String): Map<String, List<RoomSummary>> =
        withReadablePlan(symbol, emptyMap()) {
            val rows = withContext(ioContext) { dao.roomFacts(symbol) }
            rows
                .groupBy { it.floor }
                .mapNotNull { (floor, floorRows) -> floorRows.toRoomSummaries()?.let { floor to it } }
                .toMap()
        }
}

private const val HTTP_OK = 200

internal fun ServerReply<*>.isUnreadable(): Boolean = this is ServerReply.Fault && code == HTTP_OK

private sealed interface PlanFetch {
    data class Plans(val floors: List<Pair<Floor, RoomList>>) : PlanFetch

    data object Damaged : PlanFetch

    data object Failed : PlanFetch
}
