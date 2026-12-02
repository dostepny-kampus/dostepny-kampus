/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.scene

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.core.designsystem.Odstepy
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.camera.BuildingPick
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.CameraView
import io.github.dostepnykampus.feature.map.camera.CoveredEdges
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.MapFrame
import io.github.dostepnykampus.feature.map.camera.MapInset
import io.github.dostepnykampus.feature.map.camera.MapLimits
import io.github.dostepnykampus.feature.map.camera.PickState
import io.github.dostepnykampus.feature.map.camera.START_ZOOM
import io.github.dostepnykampus.feature.map.camera.TapSight
import io.github.dostepnykampus.feature.map.camera.besideStart
import io.github.dostepnykampus.feature.map.camera.byControl
import io.github.dostepnykampus.feature.map.camera.choice.CameraIntent
import io.github.dostepnykampus.feature.map.camera.choice.PlanTouchMove
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.camera.choice.rememberPrevious
import io.github.dostepnykampus.feature.map.camera.choice.rememberSeen
import io.github.dostepnykampus.feature.map.camera.choice.rememberShownCamera
import io.github.dostepnykampus.feature.map.camera.choice.uncoveredMove
import io.github.dostepnykampus.feature.map.camera.frameOf
import io.github.dostepnykampus.feature.map.camera.landed
import io.github.dostepnykampus.feature.map.camera.pickLine
import io.github.dostepnykampus.feature.map.camera.pickView
import io.github.dostepnykampus.feature.map.camera.rememberAction
import io.github.dostepnykampus.feature.map.camera.rememberCameraView
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import timber.log.Timber

private const val CONTROLS_COLUMNS = 3
private const val FIT_MARGIN_DP = 24.0
private val ControlsMinFreeMap = 300.dp

private val ChoiceSaver = listSaver<List<String>, String>(save = { it }, restore = { it })

/**
 * Stan sceny mapy V1: co mapa pokazuje i jak odpowiada na gesty. Układ ekranu tylko go czyta i przekazuje gesty.
 *
 * Wymagania: BR-G5, NFR-39
 *
 * @property scene dane katalogu z zaznaczeniem; `null`, dopóki nie ma danych mapy
 * @property shown ruch kamery do pokazania z zasłoniętym dołem mapy; `null` bez danych
 * @property frame geometria mapy z jednego pomiaru: granice kamery i obszar podkładu
 * @property cover czy arkusz V2 zasłania dół mapy i czy nad nim mieszczą się przyciski mapy
 * @property taps wybór budynku dotykiem i arkusz „Który budynek?”
 * @param onCamera zapis widoku kamery po ruchu osoby i po wyborze terenu, zob. [cameraKeeper]
 */
