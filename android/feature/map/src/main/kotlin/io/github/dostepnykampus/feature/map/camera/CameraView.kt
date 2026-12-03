/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.START_ZOOM
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.navigation.MapFocus

internal val CameraSaver =
    listSaver<MapCamera?, Double>(
        save = { camera -> camera?.run { listOf(center.longitude, center.latitude, zoom) }.orEmpty() },
        restore = { saved ->
            saved.takeIf { it.isNotEmpty() }?.run { MapCamera(GeoPoint(longitude = get(0), latitude = get(1)), get(2)) }
        },
    )

/**
 * Widok mapy po geście osoby w zwykłym polu, które nie jest stanem kompozycji: [keep] go nie przebudowuje,
 * a [show] przebudowuje czytających [watch]. Zapis stanu ekranu bierze widok z chwili zapisu.
 */
internal class KeptView(var camera: MapCamera? = null) {
    private val revision = mutableIntStateOf(0)

    /** Widok jak [camera], odświeżany po każdym [show]. */
    fun watch(): MapCamera? = camera.also { revision.intValue }

    /** Zapisuje widok [next] bez przebudowy ekranu. */
    fun keep(next: MapCamera) {
        camera = next
    }

    /** Zapisuje widok [next] i przebudowuje czytających [watch]. */
    fun show(next: MapCamera) {
        camera = next
        revision.intValue++
    }
}

private val KeptSaver =
    Saver<KeptView, Any>(
        save = { with(CameraSaver) { save(it.camera) } },
        restore = { KeptView(CameraSaver.restore(it)) },
    )

/**
 * Widok mapy V1 do pokazania: [camera] albo `null`, gdy mapa zaczyna od widoku startowego lub wejścia; [keep]
 * zapisuje widok po geście osoby bez przebudowy ekranu, a [move] po ruchu przycisku, który ma przesunąć mapę.
 * [shown] to symbol budynku, gdy [camera] stoi na jego punkcie podpisu po poleceniu „Pokaż budynek na mapie”,
 * a nie na widoku zapisanym. [hasTarget] jest prawdą, gdy zaznaczenie samo
 * wyznacza widok: polecenie „Pokaż budynek na mapie” czeka albo wejście nie ma jeszcze zapisanego widoku. [land]
 * zapisuje widok wybranego terenu, a [isLanding] jest prawdą, dopóki [camera] to ten widok.
 */
internal data class CameraView(
    val camera: MapCamera?,
    val keep: (MapCamera) -> Unit,
    val move: (MapCamera) -> Unit = keep,
    val shown: String? = null,
    val hasTarget: Boolean = false,
    val land: (MapCamera) -> Unit = keep,
    val isLanding: Boolean = false,
)

/**
 * Zapisywany widok mapy dla [focus]. Nowe wejście zaczyna od nowa, a polecenie budynku kieruje kamerę do
 * punktu podpisu z [layers]. Po wykonaniu polecenia kamera idzie za osobą, także po obrocie ekranu.
 * Tożsamość [MapFocus.Building.command] pozwala ponownie wybrać ten sam budynek. [roomCamera] zapisuje widok
 * od razu po przesunięciu do sali, dzięki czemu zostaje po zamknięciu karty; nowy widok sali przy tym samym poleceniu
 * (obrót, zmiana czcionki) znów rusza mapę. [signCamera] to widok przy otwartym
 * arkuszu znaku planu, który wyznacza widok niezależnie od zaznaczenia.
 *
 * Wymagania: US3.3, US2.9, US16.1, NFR-53, NFR-22, US1.7
 */
@Composable
internal fun rememberCameraView(
    focus: MapFocus?,
    layers: CampusMapData?,
    roomCamera: MapCamera? = null,
    signCamera: MapCamera? = null,
): CameraView {
    val entranceId = (focus as? MapFocus.Entrance)?.id
    val show = (focus as? MapFocus.Building)?.takeIf { it.command != null }
    val kept = rememberSaveable(entranceId, saver = KeptSaver) { KeptView() }
    val camera = kept.watch()
    val done = rememberSaveable(saver = DoneCommand.Saver) { DoneCommand() }
    var landed by rememberSaveable(entranceId, stateSaver = CameraSaver) { mutableStateOf<MapCamera?>(null) }
    val target =
        remember(layers, show, roomCamera) {
            if (show?.room == null) {
                layers?.pointOf(show?.symbol)?.let { MapCamera(center = it, zoom = START_ZOOM) }
            } else {
                roomCamera
            }
        }
    val isPending = done.isWaiting(show = show, target = target)
    val waitingRoom = target.takeIf { isPending && show?.room != null }
    if (waitingRoom != null) SideEffect { kept.keep(waitingRoom) }
    val pendingSign = rememberSignTarget(signCamera = signCamera, kept = kept)
    val visible = pendingSign ?: target.takeIf { isPending } ?: camera
    val sync: () -> Unit = { show?.let { done.finish(show = it, target = target) } }
    return CameraView(
        camera = visible,
        keep = { next ->
            kept.keep(next)
            sync()
        },
        move = { next ->
            kept.show(next)
            sync()
        },
        shown = show?.symbol.takeIf { isPending && show?.room == null },
        hasTarget = pendingSign != null || isPending || (entranceId != null && camera == null),
        land = { next ->
            landed = next
            kept.show(next)
            sync()
        },
        isLanding = visible != null && visible == landed,
    )
}

/**
 * Ostatnie polecenie budynku wykonane na mapie i widok sali, do którego doszło: jego cel już nie czeka. Zapis stanu
 * ekranu zachowuje numer polecenia, więc obrót nie powtarza ruchu; nowy widok sali przy tym samym poleceniu czeka.
 * Wymagania: US3.3, NFR-22, N7
 */
private class DoneCommand(command: Long? = null) {
    private var command by mutableStateOf(command)
    private var room by mutableStateOf<MapCamera?>(null)

    /** Cel [target] polecenia [show] czeka: nie wykonano tego polecenia albo to nowy widok sali. */
    fun isWaiting(show: MapFocus.Building?, target: MapCamera?): Boolean =
        target != null && (show?.command != command || (show?.room != null && target != room))

    /** Zapisuje polecenie [show] z celem [target] jako wykonane. */
    fun finish(show: MapFocus.Building, target: MapCamera?) {
        show.command?.let { command = it }
        if (show.room != null) room = target
    }

    companion object {
        val Saver: Saver<DoneCommand, Long> = Saver(save = { it.command }, restore = { DoneCommand(it) })
    }
}

@Composable
private fun rememberSignTarget(signCamera: MapCamera?, kept: KeptView): MapCamera? {
    var applied by rememberSaveable(stateSaver = CameraSaver) { mutableStateOf<MapCamera?>(null) }
    val pending = signCamera?.takeIf { it != applied }
    SideEffect {
        pending?.let(kept::keep)
        applied = signCamera
    }
    return pending
}

/** Punkt podpisu budynku o symbolu [symbol] z gotowych danych mapy; `null`, gdy dane go nie znają. */
internal fun CampusMapData.pointOf(symbol: String?): GeoPoint? = symbol?.let(labelPointsBySymbol::get)
