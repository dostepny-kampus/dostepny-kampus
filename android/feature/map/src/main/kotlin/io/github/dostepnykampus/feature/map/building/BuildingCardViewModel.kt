/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.CardEntrances
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.di.ComputeContext
import io.github.dostepnykampus.core.data.network.NetworkStatus
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.submission.own.OwnSubmissions
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.building.Entrance
import io.github.dostepnykampus.core.model.building.EvacuationExit
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.building.floor.FloorFacts
import io.github.dostepnykampus.feature.map.building.floor.floorFactsOf
import io.github.dostepnykampus.feature.map.building.floor.withEntrances
import io.github.dostepnykampus.feature.map.trace.MapTrace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

private const val STOP_TIMEOUT_MS = 5_000L

/** Stan karty budynku V2. Wymagania: US2 */
sealed interface BuildingCardUiState {
    /** Katalog jeszcze się wczytuje. */
    data object Loading : BuildingCardUiState

    /** Symbolu nie ma w katalogu zapisanym w telefonie. */
    data object Missing : BuildingCardUiState

    /**
     * Karta budynku z katalogu.
     *
     * Wymagania: BR-25
     *
     * @property symbol symbol budynku, np. `A-1`
     * @property name nazwa z danych; `null`, gdy danych nazwy nie ma
     * @property entrances wejścia odwiedzających, zalecane pierwsze
     * @property barriers zgłoszenia przyjęte tego budynku; pusta lista, gdy dane o barierach są, a budynek nie ma
     *   zgłoszeń; `null`, gdy telefon nie ma danych o barierach
     * @property floors fakty o piętrach z planów PWr; `null`, gdy budynek nie ma planu w telefonie
     * @property isBasic czy serwer podał budynek jako podstawowy, bez planu pięter, albo jego plany są uszkodzone;
     *   fałsz, gdy telefon nie ma jeszcze listy budynków z serwera
     * @property evacuationExits wyjścia ewakuacyjne z planów PWr; pusta lista, gdy dane ich nie podają
     * @property ownBarrierIds identyfikatory własnych zgłoszeń zalogowanego konta
     * @property symbols wszystkie symbole karty w kolejności katalogu; kilka przy konturze wspólnym bez planów
     */
    data class Ready(
        val symbol: String,
        val name: String?,
        val entrances: List<OrderedEntrance>,
        val barriers: List<AcceptedBarrier>? = null,
        val floors: FloorFacts? = null,
        val isBasic: Boolean = false,
        val evacuationExits: List<EvacuationExit> = emptyList(),
        val ownBarrierIds: Set<String> = emptySet(),
        val symbols: List<String> = listOf(symbol),
    ) : BuildingCardUiState
}

/** Źródła danych i kontekst obliczeń karty budynku V2. Wymagania: US2, US17.3, US16.3, BR-3, BR-18 */
data class BuildingCardSources
    @Inject
    constructor(
        internal val serverEntrances: ServerEntrances,
        internal val acceptedBarriers: AcceptedBarriers,
        internal val plans: FloorPlans,
        internal val ownSubmissions: OwnSubmissions,
        @ComputeContext internal val computeContext: CoroutineContext = Dispatchers.Default,
    )

/**
 * Karta budynku [symbol] z katalogu w telefonie, czytanego, gdy ekran jest widoczny, i jeszcze 5 s po zniknięciu.
 * [retry] pyta serwer i czyta plik od nowa. Pierwszy stan ma to, co telefon już zna: wejścia z pliku, wejścia
 * i wyjścia z karty serwera pobranej wcześniej i zgłoszenia przyjęte z ostatniego pobrania. Równolegle karta pyta raz
 * `serverEntrances` i zgłoszenia przyjęte; niepusta lista wejść z serwera zastępuje wejścia z pliku, pusta je zostawia.
 * Fakty o piętrach bierze najpierw z kopii planu w telefonie, a po pobraniu planu z nowej kopii. Zamknięcie karty
 * przerywa pobieranie.
 *
 * Wymagania: US2, BR-25, NFR-12, US17.3, NFR-10, US2.2, US2.4, US2.7, NFR-56, US16.3, US2.6, BR-3, BR-18
 */
