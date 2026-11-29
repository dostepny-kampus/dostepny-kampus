/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.building

import android.content.res.AssetManager
import android.database.sqlite.SQLiteException
import io.github.dostepnykampus.core.data.server.ServerBuildings
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.data.server.map
import io.github.dostepnykampus.core.database.cache.ServerCopyDao
import io.github.dostepnykampus.core.geo.building.parseBuildingCatalog
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.network.building.ApiBuilding
import io.github.dostepnykampus.core.network.building.BuildingList
import io.github.dostepnykampus.core.network.building.DetailLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.coroutines.CoroutineContext

private typealias Running = CompletableDeferred<Result<BuildingCatalog>>

/** Plik konturów OSM w zasobach aplikacji; przy budowie kopiuje go z `data/buildings` zadanie `copyBuildingsAsset`. */
public const val BUILDINGS_ASSET: String = "pwr-buildings.geojson"

/**
 * Katalog budynków dla mapy. Z [listBuildings] kontury, nazwy, atrybucja i wejścia są z serwera; lista bez wejść
 * zostawia wejścia z pliku konturów budynków podanych przez serwer. Bez niego, przy błędzie albo pustej liście katalog
 * jest z pliku, chyba że wcześniej pobrano katalog z serwera albo jego kopię w [serverCopy]. Budynki są sortowane
 * naturalnie po symbolu (A-2 przed A-10), bez wejść `emergency`, `exit` i `garage`. Wspólne pobranie łączą
 * [catalogUpdates], [catalog] (bez katalogu w pamięci) i [refresh]; błąd idzie do czekających, a po anulowaniu
 * prowadzącego ponawiają je. [syncedAt] to chwila pobrania z serwera katalogu widzianego teraz przez repozytorium.
 *
 * Wymagania: US1, US1.2, US1.4, US17.3, BR-25, NFR-11, NFR-10
 *
 * @param serverCopy kopie odpowiedzi serwera w bazie; `null` zostawia katalog bez kopii
 * @param ioContext kontekst odczytu pliku i parsowania, np. dyspozytor wejścia-wyjścia
 * @param listBuildings lista z serwera; `null` zostawia katalog wyłącznie z pliku
 * @param nowMillis zegar chwili pobrania listy z serwera
 * @param readGeoJson odczyt treści pliku konturów
 */
