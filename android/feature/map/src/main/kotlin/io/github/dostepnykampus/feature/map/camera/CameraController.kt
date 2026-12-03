/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.dostepnykampus.core.map.camera.CameraMotion
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.CoveredEdges
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.MapMotion
import io.github.dostepnykampus.core.map.camera.edges
import io.github.dostepnykampus.core.map.camera.endLine
import io.github.dostepnykampus.core.map.camera.isSameView
import io.github.dostepnykampus.core.map.camera.startLine
import io.github.dostepnykampus.core.map.camera.stayLine
import timber.log.Timber

private const val RESUME_MILLIS = 300L

/**
 * Kamera mapy, którą zmienia tylko [CameraController]: MapLibre w aplikacji, udawana mapa w teście.
 *
 * Wymagania: US2.8, NFR-56
 */
internal interface CameraPort {
    /** Bieżący widok kamery: środek całego widoku mapy, bez dopełnienia. */
    val camera: MapCamera

    /** Zdejmuje granice kamery na czas ruchów. */
    fun lift()

    /**
     * Ruch [motion] do widoku [camera] bez dopełnienia w [millis] ms; [CameraMotion.NONE] ustawia widok
     * synchronicznie. [end] dostaje koniec ruchu, także przerwanego; zgłoszenie końca nie mówi, czy kamera doszła
     * do celu.
     */
    fun move(camera: MapCamera, motion: CameraMotion, millis: Long, end: () -> Unit)

    /** Kamera stoi: granice [limits] wracają do mapy (`null` bez granic). */
    fun rest(limits: MapLimits?)

    /** Zasłonięte krawędzie [edges]: granica gestów trzyma w terenie część mapy odkrytą spod nich. */
    fun cover(edges: CoveredEdges)

    /** Wywołuje [block] w następnym obiegu wątku głównego, poza wywołaniem MapLibre. */
    fun post(block: () -> Unit)
}

/**
 * Zdarzenia prawdziwego ruchu kamery dla właściciela stylu mapy: start ruchu i spoczynek kamery, każde z bieżącym
 * powiększeniem.
 *
 * Wymagania: US1.8, NFR-39
 */
internal interface CameraEvents {
    /** Start ruchu [motion] przy powiększeniu [zoom], także pierwszego skoku. */
    fun started(motion: CameraMotion, zoom: Double)

    /** Kamera stoi przy powiększeniu [zoom]: koniec ruchu, także przerwanego, albo nowe granice w spoczynku. */
    fun rested(zoom: Double)
}

/**
 * Ruch kamery mapy widziany przez kartę V2 i pasek górny: spoczynek albo ruch numer [Moving.number] rodzaju
 * [Moving.motion] w [Moving.durationMillis] ms.
 *
 * Wymagania: US2.8, NFR-56
 */
internal sealed interface CameraMoveState {
    /** Kamera stoi. */
    data object Idle : CameraMoveState

    /** Trwa ruch numer [number]; nowy cel daje nowy numer. */
    data class Moving(val number: Int, val motion: CameraMotion, val durationMillis: Long) : CameraMoveState
}

/**
 * Jedyne miejsce, które zmienia kamerę mapy [port]. Ruch przychodzi jako punkt na środku części mapy odkrytej
 * spod krawędzi [MapInset] (px, [pxPerDp] na dp), a mapa dostaje kamerę bez dopełnienia, która ten punkt tam
 * pokazuje; zmiana samych krawędzi nie rusza obrazu. Nowy cel przerywa trwający ruch, granice terenu idą do mapy
 * tylko w spoczynku, a koniec ruchu jest obsługiwany w następnym obiegu wątku, nie w wywołaniu MapLibre. Ruch
 * przerwany nie przez osobę ani nowy cel kończy się raz jeszcze przesunięciem do celu. Start ruchu i spoczynek
 * kamery idą do [motion] i [events].
 *
 * Wymagania: US1.8, US2.8, NFR-51, NFR-56, BR-G5
 */