@HiltViewModel(assistedFactory = BuildingCardViewModel.Factory::class)
class BuildingCardViewModel
    @AssistedInject
    constructor(
        @Assisted val symbol: String,
        repository: BuildingCatalogRepository,
        networkStatus: NetworkStatus,
        sources: BuildingCardSources,
    ) : ViewModel() {
        private val attempts = MutableStateFlow(0)

        private val known =
            initialCard(symbol = symbol, repository = repository, entrances = sources.serverEntrances)

        private val serverCard = MutableStateFlow(known ?: CardEntrances(emptyList()))

        private val barriers = MutableStateFlow(sources.acceptedBarriers.known())

        private val floors = MutableStateFlow(StoredFloors(facts = null))

        private val ownIds = sources.ownSubmissions.observe().map { rows -> rows.mapTo(mutableSetOf()) { it.id } }

        private val cachedEntrances = AtomicReference<CachedEntrances?>(null)

        private val first =
            repository.current()?.let { catalog ->
                cardState(
                    catalog = catalog,
                    card = serverCard.value,
                    accepted = barriers.value,
                    floors = StoredFloors(facts = null),
                    own = emptySet(),
                )
            } ?: BuildingCardUiState.Loading

        private val states =
            combine(
                flow = attempts.map { attempt -> catalogFor(repository, attempt) },
                flow2 = serverCard,
                flow3 = barriers,
                flow4 = floors,
                flow5 = ownIds,
            ) { catalog, card, accepted, stored, own ->
                cardState(catalog = catalog, card = card, accepted = accepted, floors = stored, own = own)
            }

        /** Bieżący stan karty. */
        val uiState: StateFlow<BuildingCardUiState> =
            states
                .distinctUntilChanged()
                .flowOn(sources.computeContext)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = first,
                )

        /** Czy jest internet; na start prawda, żeby linia „Bez internetu” nie mignęła. Wymagania: NFR-10, US2.8 */
        val online: StateFlow<Boolean> =
            networkStatus
                .isOnline()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), true)

        init {
            viewModelScope.launch {
                floors.value = withContext(sources.computeContext) { storedFloors(sources.plans, symbol) }
                if (sources.plans.download(symbol) || sources.plans.isDamaged(symbol)) {
                    floors.value = withContext(sources.computeContext) { storedFloors(sources.plans, symbol) }
                }
            }
            viewModelScope.launch {
                val own = sources.serverEntrances.cardEntrances(symbol)
                serverCard.value = own
                val groupSymbols =
                    withContext(sources.computeContext) { repository.catalog().sharedGroup(symbol).map { it.symbol } }
                if (groupSymbols.size > 1) {
                    val cards =
                        groupSymbols.associateWith { item ->
                            if (item == symbol) own else sources.serverEntrances.cardEntrances(item)
                        }
                    serverCard.value = mergeCardEntrances(symbols = groupSymbols, cards = cards)
                }
            }
            viewModelScope.launch {
                val accepted = sources.acceptedBarriers.barriers()
                barriers.value = sources.acceptedBarriers.syncedAt()?.let { accepted }
            }
        }

        /** Wariant dla testów z pojedynczymi źródłami bez [BuildingCardSources]. */
        constructor(
            symbol: String,
            repository: BuildingCatalogRepository,
            networkStatus: NetworkStatus,
            serverEntrances: ServerEntrances = ServerEntrances { emptyList() },
            acceptedBarriers: AcceptedBarriers = AcceptedBarriers { emptyList() },
            plans: FloorPlans = NoFloorPlans,
        ) : this(
            symbol = symbol,
            repository = repository,
            networkStatus = networkStatus,
            sources =
                BuildingCardSources(
                    serverEntrances = serverEntrances,
                    acceptedBarriers = acceptedBarriers,
                    plans = plans,
                    ownSubmissions = OwnSubmissions { flowOf(emptyList()) },
                    computeContext = EmptyCoroutineContext,
                ),
        )

        /** „Spróbuj ponownie”, gdy budynku nie ma w telefonie. Wymagania: NFR-10 */
        fun retry() {
            attempts.value++
        }

        private fun cardState(
            catalog: BuildingCatalog,
            card: CardEntrances,
            accepted: List<AcceptedBarrier>?,
            floors: StoredFloors,
            own: Set<String>,
        ): BuildingCardUiState =
            MapTrace.section(name = MapTrace.CARD_STATE_SECTION) {
                val group = catalog.sharedGroup(symbol)
                val primary = group.firstOrNull()
                if (primary == null) {
                    BuildingCardUiState.Missing
                } else {
                    val symbols = group.map(Building::symbol)
                    val buildingBarriers = accepted?.filter { barrier -> barrier.buildingSymbol in symbols }
                    val catalogEntrances =
                        distinctEntrancesById(catalog.entrances.filter { it.buildingSymbol in symbols })
                    val raw = card.entrances.ifEmpty { catalogEntrances }
                    BuildingCardUiState.Ready(
                        symbol = primary.symbol,
                        name = group.firstNotNullOfOrNull(Building::name),
                        entrances = orderedEntrancesFor(raw = raw, accepted = buildingBarriers),
                        barriers = buildingBarriers,
                        floors = floors.facts?.withEntrances(raw),
                        isBasic = floors.isDamaged || isListedBasic(catalog, symbols),
                        evacuationExits = card.evacuationExits,
                        ownBarrierIds = own,
                        symbols = symbols,
                    )
                }
            }

        private fun orderedEntrancesFor(raw: List<Entrance>, accepted: List<AcceptedBarrier>?): List<OrderedEntrance> {
            val applied = accepted.orEmpty()
            val previous = cachedEntrances.get()
            if (previous != null && previous.raw == raw && previous.barriers == applied) {
                return previous.ordered
            }
            val ordered = orderedEntrances(raw, applied)
            cachedEntrances.set(CachedEntrances(raw = raw, barriers = applied, ordered = ordered))
            return ordered
        }

        private suspend fun catalogFor(repository: BuildingCatalogRepository, attempt: Int): BuildingCatalog =
            if (attempt == 0) repository.catalog() else repository.refresh()

        /** Tworzy [BuildingCardViewModel] dla symbolu z trasy V2. */
        @AssistedFactory
        interface Factory {
            /** Karta budynku [symbol]. */
            fun create(symbol: String): BuildingCardViewModel
        }
    }