internal class MapSceneState(
    val scene: MapScene?,
    val shown: SceneCamera?,
    val frame: MapFrame,
    val cover: MapCover,
    val taps: MapPicking,
    private val onCamera: CameraKeeper,
) {
    /**
     * Widok, w którym stoi mapa, także po geście osoby; czyta go tylko to, co od widoku zależy, bo jego zmiana
     * nie przebudowuje ekranu.
     */
    val latest: State<MapCamera?> get() = onCamera.latest

    /** Granice kamery dla terenu i rozmiaru mapy z [frame]; `null` bez terenu. */
    val limits: MapLimits? get() = frame.limits

    /** Ruch kamery do pokazania, zob. [SceneCamera.move]; `null` bez danych. */
    val move: CameraTransition? get() = shown?.move

    /** Widok do pokazania, cel [move]. */
    val camera: MapCamera? get() = move?.camera

    /** Zasłonięte krawędzie mapy, zob. [SceneCamera.inset]. */
    val inset: MapInset get() = shown?.inset ?: MapInset()

    /** Arkusz V2 zasłania dół mapy. */
    val isCovered: Boolean get() = cover != MapCover.NONE

    /** Mapa ma miejsce na przyciski powiększania i przesuwania. Wymagania: NFR-53 */
    val hasControls: Boolean get() = cover != MapCover.SHEET_WITHOUT_CONTROLS

    /**
     * Punkt na środku części odkrytej przy obecnych krawędziach i obrazie mapy z [latest], np. dla przycisków
     * mapy; `null`, gdy mapa jeszcze nic nie pokazała. Wymagania: NFR-51, NFR-53, NFR-56
     */
    fun focus(): MapCamera? = onCamera.focus()

    /** Zapisuje zmierzoną szerokość kolumny pięter [width] w pikselach. Wymagania: US16.1, NFR-20 */
    fun measureFloorColumn(width: Int) {
        onCamera.floorColumn.intValue = width
    }

    /** Zapisuje widok [idle] po geście osoby, bez przebudowy ekranu. */
    fun keep(idle: MapCamera) {
        onCamera.keep(idle)
    }

    /**
     * Pokazuje teren wybrany z listy: wszystkie jego budynki [buildings] w powiększeniu najwyżej startowym, przy
     * którym symbole budynków są czytelne. [area] to prostokąt nowego terenu; bez niego granice zostają dotychczasowe.
     *
     * Wymagania: US1.7, BR-G5
     */
    fun land(buildings: CampusBounds, area: CampusBounds? = null) {
        shown?.let { scene ->
            val view =
                landed(outline = buildings, free = scene.landing, maxZoom = START_ZOOM, limits = limits, area = area)
            onCamera.land(view)
        }
    }

    /** Przesuwa kamerę przyciskiem na [next], w granicach terenu, także nad arkuszem V2. Wymagania: NFR-53, BR-G5 */
    fun move(next: MapCamera) {
        limits?.run { onCamera.move(clamp(next)) }
    }
}

/**
 * Stan sceny mapy z danych [layers], katalogu [catalog], zaznaczenia [focus] z trasy i nazwy terenu [area] dla
 * wolnej części mapy [size], zasłoniętej od dołu arkuszem V2 na [cover] albo innym na [sheet] pikseli, a z prawej
 * arkuszem z boku na [end] pikseli i z góry paskiem na [top] (`null`: kamera czeka na pomiar). Budynek karty V2
 * od dołu albo z boku ([isUnderCard]) staje w wolnej części, nad V2 także nad napisem wysokim na [notice]. Widok
 * i lista do wyboru wracają po obrocie; zamknięcie arkusza zostawia obraz mapy, a wybór na mapie ukrytej przed
 * chwilą ([isHidden]) staje. Ostatni podany mapie widok trzyma [last], wspólny z kamerą sali.
 *
 * Wymagania: US1.7, US1.8, US3.3, NFR-19, NFR-22, NFR-51, NFR-56
 */
