/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.room

import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.room.FloorPlanDao
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.FloorPlan
import io.github.dostepnykampus.core.model.room.Room
import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.core.network.building.PlanReply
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
 * @property labelPoint punkt podpisu pomieszczenia
 * @property liftFloors identyfikatory pięter windy; pusta lista poza windą
 */
public data class RoomSummary(
    val id: String,
    val number: String?,
    val function: String,
    val category: RoomCategory,
    val labelPoint: GeoPoint,
    val liftFloors: List<String> = emptyList(),
)

/** Pomieszczenie [Room] bez geometrii. Wymagania: US2.4, US16.3, NFR-56 */
public fun Room.toSummary(): RoomSummary =
    RoomSummary(
        id = id,
        number = number,
        function = function,
        category = category,
        labelPoint = labelPoint,
        liftFloors = liftFloors,
    )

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
     * Pobiera plan budynku [symbol] (piętra z pomieszczeniami) i zastępuje nim jego kopię. Gdy serwer potwierdzi, że
     * plan się nie zmienił od kopii, kopia zostaje bez zapisu. Gdy pobranie się nie uda, także przy wyczerpanym limicie
     * żądań, kopia zostaje bez zmian i nie jest oznaczana jako uszkodzona; gdy serwer odpowie nieczytelnymi danymi
     * planu, kopia budynku jest usuwana, a budynek zgłasza [isDamaged].
     *
     * @param symbol symbol budynku
     * @return `true`, gdy kopia jest zgodna z planem na serwerze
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
 * [FloorPlans] z serwera (`getBuildingPlan`) z kopią w tabelach `floor_plans`, `floor_rooms` i `floor_plan_tags`.
 * Pobranie wysyła `ETag` kopii; plan bez zmian zostawia kopię bez zapisu. Pomieszczenia piętra odczytane raz
 * zostają w pamięci do następnego pobrania planu budynku.
 *
 * @param dao tabele kopii planów
 * @param damage trwałe oznaczenia nieczytelnych planów
 * @param fetchPlan plan budynku z serwera, warunkowo względem znacznika kopii albo w całości, gdy go nie ma
 * @param ioContext kontekst zapisu i odczytu bazy
 * @param now chwila pobrania w milisekundach epoki
 */
internal class FloorPlanCopy(
    private val dao: FloorPlanDao,
    private val damage: FloorPlanDamage,
    private val fetchPlan: suspend (String, String?) -> ServerReply<PlanReply>,
    private val ioContext: CoroutineContext = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
) : FloorPlans {
    private val read = ConcurrentHashMap<Pair<String, String>, RoomList>()
    private val locks = ConcurrentHashMap<String, Mutex>()

    override suspend fun download(symbol: String): Boolean {
        val reply = fetchPlan(symbol, withContext(ioContext) { dao.tag(symbol) })
        val answer = (reply as? ServerReply.Ok)?.value
        return when {
            reply.isUnreadable() -> lockFor(symbol).withLock { drop(symbol) }
            answer is PlanReply.Changed -> lockFor(symbol).withLock { keep(symbol, answer) }
            else -> answer == PlanReply.Unchanged
        }
    }

    override suspend fun isDamaged(symbol: String): Boolean = damage.contains(symbol)

    private fun lockFor(symbol: String): Mutex = locks.getOrPut(symbol) { Mutex() }

    private suspend fun drop(symbol: String): Boolean {
        damage.set(symbol, isDamaged = true)
        store(symbol = symbol, floors = emptyList(), tag = null)
        return false
    }

    private suspend fun keep(symbol: String, fresh: PlanReply.Changed): Boolean {
        store(symbol = symbol, floors = fresh.plan.floors, tag = fresh.tag)
        damage.set(symbol, isDamaged = false)
        return true
    }

    private suspend fun <T> withReadablePlan(symbol: String, fallback: T, readPlan: suspend () -> T): T =
        lockFor(symbol).withLock {
            if (isDamaged(symbol)) fallback else readPlan()
        }

    private suspend fun store(symbol: String, floors: List<FloorPlan>, tag: String?) {
        val syncedAt = now()
        withContext(ioContext) {
            dao.replace(
                building = symbol,
                plans = floors.map { it.rooms.toPlanEntity(symbol, it.floor, syncedAt) },
                rooms =
                    floors.flatMap { plan ->
                        plan.rooms.rooms.map { it.toEntity(building = symbol, floor = plan.floor.id) }
                    },
                tag = tag,
            )
        }
        read.keys.removeAll { it.first == symbol }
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
