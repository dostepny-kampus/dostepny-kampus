/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.currentLayoutFit
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.core.model.room.FoundRoom
import io.github.dostepnykampus.feature.map.area.rememberMapAreas
import io.github.dostepnykampus.feature.map.barrier.ShownBarriers
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.ShownPlan
import io.github.dostepnykampus.feature.map.entrance.EntranceActions
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import io.github.dostepnykampus.feature.map.plan.mapPanel
import io.github.dostepnykampus.feature.map.plan.showsSign
import io.github.dostepnykampus.feature.map.room.OpenRoom
import io.github.dostepnykampus.feature.map.room.RoomCardLayer
import io.github.dostepnykampus.feature.map.room.RoomSheetSources
import io.github.dostepnykampus.feature.map.search.SearchFocus
import io.github.dostepnykampus.feature.map.search.closingSearchFirst
import io.github.dostepnykampus.feature.map.search.releasesSearchOnTouch
import io.github.dostepnykampus.feature.map.search.rememberSearchFocus

private const val TOP_STATE = "top"
private const val MAP_STATE = "map"

/**
 * Ekran V1 „Mapa kampusu”: nagłówek z przejściem między mapą a listą i polem symbolu, bez sieci linia „Bez
 * internetu”, a pod nimi lista albo mapa z konturami z pliku, przyciskami mapy i podpisem OSM. Widok kamery jest stanem
 * zapisywanym; pod arkuszem V2 budynek z [focus] stoi nad arkuszem w punkcie podpisu. Jeden trafiony budynek otwiera
 * V2, kilka czeka na wybór w arkuszu „Który budynek?”. Przyciski mapy są bez arkusza V2 i klawiatury, każdy z polem 48
 * dp i nazwą dla TalkBack. Podpis OpenStreetMap jest odnośnikiem. Na ciemnym tle elementy pływające mają obwódkę.
 *
 * Wymagania: US1, US1.1, NFR-19, US9.1, NFR-53, NFR-37, NFR-17, NFR-18, US2, US2.9, US3.3, US2.8
 *
 * @param onBuildingClick symbol budynku, gdy dotknięcie z tolerancją 24 dp trafiło jeden kontur albo
 *   kontur wspólny bez planów, albo budynku wybranego w arkuszu „Który budynek?”, gdy trafiło dwa
 *   kontury lub kontur wspólny z planami
 * @param modifier wymiary ekranu nadane przez aplikację
 * @param focus zaznaczenie z trasy. Budynek dostaje obrys, np. po „Wstecz” z V2; sam obrys nie rusza kamery.
 * Budynek z poleceniem „Pokaż budynek na mapie”: kamera staje na nim raz na polecenie,
 *   a dalsze przesuwanie mapy zostaje przy osobie; każde nowe polecenie, także dla tego samego budynku,
 *   znów przesuwa kamerę. Wejście dostaje pinezkę z podpisem, a kamera staje na nim, np. po „Pokaż wejście na
 *   mapie”; TalkBack czyta jego nazwę i budynek ekranu
 * @param contentPadding część ekranu zasłonięta z zewnątrz przez arkusz V2. Podpis OSM stoi nad nią,
 *   a mapa dalej wypełnia cały ekran. Pod arkuszem nie ma przycisków mapy, bo wymagania V2 ich nie mają;
 *   wracają po „Wstecz”. Budynek z [focus] staje w środku części nad arkuszem, a po zamknięciu arkusza mapa
 *   stoi na ekranie w widoku z chwili zamknięcia
 * @param onEmptyMapClick dotknięcie mapy, które nie trafiło żadnego konturu ani miejsca obok; aplikacja zamyka nim
 *   małą kartę V2
 * @param onListBuildingClick symbol budynku dotkniętego na liście „Lista budynków”; aplikacja wybiera nim tryb
 *   karty V2 dla wejścia z listy
 * @param mapView widok mapy; testy ekranu podają widok bez natywnej biblioteki
 * @param motion zapis ruchów mapy do budynku nad kartą V2, z których karta bierze czas; `null` bez zapisu
 * @param entranceActions „Zgłoś barierę przy wejściu” z arkusza wejścia
 * @param onCardReturn powrót z arkusza znaku do karty budynku o podanym symbolu, którą arkusz zastąpił
 * @param viewModel stan ekranu i zapis ostatniego widoku; w aplikacji z grafu Hilt, w testach z podróbkami źródeł
 */