@Composable
internal fun rememberMapSceneState(
    layers: CampusMapData?,
    catalog: BuildingCatalog?,
    focus: MapFocus?,
    area: String?,
    cover: Dp,
    size: IntSize,
    top: Dp? = 0.dp,
    end: Int = 0,
    notice: Dp = 0.dp,
    sheet: Int = 0,
    roomCamera: MapCamera? = null,
    signCamera: MapCamera? = null,
    planTouch: PlanTouchMove = PlanTouchMove.NONE,
    heldInset: MapInset? = null,
    isHidden: Boolean = false,
    isUnderCard: Boolean = cover > 0.dp,
    last: ShownCamera = rememberShownCamera(),
): MapSceneState {
    val scene = rememberMapScene(layers = layers, catalog = catalog, focus = focus, area = area)
    val selection = scene?.selection
    val view = rememberCameraView(focus = focus, layers = layers, roomCamera = roomCamera, signCamera = signCamera)
    val choices = rememberSaveable(stateSaver = ChoiceSaver) { mutableStateOf(emptyList<String>()) }
    val isCovered = isUnderCard
    val density = LocalDensity.current
    val floorColumn = remember { mutableIntStateOf(0) }
    val (isCoveredBefore, topBefore) = rememberPrevious(isCovered to (top ?: 0.dp))
    val topInset = with(density) { (top ?: 0.dp).toPx() }.toDouble()
    val side = SheetInset(end = end.toDouble(), sign = sheet)
    val next = cameraInset(held = heldInset, isAbove = false, top = topInset, bottom = 0.0, side = side)
    val (seen, closed) = last.rememberSeen(isCovered = isCovered, next = next, sheet = sheet, view = view)
    val beside = MapWithColumn(catalog = catalog, layers = layers, size = size, column = floorColumn.intValue)
    val shown = seen?.let { density.besideFloorColumn(camera = it, symbol = view.shown, map = beside) }
    val bounds = selection?.bounds
    val whole = IntSize(width = size.width + end, height = size.height)
    val frame =
        remember(bounds, whole, density, topInset) { density.frameOf(bounds = bounds, size = whole, top = topInset) }
    val limits = frame.limits
    val entrance = selection?.entrance?.location
    val uncovered = uncoveredView(shown = shown, entrance = entrance, start = layers?.start, limits = limits)
    val reserve = rememberNoticeReserve(building = selection?.building, notice = notice)
    val bottomInset = with(density) { (cover + reserve).toPx() }.toDouble()
    val free = density.freeMap(size, cover)
    val fit = free.copy(heightDp = free.heightDp - reserve.value)
    val sideDp = with(density) { end.toDp() }.value.toDouble()
    val card = CoveredEdges(bottomDp = (cover + reserve).value.toDouble(), endDp = sideDp)
    val outline = layers?.run { outlinesBySymbol[selection?.building] }.takeIf { isCovered }
    val scale = rememberAnimatorScale()
    val picks = rememberSaveable(saver = BuildingPick.saver(isUnderCard = isCovered)) { BuildingPick(isCovered) }
    SideEffect { picks.follow(selection?.building) }
    val sight = tapSight(wasCovered = isCoveredBefore, bar = topBefore, card = card, free = fit)
    val shot = pickView(from = last.startOr(uncovered), outline = outline, free = fit, limits = limits, scale = scale)
    picks.hidden(isHidden)
    val picked = picks.pick(building = selection?.building, view = shot, keepsZoom = isCoveredBefore, sight = sight)
    val pick = (picked as? PickState.Ready)?.move
    LogPick(pick) {
        pickLine(building = selection?.building, area = area, limits = limits, free = fit, move = it)
    }
    val goal = ViewGoal(target = uncovered, closed = closed, free = fit, scale = scale)
    val choice = last.choice(overCard = picks.move?.takeIf { isCovered }, goal = goal, view = view, touch = planTouch)
    val move = rememberAction(choice?.second)?.takeIf { top != null }
    val isAbove = choice?.first == CameraIntent.BUILDING_OVER_CARD
    val inset = cameraInset(held = heldInset, isAbove = isAbove, top = topInset, bottom = bottomInset, side = side)
    SideEffect { last.keep(shown = move?.camera, inset = inset) }
    return MapSceneState(
        scene = scene,
        shown = move?.let { SceneCamera(move = it, inset = inset, landing = fit) },
        frame = frame,
        cover = mapCover(isCovered = cover > 0.dp, hasControls = free.hasRoomForControls),
        taps = MapPicking(choices, picks::tap) { singleTouchedBuilding(it, scene?.data, catalog?.detailed.orEmpty()) },
        onCamera = keeperOf(isCovered = isCovered, view = view, picks = picks, last = last, column = floorColumn),
    )
}

private fun keeperOf(
    isCovered: Boolean,
    view: CameraView,
    picks: BuildingPick,
    last: ShownCamera,
    column: MutableIntState,
): CameraKeeper =
    cameraKeeper(
        isCovered = isCovered,
        onMap = { idle ->
            view.keep(idle)
            last.rest(idle)
        },
        onCard = picks::keep,
        onLand = view.land,
        onMove = view.move,
    ).copy(latest = last.view, floorColumn = column, focus = { last.focus })