public class BuildingCatalogRepository internal constructor(
    serverCopy: ServerCopyDao?,
    private val ioContext: CoroutineContext,
    private val listBuildings: (suspend () -> ServerReply<BuildingList>)? = null,
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val readGeoJson: () -> String,
) {
    private val lock = Any()
    private var inflight: Running? = null
    private val state = MutableStateFlow(CatalogState())
    private val copy = serverCopy?.let { dao -> buildingCopy(dao, ioContext) }

    @Volatile private var bundled: BuildingCatalog? = null

    private val reading = Mutex()

    /**
     * Katalog bez kopii listy budynków w bazie.
     *
     * @param ioContext kontekst odczytu pliku i parsowania, np. dyspozytor wejścia-wyjścia
     * @param listBuildings lista budynków podstawowych z serwera; `null` zostawia katalog wyłącznie z pliku
     * @param nowMillis zegar chwili pobrania listy z serwera
     * @param readGeoJson odczyt treści pliku konturów
     */
    public constructor(
        ioContext: CoroutineContext,
        listBuildings: (suspend () -> ServerReply<ServerBuildings>)? = null,
        nowMillis: () -> Long = System::currentTimeMillis,
        readGeoJson: () -> String,
    ) : this(null, ioContext, listBuildings?.let(::basicList), nowMillis, readGeoJson)

    /**
     * Zwraca zapamiętany katalog budynków od razu (także w trakcie [refresh]); gdy nie ma go jeszcze w pamięci,
     * ładuje go i dzieli trwające pobranie.
     *
     * @throws IllegalArgumentException gdy plik konturów ma zły format
     */
    public suspend fun catalog(): BuildingCatalog = fetched(isFresh = false)

    /**
     * Strumień katalogu dla mapy: najpierw katalog z pliku (albo już pobrany z serwera), bez czekania na pobranie,
     * potem katalog z serwera, gdy ten odpowie niepustą listą, także przyjęty przez [catalog] lub [refresh]. Błąd,
     * brak sieci i pusta lista nie dają drugiej emisji. Strumień kończy się po katalogu z serwera; bez niego czeka na
     * katalog przyjęty później (np. przez [refresh]) i kończy go anulowanie zbierającego.
     *
     * @throws IllegalArgumentException gdy plik konturów ma zły format
     */
    public fun catalogUpdates(): Flow<BuildingCatalog> =
        channelFlow {
            val ready = state.value.downloaded?.catalog
            if (ready != null) {
                send(ready)
            } else {
                val first = readBundled(isFresh = false)
                send(first)
                launch { fetched(isFresh = false) }
                send(state.map { it.downloaded?.catalog }.filterNotNull().first { server -> server !== first })
            }
        }

    /**
     * Pyta serwer i czyta plik od nowa, zapamiętuje wynik i zwraca katalog dla „Spróbuj ponownie”, gdy budynku
     * nie ma w telefonie. Gdy pobranie już trwa, czeka na jego wynik. Gdy serwer nie odpowie, zostaje
     * ostatni katalog z serwera, a bez niego kopia z bazy, a bez kopii plik.
     *
     * Wymagania: NFR-10
     *
     * @throws IllegalArgumentException gdy plik konturów ma zły format
     */
    public suspend fun refresh(): BuildingCatalog = fetched(isFresh = true)

    /**
     * Katalog, który telefon już ma, bez czekania: pobrany z serwera albo z pliku; `null` przed pierwszym odczytem
     * przez [catalog], [catalogUpdates] albo [refresh].
     */
    public fun current(): BuildingCatalog? = state.value.cached ?: bundled

    /**
     * Chwila ostatniego, udanego pobrania listy budynków z serwera, które widzi katalog; `null`, gdy katalog
     * jest z pliku.
     *
     * Wymagania: NFR-10
     */
    public fun syncedAt(): Instant? = state.value.syncedAt

    private suspend fun fetched(isFresh: Boolean): BuildingCatalog {
        val ready = if (isFresh) null else state.value.cached
        if (ready != null) return ready
        val mine = CompletableDeferred<Result<BuildingCatalog>>()
        val (cached, running) =
            synchronized(lock) {
                val existing = if (isFresh) null else state.value.cached
                val current = if (existing == null) inflight else null
                if (existing == null && current == null) inflight = mine
                existing to current
            }
        return when {
            cached != null -> cached
            running == null -> lead(mine, isFresh)
            else -> follow(running, isFresh)
        }
    }

    private suspend fun follow(running: Running, isFresh: Boolean): BuildingCatalog {
        running.join()
        return if (running.isCancelled) fetched(isFresh) else running.await().getOrThrow()
    }

    private suspend fun lead(mine: Running, isFresh: Boolean): BuildingCatalog =
        try {
            supervisorScope {
                val work =
                    async(start = CoroutineStart.UNDISPATCHED) {
                        load(isFresh, mine).also { mine.complete(Result.success(it)) }
                    }
                work.invokeOnCompletion { cause ->
                    if (cause != null && cause !is CancellationException) mine.complete(Result.failure(cause))
                }
                work.await()
            }
        } finally {
            synchronized(lock) { inflight = null }
            mine.cancel()
        }

    private suspend fun load(isFresh: Boolean, mine: Running): BuildingCatalog {
        val started = System.nanoTime()
        val file = readBundled(isFresh)
        val server = nonEmptyServerList()
        var source = if (server != null) "serwer" else "poprzedni odczyt"
        if (server != null) {
            val syncedAtMillis = nowMillis()
            val ready = file.withServerList(server)
            state.value = CatalogState(downloaded = Downloaded(ready, syncedAtMillis))
            mine.complete(Result.success(ready))
            copy?.let { store -> copyOrNull("zapis") { store.save(server, Instant.ofEpochMilli(syncedAtMillis)) } }
        } else if (state.value.downloaded == null) {
            val restored = copy?.let { store -> copyOrNull("odczyt") { store.restore() } }
            val downloaded = restored?.let { Downloaded(file.withServerList(it.value), it.syncedAt.toEpochMilli()) }
            state.value = CatalogState(downloaded = downloaded, fallback = if (downloaded == null) file else null)
            source = if (restored != null) "kopia z bazy" else "plik"
        }
        val result = state.value.cached ?: file
        Timber.i("Katalog budynków: %s, %d budynków, %d ms", source, result.buildings.size, elapsedMillis(started))
        return result
    }

    private suspend fun readBundled(isFresh: Boolean): BuildingCatalog =
        reading.withLock {
            (if (isFresh) null else bundled)
                ?: withContext(ioContext) { parseBuildingCatalog(readGeoJson()).forVisitors() }.also { bundled = it }
        }

    private suspend fun nonEmptyServerList(): BuildingList? {
        val result = listBuildings?.invoke()
        return if (result is ServerReply.Ok && result.value.buildings.isNotEmpty()) result.value else null
    }

    /** Katalog z serwera (albo z jego kopii w bazie) razem z chwilą pobrania listy: jedna wartość stanu. */
    private data class Downloaded(val catalog: BuildingCatalog, val syncedAtMillis: Long)

    /** Jedno źródło bieżącego katalogu i chwili pobrania dla [current], [catalog], [catalogUpdates] i [syncedAt]. */
    private data class CatalogState(
        val downloaded: Downloaded? = null,
        val fallback: BuildingCatalog? = null,
    ) {
        val cached: BuildingCatalog? get() = downloaded?.catalog ?: fallback

        val syncedAt: Instant? get() = downloaded?.run { Instant.ofEpochMilli(syncedAtMillis) }
    }
}