@Composable
fun CampusMapScreen(
    onBuildingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    focus: MapFocus? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onEmptyMapClick: () -> Unit = {},
    onListBuildingClick: (String) -> Unit = onBuildingClick,
    mapView: CampusMapView = MapLibreMapView,
    motion: MapMotion? = null,
    entranceActions: EntranceActions = EntranceActions(),
    onCardReturn: (String) -> Unit = onBuildingClick,
    viewModel: CampusMapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CampusMapScreen(
        state = state,
        onListChange = viewModel::chooseList,
        onSearch = viewModel::search,
        onBuildingClick = onBuildingClick,
        modifier = modifier,
        focus = focus,
        contentPadding = contentPadding,
        onEmptyMapClick = onEmptyMapClick,
        onListBuildingClick = onListBuildingClick,
        entranceActions = entranceActions,
        mapView = mapView,
        motion = motion,
        onCardReturn = onCardReturn,
    )
}

/**
 * Ekran V1 ze stanem [state] z zewnątrz, bez ViewModel; parametry jak w [CampusMapScreen] z ViewModel.
 *
 * Góra V1 i mapa znikają pod arkuszem V2 albo przy liście; ich stan, np. przewinięcie listy i widok kamery, czeka
 * na powrót. Pod arkuszem V2 nagłówka nie ma, jak w hi-fi V2: mapa sięga wtedy pod pasek stanu. Budynek z listy
 * też otwiera V2 jako arkusz na mapie. Po zamknięciu arkusza mapa stoi na ekranie w widoku z chwili zamknięcia.
 * Przy otwartej klawiaturze mapa jest za niska na przyciski, więc znikają do jej zamknięcia; dotknięcie mapy
 * zamyka klawiaturę i wyniki pola „Szukaj” bez wyboru obiektu pod palcem, a tekst w polu zostaje.
 *
 * Wymagania: US9.1, NFR-10, NFR-19, NFR-20, US2, US1.1, US2.9, US3.3, US2.8
 *
 * @param state katalog, gotowa geometria mapy, internet (bez niego pod polem symbolu stoi linia „Bez internetu”)
 *  i ostatni widok; bez wyboru mapa, a przy skali czcionki co najmniej 1,5
 *   „Lista budynków”
 * @param onListChange wybór widoku: prawda dla listy, fałsz dla mapy
 * @param onSearch zapytanie z pola symbolu do policzenia w modelu widoku; wynik wraca w [CampusMapUiState.search]
 * @param onBuildingClick budynek dotknięty na mapie, wybrany w arkuszu albo na liście
 * @param modifier wymiary ekranu nadane przez aplikację
 * @param focus zaznaczenie z trasy: budynek z obrysem, także z poleceniem „Pokaż”, albo wejście
 *   z pinezką; budynek ze znakiem planu otwiera arkusz tego znaku z pinezką, gdy [plan] go pokazuje
 * @param contentPadding część ekranu zasłonięta przez arkusz V2
 * @param onEmptyMapClick dotknięcie mapy poza konturami
 * @param onListBuildingClick budynek dotknięty na liście
 * @param entranceActions czynności arkusza wejścia
 * @param mapView widok mapy
 * @param motion zapis ruchów mapy do budynku nad kartą V2
 * @param plan plan piętra budynku przy środku mapy; `null`, gdy planu nie widać
 * @param onCamera widok mapy po geście osoby i widok, do którego zmierza ruch kamery wykonany przez aplikację
 * @param onFloorChoose piętro wybrane w kolumnie pięter: symbol budynku i identyfikator piętra
 * @param onMapHide mapa zeszła z ekranu, np. pod listę budynków; jej plan piętra przestaje obowiązywać
 * @param onPlanSelect budynek karty albo arkusza nad mapą, który trzyma plan; `null`, gdy plan wybiera środek mapy
 * @param onCardReturn powrót z arkusza znaku do karty budynku, którą arkusz zastąpił
 * @param sheetCover zasłonięty dół okna w px w bieżącej klatce, za którym przyciski mapy i podpis OSM idą razem
 *   z krawędzią arkusza V2 w ruchu; czytany tylko w fazie układu; `null` stawia je nad [contentPadding]
 * @param onRoomClick sala wybrana w wynikach pola szukaj
 * @param room karta sali i jej zamknięcie; `null` bez karty
 * @param content karta z boku mapy, np. V2 w szerokim oknie, przy prawej krawędzi pod nagłówkiem, w miejscu arkusza
 *   z boku; arkusz znaku otwarty na mapie stoi w jej miejscu; `null` bez karty z boku
 */
