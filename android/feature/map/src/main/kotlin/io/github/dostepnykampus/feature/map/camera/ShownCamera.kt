/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToLong

/**
 * Ostatni widok podany mapie i zasłonięty wtedy dół mapy: początek ruchu do następnego wybranego budynku, a dla
 * [rememberSeen] obraz mapy w chwili zamknięcia karty V2 albo innego arkusza nad mapą. Nie jest stanem kompozycji;
 * stanem jest tylko [view], który czytają elementy zależne od widoku.
 *
 * Wymagania: US2.8, NFR-56
 */
internal class ShownCamera(private val pxPerDp: Float = 1f) {
    /** Ostatni widok podany mapie; `null`, gdy mapa jeszcze nic nie pokazała. */
    var camera: MapCamera? = null
        private set

    /** Krawędzie zasłonięte w pikselach, z którymi mapa dostała [camera]: punkt na środku części odkrytej spod nich. */
    var inset: MapInset = MapInset()
        private set

    private var now = MapInset()

    /** Krawędzie zasłonięte w pikselach, przy których mapa stoi teraz; przy tym samym punkcie nowsze niż [inset]. */
    val edges: MapInset get() = now
    private var origin: MapCamera? = null
    private var rested: MapCamera? = null
    private var lastMove: CameraTransition? = null
    private val latest = mutableStateOf<MapCamera?>(null)

    /** Ostatni widok podany mapie albo zapisany po geście; zmiana przebudowuje tylko jego czytających. */
    val view: State<MapCamera?> get() = latest

    /**
     * Punkt na środku części odkrytej spod obecnych krawędzi przy obrazie mapy z [view] ([pxPerDp] pikseli na dp);
     * `null`, gdy mapa jeszcze nic nie pokazała.
     */
    val focus: MapCamera?
        get() = latest.value?.reframed(from = inset, to = now, pxPerDp = pxPerDp)

    /** Ostatni widok albo [fallback], gdy mapa jeszcze nic nie pokazała. */
    fun startOr(fallback: MapCamera?): MapCamera? = camera ?: fallback

    /** Widok, z którego mapa rusza do [target]: ostatni podany widok, a gdy to już [target], widok sprzed niego. */
    fun originOf(target: MapCamera): MapCamera? = if (target == camera) origin else camera

    /**
     * Ruch bez arkusza do [target] ([uncoveredMove]) z widoku startowego ([originOf]); gdy mapa już stoi w [target] po
     * geście ([rest]), skok bez ruchu na ekranie, jak do obrazu z chwili zamknięcia [closed]. `null` bez celu.
     */
    fun moveTo(target: MapCamera?, closed: MapCamera?, free: FreeMap): CameraTransition? =
        target?.uncoveredMove(closed = target.takeIf { it == rested } ?: closed, from = originOf(target), free = free)

    /**
     * Skok do [target] bez ruchu na ekranie po dotknięciu na planie; do widoku, w którym mapa już stoi po wybranym
     * ruchu ([chose]), ten sam ruch. `null` bez celu.
     */
    fun stay(target: MapCamera?, free: FreeMap): CameraTransition? {
        val cached = lastMove.takeIf { target != null && target == camera && it?.camera == target }
        return cached ?: target?.uncoveredMove(closed = target, from = originOf(target), free = free)
    }

    /**
     * Przesunięcie w pionie do [target] w 300 ms × [animationScale] bez przelotu, dla odsłonięcia znaku; do widoku,
     * w którym mapa już stoi po wybranym ruchu ([chose]), ten sam ruch.
     */
    fun reveal(target: MapCamera?, animationScale: Float = 1f): CameraTransition? {
        if (target != null && target == camera && lastMove?.camera == target) return lastMove
        val millis = (CONTROL_MILLIS * animationScale).roundToLong()
        val motion = if (millis == 0L) CameraMotion.NONE else CameraMotion.EASE
        return target?.let { CameraTransition(camera = it, motion = motion, durationMillis = millis) }
    }

    /** Ruch [move] wybrany w tej klatce; kandydaci policzeni bez wyboru nie zostawiają śladu. */
    fun chose(move: CameraTransition) {
        lastMove = move
    }

    /** Mapa stanęła po geście osoby w punkcie [view] przy obecnych krawędziach; nie rusza się do niego. */
    fun rest(view: MapCamera) {
        rested = view
        lastMove = null
        if (view != camera) origin = camera
        camera = view
        latest.value = view
        inset = now
    }

