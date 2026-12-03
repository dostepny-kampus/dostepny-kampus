/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import io.github.dostepnykampus.core.map.camera.CameraController
import io.github.dostepnykampus.core.map.camera.CameraMotion
import io.github.dostepnykampus.core.map.camera.CameraPort
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.CoveredEdges
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.MapMotion
import io.github.dostepnykampus.core.map.camera.isSameView
import io.github.dostepnykampus.feature.map.campus.CampusMapData

/**
 * Ruch kamery wykonany przez udawaną mapę: rodzaj [motion], czas [millis] oraz obraz mapy przed ruchem [before]
 * i po nim [after]. Obraz to punkt w środku całego widoku mapy z powiększeniem: kamera mapy nie ma dopełnienia.
 */
internal data class CameraCall(
    val motion: CameraMotion,
    val millis: Long,
    val before: MapCamera,
    val after: MapCamera,
) {
    /** Obraz mapy się zmienił. */
    val isVisible: Boolean get() = !before.isSameView(after)
}

/**
 * Widok zastępczy mapy z prawdziwym [CameraController]: ruch, granice i zasłonięte krawędzie idą do sterownika tak jak
 * w widoku MapLibre, a udawana mapa zapisuje każdy ruch w [moves], granice w [limits] i ostatnie zasłonięte krawędzie
 * w [edges]. Ruch kończy się w celu w następnym obiegu wątku głównego. [touch] dotyka konturów budynków o podanych
 * symbolach.
 */
internal class RecordedCamera {
    val moves = mutableListOf<CameraCall>()
    val limits = mutableListOf<MapLimits?>()
    var touch: (List<String>) -> Unit = {}
        private set
    private var onGesture: (MapCamera) -> Unit = {}

    /** Krawędzie zasłonięte w dp ostatnio podane sterownikowi. */
    var edges = CoveredEdges()
        private set

    /** Obraz mapy teraz: punkt w środku całego widoku z powiększeniem; `null` przed pierwszym ruchem. */
    var picture: MapCamera? = null
        private set

    val view =
        CampusMapView { _: CampusMapData, _, move, inset, frame, motion, onIdle, onTouch, _, modifier: Modifier ->
            touch = onTouch
            Follow(move = move, inset = inset, frame = frame, motion = motion, onIdle = onIdle, modifier = modifier)
        }

    /** Gest osoby kończy się obrazem mapy [picture]; punkt spoczynku idzie do ekranu jak z widoku MapLibre. */
    fun gesture(picture: MapCamera) {
        onGesture(picture)
    }

    /** Zapomina zapisane ruchy i granice, np. po ustaleniu się widoku startowego. */
    fun clear() {
        moves.clear()
        limits.clear()
    }

    @Composable
    private fun Follow(
        move: CameraTransition,
        inset: MapInset,
        frame: MapFrame,
        motion: MapMotion?,
        onIdle: (MapCamera) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        val density = LocalDensity.current
        val port = remember { Port(move.camera) }
        val controller = remember { CameraController(port = port, motion = motion, pxPerDp = density.density) }
        val currentMove by rememberUpdatedState(move)
        val currentInset by rememberUpdatedState(inset)
        val idle by rememberUpdatedState(onIdle)
        SideEffect {
            onGesture = { picture ->
                controller.byPerson()
                port.camera = picture
                idle(controller.focus)
            }
        }
        DisposableEffect(controller, move.action) {
            controller.move(currentMove, currentInset)
            onDispose {}
        }
        DisposableEffect(controller, frame.restLimits()) {
            controller.limit(frame.restLimits())
            onDispose {}
        }
        DisposableEffect(controller, inset) {
            controller.pad(inset)
            onDispose {}
        }
        Box(modifier)
    }

    private inner class Port(start: MapCamera) : CameraPort {
        override var camera: MapCamera = start
            set(value) {
                field = value
                picture = value
            }

        init {
            picture = start
        }

        private val main = Handler(Looper.getMainLooper())

        override fun lift() = Unit

        override fun move(camera: MapCamera, motion: CameraMotion, millis: Long, end: () -> Unit) {
            moves += CameraCall(motion = motion, millis = millis, before = this.camera, after = camera)
            this.camera = camera
            main.post(end)
        }

        override fun rest(limits: MapLimits?) {
            this@RecordedCamera.limits += limits
        }

        override fun post(block: () -> Unit) {
            main.post(block)
        }

        override fun cover(edges: CoveredEdges) {
            this@RecordedCamera.edges = edges
        }
    }
}