/**
 * Ruch mapy V1 do pokazania.
 *
 * @property move ruch kamery do widoku: nad arkuszem V2 do zaznaczonego budynku według [cameraTransition], liczony raz
 *   na wybór, dopóki osoba nie ruszy mapy; po zamknięciu arkusza skok do tego samego obrazu mapy
 *   ([uncoveredMove]); poza tym przelot przycisków ([byControl]) do widoku zapisanego, na zaznaczonym wejściu albo
 *   startowego
 * @property inset zasłonięte krawędzie mapy: dół zasłonięty arkuszem V2, gdy [move] stawia budynek nad arkuszem
 *   V2, a poza tym góra pod paskiem i dół pod arkuszem zaznaczonego wejścia
 * @property landing wolna część mapy, w której staje widok po wyborze terenu
 */
internal data class SceneCamera(val move: CameraTransition, val inset: MapInset, val landing: FreeMap)

/** Pasy mapy zasłonięte arkuszami, w pikselach: [end] arkuszem z boku, [sign] arkuszem znaku od dołu. */
private data class SheetInset(val end: Double, val sign: Int)

private fun cameraInset(held: MapInset?, isAbove: Boolean, top: Double, bottom: Double, side: SheetInset): MapInset =
    when {
        held != null -> held.copy(end = side.end)
        isAbove -> MapInset(bottom = bottom, end = side.end)
        else -> MapInset(top = top, bottom = side.sign.toDouble(), end = side.end)
    }

/**
 * Zasłonięcie mapy V1 przez arkusz V2. Nad arkuszem przyciski mapy stoją tylko przy co najmniej 300 dp wolnej mapy.
 *
 * Wymagania: US2.8, NFR-53
 */
internal enum class MapCover { NONE, SHEET, SHEET_WITHOUT_CONTROLS }

/** Zasłonięcie mapy: bez arkusza ([isCovered]) żadne, z arkuszem zależne od miejsca na przyciski [hasControls]. */
internal fun mapCover(isCovered: Boolean, hasControls: Boolean): MapCover =
    when {
        !isCovered -> MapCover.NONE
        hasControls -> MapCover.SHEET
        else -> MapCover.SHEET_WITHOUT_CONTROLS
    }

/**
 * Zapis widoku kamery: [keep] po geście osoby, [move] po przycisku mapy, [land] po wyborze terenu. [latest] to
 * widok, w którym stoi mapa, [focus] ten sam obraz jako punkt na środku części odkrytej przy obecnych krawędziach,
 * a [floorColumn] zmierzona szerokość kolumny pięter w pikselach, od której kamera odsuwa pokazany budynek.
 *
 * Wymagania: US1.7, US2.8
 */
internal data class CameraKeeper(
    val keep: (MapCamera) -> Unit,
    val land: (MapCamera) -> Unit,
    val move: (MapCamera) -> Unit = keep,
    val latest: State<MapCamera?> = mutableStateOf(null),
    val floorColumn: MutableIntState = mutableIntStateOf(0),
    val focus: () -> MapCamera? = { latest.value },
)

/**
 * Zapis widoku kamery. Po ruchu osoby nad arkuszem V2 ([isCovered]) widok trafia do [onCard], więc kamera nie
 * ustawia już budynku na nowo, a każdy widok trafia też do [onMap]. Widok wybranego terenu trafia do [onLand],
 * a widok po przycisku mapy do [onMove] po tych samych zapisach co po geście.
 */
internal fun cameraKeeper(
    isCovered: Boolean,
    onMap: (MapCamera) -> Unit,
    onCard: (MapCamera) -> Unit,
    onLand: (MapCamera) -> Unit = onMap,
    onMove: (MapCamera) -> Unit = onMap,
): CameraKeeper =
    CameraKeeper(
        keep = { idle ->
            if (isCovered) onCard(idle)
            onMap(idle)
        },
        land = onLand,
        move = { next ->
            if (isCovered) onCard(next)
            onMove(next)
        },
    )