    /**
     * Zapisuje punkt [shown] podany mapie przy krawędziach [inset]. Ten sam punkt przy nowych krawędziach to ten
     * sam ruch, więc krawędzie zostają te, z którymi mapa go dostała.
     */
    fun keep(shown: MapCamera?, inset: MapInset) {
        if (shown != camera) {
            if (shown != lastMove?.camera) lastMove = null
            origin = camera
            this.inset = inset
        }
        now = inset
        camera = shown
        latest.value = shown
    }
}

/**
 * Ruch do widoku bez arkusza: do obrazu mapy z chwili zamknięcia arkusza [closed] skok, który zmienia cel
 * i dopełnienie w jednej klatce bez ruchu na ekranie. Do innego widoku ruch według reguły ruchu do budynku: cel
 * w zasięgu jednego ekranu wolnej mapy [free] od widoku [from] to przesunięcie w 300 ms, bez oddalania mapy po
 * drodze; dalszy cel albo nieznany [from] to przelot przycisków.
 *
 * Wymagania: US2.8, US18.1, US18.2, NFR-56
 */
internal fun MapCamera.uncoveredMove(closed: MapCamera?, from: MapCamera?, free: FreeMap): CameraTransition {
    val isNear = from != null && distanceDp(from = from, to = this) <= free.widthDp
    return when {
        closed?.isSameView(this) == true -> CameraTransition(this, CameraMotion.NONE, 0L)
        isNear -> CameraTransition(this, CameraMotion.EASE, CONTROL_MILLIS)
        else -> byControl()
    }
}

/**
 * Widok kamery widziany pod arkuszem i widok z chwili zamknięcia arkusza, gdy mapę zasłania arkusz V2
 * ([isCovered]) albo inny arkusz wysoki na [sheet] pikseli; po zamknięciu kamera ma dopełnienie [next]. Widok
 * z chwili zamknięcia ([closingView]) raz trafia do [CameraView.keep] i zostaje do następnej zmiany zasłonięcia.
 *
 * Wymagania: US2.8, US18.1, NFR-56
 */
@Composable
internal fun ShownCamera.rememberSeen(
    isCovered: Boolean,
    next: MapInset,
    sheet: Int,
    view: CameraView,
): Pair<MapCamera?, MapCamera?> {
    val isHidden = isCovered || sheet > 0
    val isHiddenBefore = rememberPrevious(isHidden)
    val pxPerDp = LocalDensity.current.density
    val left =
        remember(isHidden) {
            closingView(
                wasCovered = isHiddenBefore,
                isCovered = isHidden,
                hasTarget = view.hasTarget,
                to = next,
                pxPerDp = pxPerDp,
            )
        }
    val keep by rememberUpdatedState(view.keep)
    var isKept by remember(isHidden) { mutableStateOf(false) }
    DisposableEffect(left) {
        left?.let(keep)
        isKept = true
        onDispose {}
    }
    val seen = left.takeUnless { isKept } ?: view.camera
    val closed = remember(isHidden) { seen.takeIf { isHiddenBefore && !isHidden } }
    return seen to closed
}

/**
 * Obraz mapy z chwili zamknięcia arkusza ([wasCovered], ale nie [isCovered]): ostatni widok [ShownCamera.camera]
 * przeniesiony na krawędzie [to] przy [pxPerDp] pikselach na dp ([reframed]). `null` bez zamknięcia, bez widoku albo
 * gdy zaznaczenie samo wyznacza widok ([hasTarget]).
 *
 * Wymagania: US2.8, US18.1, NFR-56
 */
internal fun ShownCamera.closingView(
    wasCovered: Boolean,
    isCovered: Boolean,
    hasTarget: Boolean,
    to: MapInset,
    pxPerDp: Float,
): MapCamera? =
    camera
        ?.takeIf { wasCovered && !isCovered && !hasTarget }
        ?.reframed(from = inset, to = to, pxPerDp = pxPerDp)

/** Ostatni widok podany mapie dla sceny i kamery sali na gęstości ekranu, jeden na ekran mapy. */
@Composable
internal fun rememberShownCamera(): ShownCamera {
    val density = LocalDensity.current.density
    return remember(density) { ShownCamera(pxPerDp = density) }
}

/** Wartość [value] z poprzedniej udanej kompozycji; w pierwszej kompozycji sama [value]. */
@Composable
internal fun <T> rememberPrevious(value: T): T {
    val previous = remember { PreviousValue(value) }
    val before = previous.last
    SideEffect { previous.keep(value) }
    return before
}

private class PreviousValue<T>(initial: T) {
    var last: T = initial
        private set

    fun keep(current: T) {
        last = current
    }
}