internal class CameraController(
    private val port: CameraPort,
    private val motion: MapMotion? = null,
    private val events: CameraEvents? = null,
    private val pxPerDp: Float = 1f,
) {
    /** Ruch kamery w tej chwili; zmiana rekomponuje czytających. */
    var state: CameraMoveState by mutableStateOf(CameraMoveState.Idle)
        private set

    private var moves = 0
    private var goal: MapCamera? = null
    private var inset = MapInset()
    private var limits: MapLimits? = null
    private var isResumed = false
    private var isByPerson = false

    /** Punkt na środku części odkrytej przy bieżącej kamerze i ostatnich krawędziach, np. po geście osoby. */
    val focus: MapCamera get() = inset.edges(pxPerDp).focusOf(port.camera)

    /** Ustawia pierwszy widok: punkt [camera] pod krawędziami [inset], synchronicznym skokiem, w spoczynku. */
    fun place(camera: MapCamera, inset: MapInset) {
        cover(inset)
        val shown = showing(camera)
        goal = shown
        events?.started(motion = CameraMotion.NONE, zoom = port.camera.zoom)
        port.move(camera = shown, motion = CameraMotion.NONE, millis = 0L) {}
    }

    /**
     * Ruch [move] do punktu pod krawędziami [inset]; kamera już w tym widoku stoi, a do [motion] idzie start
     * i koniec z czasem ruchu, więc karta wjeżdża w czasie czynności także bez ruchu mapy.
     */
    fun move(move: CameraTransition, inset: MapInset) {
        isByPerson = false
        isResumed = false
        cover(inset)
        val shown = move.copy(camera = showing(move.camera))
        if (state == CameraMoveState.Idle && shown.camera.isSameView(port.camera)) {
            Timber.d(stayLine(port.camera))
            motion?.start(move.durationMillis)
            motion?.end()
            return
        }
        start(move = shown)
    }

    /** Nowe krawędzie zasłonięte [next] dla następnych ruchów i [focus]; obraz mapy stoi. */
    fun pad(next: MapInset) {
        cover(next)
    }

    /** Nowe granice terenu [next] (`null` bez granic); w trakcie ruchu czekają na jego koniec. */
    fun limit(next: MapLimits?) {
        limits = next
        if (state == CameraMoveState.Idle) rest(next)
    }

    /** Osoba ruszyła mapę gestem: przerwany ruch nie wraca do celu. */
    fun byPerson() {
        isByPerson = true
    }

    private fun showing(focus: MapCamera): MapCamera = inset.edges(pxPerDp).cameraShowing(focus)

    private fun cover(next: MapInset) {
        inset = next
        port.cover(next.edges(pxPerDp))
    }

    private fun start(move: CameraTransition) {
        val number = ++moves
        goal = move.camera
        if (state == CameraMoveState.Idle) port.lift()
        state = CameraMoveState.Moving(number = number, motion = move.motion, durationMillis = move.durationMillis)
        motion?.start(move.durationMillis)
        Timber.d(startLine(move, inset))
        events?.started(motion = move.motion, zoom = port.camera.zoom)
        port.move(camera = move.camera, motion = move.motion, millis = move.durationMillis) {
            port.post { settle(number) }
        }
    }

    private fun settle(number: Int) {
        val at = port.camera
        val isReached = goal?.isSameView(at) != false
        Timber.d(endLine(isDone = isReached, isCurrent = number == moves, at = at))
        if (number != moves) return
        val target = goal
        val isCut = !isReached && !isByPerson && !isResumed
        if (isCut && target != null) {
            isResumed = true
            start(move = CameraTransition(target, CameraMotion.EASE, RESUME_MILLIS))
            return
        }
        state = CameraMoveState.Idle
        motion?.end()
        rest(limits)
    }

    private fun rest(next: MapLimits?) {
        events?.rested(zoom = port.camera.zoom)
        port.rest(next)
    }
}
