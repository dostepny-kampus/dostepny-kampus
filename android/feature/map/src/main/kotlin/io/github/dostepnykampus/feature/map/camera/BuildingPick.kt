/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.unit.IntSize
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.FreeMap
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.byControl
import io.github.dostepnykampus.core.map.camera.cameraTransition
import io.github.dostepnykampus.core.map.camera.placed
import io.github.dostepnykampus.core.map.camera.within
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.core.model.GeoPoint

/**
 * Model kamery dla wyboru budynku: zdarzenia wyboru wchodzą tu, ruch mapy nad kartą wychodzi w [move]. Pierwszy
 * wybór na mapie, która powstała już pod kartą (wybór z listy budynków, [isUnderCard]), staje bez ruchu kamery
 * ([placed]). Budynek wybrany dotknięciem konturu rusza mapę według [tapTransition], pozostałe wybory
 * (wyszukiwanie) według [cameraTransition]. Do pomiaru mapy i konturu wybór czeka ([PickState.Waiting]). Widok
 * osoby po geście nad kartą zastępuje ruch wyboru do zmiany budynku. Nie jest stanem kompozycji.
 *
 * Wymagania: US2.8, NFR-19, NFR-53, NFR-56
 */
internal class BuildingPick(isUnderCard: Boolean) {
    /** Stan wyboru budynku w tej chwili. */
    var state: PickState = PickState.None
        private set

    /** Numer wyliczenia ruchu nad kartą; rośnie przy każdym nowym ruchu, także równym poprzedniemu. */
    var round: Int = 0
        private set

    private var isPlacing = isUnderCard
    private var isHiddenBefore = false
    private var isJustShown = false
    private var tapped: String? = null
    private var selected: String? = null
    private var moved: Pair<String, MapCamera>? = null
    private var window: IntSize? = null

    /** Ruch mapy nad kartą: przelot do widoku osoby po geście, a bez niego ruch gotowego wyboru; inaczej `null`. */
    val move: CameraTransition?
        get() {
            val ready = state as? PickState.Ready
            return moved?.run { second.byControl() } ?: ready?.move
        }

    /** Budynek [symbol] wybrany dotknięciem konturu albo w arkuszu „Który budynek?”. */
    fun tap(symbol: String) {
        tapped = symbol
    }

    /**
     * Zaznaczony budynek [building]. Zamknięcie karty (zaznaczenie znika) zapomina dotknięcie, więc następny wybór
     * z wyszukiwania rusza mapę zwykle; dotknięcie przy zamkniętej karcie czeka na swój budynek.
     */
    fun follow(building: String?) {
        if (building == null && selected != null) tapped = null
        selected = building
    }

    /**
     * Mapa niewidoczna ([isHidden], np. pod listą budynków) w tej klatce. Wybór w klatce, w której mapa się
     * pokazuje (wybór z listy), staje bez ruchu, jak na mapie powstałej pod kartą; późniejszy rusza się zwykle.
     */
    fun hidden(isHidden: Boolean) {
        isJustShown = isHiddenBefore && !isHidden
        isHiddenBefore = isHidden
    }

    /**
     * Wybór budynku [building] w kadrze [view] (`null` przed pomiarem mapy albo bez konturu): ruch liczy się raz,
     * przy pierwszym kadrze po wyborze, po zniknięciu kadru albo w mapie o nowym rozmiarze [PickView.window].
     * Wyszukiwanie przy otwartej karcie trzyma powiększenie ([keepsZoom]); dotknięcie liczy się od mapy widzianej
     * jak [sight], zob. [tapTransition].
     */
    fun pick(building: String?, view: PickView?, keepsZoom: Boolean, sight: TapSight): PickState {
        val current = state
        if (moved?.first != building) moved = null
        state =
            when {
                building == null -> PickState.None
                view == null -> PickState.Waiting(building)
                current is PickState.Ready && current.building == building && view.window == window -> current
                else -> PickState.Ready(building, view.transition(building, keepsZoom = keepsZoom, sight = sight))
            }
        window = view?.window
        return state
    }

    /** Widok osoby [camera] po geście albo przycisku mapy nad kartą wybranego budynku. */
    fun keep(camera: MapCamera) {
        moved = selected?.let { it to camera }
    }

    private fun PickView.transition(building: String, keepsZoom: Boolean, sight: TapSight): CameraTransition {
        val move = if (building == tapped) tapped(sight) else searched(keepsZoom)
        val bounded = move.within(limits, free = free)
        val taken = if (isPlacing || isJustShown) bounded.placed(animationScale = scale) else bounded
        isPlacing = false
        round += 1
        return taken
    }

    private fun saved(): List<Any> {
        val (building, camera) = moved ?: return emptyList()
        return listOf(building, camera.center.longitude, camera.center.latitude, camera.zoom)
    }

    private fun restore(saved: List<Any>) {
        if (saved.size != SAVED_SIZE) return
        val center = GeoPoint(longitude = saved[1] as Double, latitude = saved[2] as Double)
        moved = saved[0] as String to MapCamera(center = center, zoom = saved[SAVED_SIZE - 1] as Double)
    }

    private fun PickView.tapped(sight: TapSight) =
        tapTransition(from = from, outline = outline, free = free, sight = sight, animationScale = scale)

    private fun PickView.searched(keepsZoom: Boolean) =
        cameraTransition(from = from, outline = outline, free = free, animationScale = scale, keepsZoom = keepsZoom)

    internal companion object {
        private const val SAVED_SIZE = 4

        /**
         * Zapis widoku osoby po geście nad kartą, który wraca po obrocie ekranu; nowy model zaczyna jak mapa
         * powstała pod kartą, gdy [isUnderCard].
         */
        fun saver(isUnderCard: Boolean): Saver<BuildingPick, Any> =
            listSaver(save = { it.saved() }, restore = { BuildingPick(isUnderCard).apply { restore(it) } })
    }
}

/**
 * Stan wyboru budynku w modelu kamery.
 *
 * Wymagania: US2.8, NFR-56
 */
internal sealed interface PickState {
    /** Żaden budynek nie jest wybrany. */
    data object None : PickState

    /** Budynek [building] wybrany; ruch czeka na pomiar mapy i kontur. */
    data class Waiting(val building: String) : PickState

    /** Budynek [building] wybrany, ruch [move] policzony raz dla tego wyboru. */
    data class Ready(val building: String, val move: CameraTransition) : PickState
}

/**
 * Kadr ruchu do wybranego budynku.
 *
 * @property from widok, od którego zaczyna się ruch
 * @property outline kontur wybranego budynku
 * @property free wolna część mapy nad kartą
 * @property limits granice kamery; `null` przed pomiarem mapy
 * @property scale skala animacji w ustawieniach systemu
 * @property window rozmiar całej mapy w pikselach
 */
internal data class PickView(
    val from: MapCamera,
    val outline: CampusBounds,
    val free: FreeMap,
    val limits: MapLimits?,
    val scale: Float,
    val window: IntSize = IntSize.Zero,
)

/** Kadr ruchu z [from] do [outline] w [free]; `null` bez konturu, widoku początkowego albo zmierzonej mapy. */
internal fun pickView(
    from: MapCamera?,
    outline: CampusBounds?,
    free: FreeMap,
    limits: MapLimits?,
    scale: Float,
): PickView? =
    if (outline == null || from == null || !free.isMeasured) {
        null
    } else {
        PickView(from = from, outline = outline, free = free, limits = limits, scale = scale)
    }