/**
 * Wysokość napisu o zmianie terenu [notice] z chwili wyboru budynku [building]. Zostaje do wyboru innego budynku,
 * więc zgaszenie napisu nie zmienia ruchu ani dopełnienia kamery.
 *
 * Wymagania: US1.8, US2.8, NFR-53
 */
@Composable
internal fun rememberNoticeReserve(building: String?, notice: Dp): Dp = remember(building) { notice }

@Composable
private fun LogPick(pick: CameraTransition?, line: (CameraTransition) -> String) {
    val currentLine by rememberUpdatedState(line)
    DisposableEffect(pick) {
        if (pick != null) Timber.d(currentLine(pick))
        onDispose {}
    }
}

private fun tapSight(wasCovered: Boolean, bar: Dp, card: CoveredEdges, free: FreeMap): TapSight {
    val bottom = free.heightDp + card.bottomDp
    return if (wasCovered) {
        TapSight(belowDp = 0.0, topDp = 0.0, bottomDp = bottom)
    } else {
        val seen = CoveredEdges(topDp = bar.value.toDouble())
        TapSight(
            belowDp = card.focusNorthOf(seen),
            topDp = seen.topDp,
            bottomDp = bottom,
            besideDp = card.focusWestOf(seen),
        )
    }
}

/** Skala animacji systemu („Skala długości animacji”); 0 przy „Usuń animacje”. Wymagania: NFR-56 */
@Composable
internal fun rememberAnimatorScale(): Float {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }
}

/**
 * Mapa z kolumną pięter przy lewym brzegu.
 *
 * @property catalog katalog budynków; budynki szczegółowe mają plany pięter
 * @property layers warstwy mapy z konturami budynków
 * @property size rozmiar mapy w pikselach
 * @property column zmierzona szerokość kolumny pięter w pikselach
 */
internal data class MapWithColumn(
    val catalog: BuildingCatalog?,
    val layers: CampusMapData?,
    val size: IntSize,
    val column: Int,
)

/**
 * Widok [camera] po poleceniu „Pokaż budynek na mapie” dla budynku [symbol]: budynek szczegółowy z katalogu
 * [map] stoi obok kolumny pięter, z konturem z warstw [map]. Budynek podstawowy, nieznany albo mapa bez rozmiaru
 * zostawiają [camera].
 *
 * Wymagania: US16.1, US1.3, US1.4, NFR-17
 */
internal fun Density.besideFloorColumn(camera: MapCamera, symbol: String?, map: MapWithColumn): MapCamera {
    val detailed = map.catalog?.detailed.orEmpty()
    val outlines = map.layers?.outlinesBySymbol.orEmpty()
    val outline = outlines[symbol].takeIf { symbol in detailed }
    val widthDp = (map.size.width / density).toDouble()
    val startDp = (map.column / density).toDouble()
    if (outline == null || widthDp <= startDp) return camera
    return camera.besideStart(outline = outline, widthDp = widthDp, startDp = startDp)
}

/** Wolna część mapy o rozmiarze [size] w pikselach nad arkuszem V2 wysokim na [cover]. */
internal fun Density.freeMap(size: IntSize, cover: Dp): FreeMap {
    val width = size.width.toDp()
    val height = size.height.toDp() - cover
    val controls = CeleDotyku.minimum * CONTROLS_COLUMNS + Odstepy.s * 2
    val hasControls = cover == 0.dp || height >= ControlsMinFreeMap
    return FreeMap(
        widthDp = width.value.toDouble(),
        heightDp = height.value.toDouble(),
        endDp = if (hasControls) controls.value.toDouble() else 0.0,
        marginDp = FIT_MARGIN_DP,
    )
}