@Composable
fun CampusMapScreen(
    state: CampusMapUiState,
    onListChange: (Boolean) -> Unit,
    onSearch: (String) -> Unit,
    onBuildingClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    focus: MapFocus? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onEmptyMapClick: () -> Unit = {},
    onListBuildingClick: (String) -> Unit = onBuildingClick,
    entranceActions: EntranceActions = EntranceActions(),
    mapView: CampusMapView = MapLibreMapView,
    motion: MapMotion? = null,
    plan: ShownPlan? = null,
    onCamera: (MapCamera) -> Unit = {},
    onFloorChoose: (String, String) -> Unit = { _, _ -> },
    onMapHide: () -> Unit = {},
    onPlanSelect: (String?) -> Unit = {},
    onCardReturn: (String) -> Unit = onBuildingClick,
    sheetCover: (() -> Int)? = null,
    onRoomClick: (FoundRoom) -> Unit = {},
    room: OpenRoom? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val sheet =
        screenSheet(focus = focus, padding = contentPadding, onCardClose = onEmptyMapClick, onCardReturn = onCardReturn)
            .withPanel(focus = focus, catalog = state.catalog, opened = room to plan, onSelect = onPlanSelect)
    val isCovered = isMapCovered(sheet = sheet.layout.padding, isRoomOpen = room != null, isSideCard = content != null)
    val states = rememberSaveableStateHolder()
    val areas = rememberMapAreas(state.mapData, sheet.layout.focus)
    val barExit = rememberTopBarExit(isCovered = isCovered, motion = motion)
    var barHeight by remember { mutableIntStateOf(0) }
    var headerHeight by remember { mutableIntStateOf(0) }
    val search = rememberSearchFocus()
    var isAreaInHeader by remember { mutableStateOf(false) }
    sheet.RoomLayout(room, state.roomSheets(onBuildingClick, entranceActions), modifier) { isLarge ->
        val isList = if (room == null) state.isListSaved ?: isLarge else false
        val placed = sheet.placed(placement = signPlacement(), focus = focus).linked(isAreaInHeader && !isList)
        val hidden = MapHidden(isRoomFull = isLarge, isUnderList = isList && !isCovered)
        states.SaveableStateProvider(MAP_STATE) {
            MapArea(state = state, sheet = placed, search = search, hidden = hidden) { shown ->
                CampusMap(
                    ui = state,
                    barriers = shown,
                    areas = areas,
                    top = mapTop(isCovered = isCovered, bar = barHeight),
                    cameraTop = mapTop(isCovered = isCovered, bar = headerHeight) ?: 0.dp,
                    sheet = placed.copy(cover = sheetCover),
                    mapView = remember(mapView, search) { mapView.closingSearchFirst(search) },
                    motion = motion,
                    plan = PlanLink(shown = plan, onView = onCamera, onFloor = onFloorChoose, onHide = onMapHide),
                    actions =
                        MapActions(
                            onBuildingClick = onBuildingClick,
                            onEmptyMap = onEmptyMapClick,
                            onRoomClick = onRoomClick,
                            entrance = entranceActions,
                        ),
                    room = room,
                    hidden = hidden,
                    modifier = Modifier.fillMaxSize().background(DostepnyKampusTheme.mapColors.lad),
                    content = content,
                )
            }
        }
        if (barExit.isBarShown(isCovered = isCovered, isList = isList, isUnderFullSheet = placed.isFullOverMap)) {
            states.SaveableStateProvider(TOP_STATE) {
                CampusSearch(
                    ui = state,
                    onSearch = onSearch,
                    isList = isList,
                    areas = areas.order,
                    onListChange = onListChange,
                    onBuildingClick = if (isList) onListBuildingClick else onBuildingClick,
                    onRoomClick = onRoomClick,
                    onBarHeight = { headerHeight = it },
                    searchFocus = search,
                    area = areas.headerArea(link = placed.link, isShown = !isList) { isAreaInHeader = it },
                    modifier = Modifier.searchBarArea(isList = isList, barExit = barExit) { barHeight = it },
                )
            }
        }
        placed.FullSignSheet(ui = state, plan = plan, actions = entranceActions, onBuildingClick = onBuildingClick)
    }
}