private data class CachedEntrances(
    val raw: List<Entrance>,
    val barriers: List<AcceptedBarrier>,
    val ordered: List<OrderedEntrance>,
)

internal fun isListedBasic(catalog: BuildingCatalog, symbols: List<String>): Boolean =
    catalog.hasServerList && symbols.none { it in catalog.detailed }

internal data class StoredFloors(val facts: FloorFacts?, val isDamaged: Boolean = false)

internal suspend fun storedFloors(plans: FloorPlans, symbol: String): StoredFloors =
    StoredFloors(facts = storedFloorFacts(plans, symbol), isDamaged = plans.isDamaged(symbol))

/** Fakty o piętrach budynku [symbol] z kopii planu w [plans], bez pobierania; `null`, gdy kopii nie ma. */
internal suspend fun storedFloorFacts(plans: FloorPlans, symbol: String): FloorFacts? {
    val floors = plans.floors(symbol)?.floors.orEmpty()
    if (floors.isEmpty()) return null
    val rooms = plans.roomFacts(symbol)
    return MapTrace.section(name = MapTrace.CARD_FLOORS_SECTION) { floorFactsOf(floors, rooms) }
}

/** Plany pięter budynku bez planu: nic nie pobiera i nic nie ma. */
internal object NoFloorPlans : FloorPlans {
    override suspend fun download(symbol: String): Boolean = false

    override suspend fun floors(symbol: String): FloorList? = null

    override suspend fun rooms(symbol: String, floor: String): RoomList? = null
}

internal fun initialCard(
    symbol: String,
    repository: BuildingCatalogRepository,
    entrances: ServerEntrances,
): CardEntrances? {
    val group = repository.current()?.run { sharedGroup(symbol).map(Building::symbol) }.orEmpty()
    val cards =
        if (group.size > 1) {
            group.mapNotNull { item -> entrances.knownCard(item)?.let { card -> item to card } }.toMap()
        } else {
            emptyMap()
        }
    return when {
        group.size <= 1 -> entrances.knownCard(symbol)
        cards.isEmpty() -> null
        else -> mergeCardEntrances(symbols = group, cards = cards)
    }
}

internal fun mergeCardEntrances(symbols: List<String>, cards: Map<String, CardEntrances>): CardEntrances {
    val ordered = symbols.mapNotNull(cards::get)
    return CardEntrances(
        entrances = distinctEntrancesById(ordered.flatMap(CardEntrances::entrances)),
        evacuationExits = ordered.flatMap(CardEntrances::evacuationExits).distinctBy(EvacuationExit::id),
    )
}