/** [BuildingCatalogRepository] na pliku [BUILDINGS_ASSET]; [listBuildings] to lista z serwera, a bez niej sam plik. */
internal fun assetRepository(
    assets: AssetManager,
    ioContext: CoroutineContext = Dispatchers.IO,
    listBuildings: (suspend () -> ServerReply<BuildingList>)? = null,
    serverCopy: ServerCopyDao? = null,
): BuildingCatalogRepository =
    BuildingCatalogRepository(
        ioContext = ioContext,
        listBuildings = listBuildings,
        readGeoJson = { assets.open(BUILDINGS_ASSET).bufferedReader().use { it.readText() } },
        serverCopy = serverCopy,
    )

internal fun elapsedMillis(startedNanos: Long): Long = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos)

internal suspend fun <T> copyOrNull(action: String, block: suspend () -> T): T? =
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: IOException) {
        logCopyFailure(action, error)
        null
    } catch (error: SQLiteException) {
        logCopyFailure(action, error)
        null
    } catch (error: IllegalStateException) {
        logCopyFailure(action, error)
        null
    } catch (error: IllegalArgumentException) {
        logCopyFailure(action, error)
        null
    }

private fun logCopyFailure(action: String, error: Throwable) {
    Timber.w("Kopia katalogu budynków (%s): %s", action, error.javaClass.simpleName)
}

private fun basicList(list: suspend () -> ServerReply<ServerBuildings>): suspend () -> ServerReply<BuildingList> =
    { list().map { found -> BuildingList(found.source, found.apiBuildings()) } }

private fun ServerBuildings.apiBuildings(): List<ApiBuilding> =
    buildings.map { ApiBuilding(it, if (it.symbol in detailed) DetailLevel.DETAILED else DetailLevel.BASIC) }