@Composable
private fun ScreenSheet.withPanel(
    focus: MapFocus?,
    catalog: BuildingCatalog?,
    opened: Pair<OpenRoom?, ShownPlan?>,
    onSelect: (String?) -> Unit,
): ScreenSheet {
    val (room, plan) = opened
    val isBelowMap = !currentLayoutFit().isLargeText
    val entrance = signs.entranceId
    val marked = (focus as? MapFocus.Entrance)?.takeIf { it.id == entrance }
    val entered = catalog?.run { entrances.firstOrNull { it.id == entrance } }
    val sign = signs.planSignId?.let { plan?.building }
    val building = marked?.buildingSymbol ?: entered?.buildingSymbol ?: sign
    val roomCover = signs.roomHeight.takeIf { room != null && isBelowMap } ?: 0
    val roomWay = signs.roomWay?.takeIf { (id) -> isBelowMap && id == room?.run { card.found.room.id } }?.second ?: 0
    val cover = signs.markedCover(layout.focus).takeIf { it > 0 } ?: signs.planCover().takeIf { isBelowMap } ?: 0
    val panel =
        mapPanel(
            focus = focus,
            sheetBuilding = building,
            sheetCover = cover,
            roomCover = roomCover,
            roomWayCover = roomWay,
        )
    SideEffect { onSelect(panel.building) }
    signs.FollowPlan(focus = focus, plan = plan)
    return copy(panel = panel)
}

@Composable
private fun SignSheetState.FollowPlan(focus: MapFocus?, plan: ShownPlan?) {
    val gone = planSignId?.takeUnless { plan.showsSign(it) }
    SideEffect { if (gone != null) close() }
    val marked = (focus as? MapFocus.Building)?.takeIf { it.sign != null }
    var isOpened by rememberSaveable(marked) { mutableStateOf(false) }
    val isOnPlan = plan?.building == marked?.symbol && plan?.floor == marked?.floor
    val sign = marked?.sign?.takeIf { isOnPlan && plan.showsSign(it) }
    SideEffect {
        if (marked != null && sign != null && !isOpened) {
            open(sign = TouchSign.PLAN, id = sign, from = marked.symbol)
            isOpened = true
        }
    }
}

private fun CampusMapUiState.roomSheets(onBuilding: (String) -> Unit, actions: EntranceActions): RoomSheetSources =
    RoomSheetSources(onBuilding, ShownBarriers(barriers), actions)

@Composable
private fun ScreenSheet.RoomLayout(
    room: OpenRoom?,
    roomSheets: RoomSheetSources,
    modifier: Modifier = Modifier,
    content: @Composable (isLarge: Boolean) -> Unit,
) {
    val isLarge = currentLayoutFit().isLargeText
    val found = room?.run { card.found }
    var isPlanShown by rememberSaveable(found?.building, found?.run { this.room.id }) { mutableStateOf(false) }
    BackHandler(enabled = room != null) {
        if (isLarge && isPlanShown) isPlanShown = false else room?.run { onClose() }
    }
    DisposableEffect(found, signs) {
        if (found != null) signs.close()
        onDispose {}
    }
    if (room != null && isLarge && !isPlanShown) {
        RoomCardLayer(room, roomSheets, modifier) { isPlanShown = true }
    } else {
        Box(modifier.fillMaxSize()) { content(isLarge) }
    }
}

@Composable
private fun MapArea(
    state: CampusMapUiState,
    sheet: ScreenSheet,
    search: SearchFocus,
    hidden: MapHidden,
    content: @Composable (ShownBarriers) -> Unit,
) {
    val shown = ShownBarriers(state.barriers.takeUnless { sheet.isCardOpen }.orEmpty(), state.barrierPaths.keys)
    val modifier =
        Modifier
            .fillMaxSize()
            .releasesSearchOnTouch(search)
            .alpha(if (hidden.isUnderList) 0f else 1f)
    Box(modifier) { content(shown) }
}

/**
 * Plan piętra [shown] przy mapie: [onView] dostaje widok kamery, [onFloor] piętro z kolumny, a [onHide] zejście
 * mapy z ekranu albo pod listę budynków ([isHidden]).
 */
internal data class PlanLink(
    val shown: ShownPlan?,
    val onView: (MapCamera) -> Unit,
    val onFloor: (String, String) -> Unit,
    val onHide: () -> Unit,
    val isHidden: Boolean = false,
)

