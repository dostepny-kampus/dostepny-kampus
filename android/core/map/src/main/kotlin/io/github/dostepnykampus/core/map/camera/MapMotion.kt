/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map.camera

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.MotionDurationScale
import kotlinx.coroutines.withContext

/** Najdłuższe czekanie elementu nad mapą na ruch mapy, zanim ruszy sam. */
public const val MOVE_WAIT_MILLIS: Long = 150L

/**
 * Prawdziwy ruch kamery mapy, który zgłasza sterownik kamery: liczba ruchów [moves], czas ostatniego
 * [durationMillis] i czy kamera jest w ruchu [isMoving]. Ruch wznowiony to kolejny ruch, a kamera stoi dopiero
 * po ostatnim. Karta V2, górny pasek i napis o terenie ruszają się w tym samym czasie i po krzywej [Easing], co mapa.
 *
 * Wymagania: NFR-56, US2.8
 */
@Stable
public class MapMotion {
    /** Liczba ruchów kamery od utworzenia; rośnie o 1 przy każdym starcie ruchu. */
    public var moves: Int by mutableIntStateOf(0)
        private set

    /** Czas ostatniego ruchu w ms, już ze skalą animacji systemu; 0 to od razu stan końcowy. */
    public var durationMillis: Long by mutableLongStateOf(0L)
        private set

    /** Czy kamera jest w ruchu: od startu ruchu do spoczynku, także po wznowieniu przerwanego ruchu. */
    public var isMoving: Boolean by mutableStateOf(false)
        private set

    /** Start ruchu kamery trwającego [durationMillis] ms; zgłasza go sterownik kamery. */
    public fun start(durationMillis: Long) {
        this.durationMillis = durationMillis
        moves += 1
        isMoving = true
    }

    /** Kamera stoi: ruch doszedł do celu albo przerwała go osoba; zgłasza to sterownik kamery. */
    public fun end() {
        isMoving = false
    }

    /**
     * Przesuwa [value] do [target] razem z pierwszym ruchem mapy po ruchu numer [after] (wartość [moves] z chwili,
     * gdy element zaczął się zmieniać): w czasie tego ruchu i po [Easing]. Bez ruchu w ciągu [MOVE_WAIT_MILLIS]
     * zegara klatek przesuwa po [fallback]. Czas ruchu ma już skalę animacji systemu, więc nie jest skalowany
     * drugi raz; ruch bez czasu stawia [value] od razu w [target].
     */
    public suspend fun slide(
        value: Animatable<Float, AnimationVector1D>,
        target: Float,
        after: Int,
        fallback: AnimationSpec<Float>,
    ) {
        val hasMove = moves > after || awaitMove(after)
        if (!hasMove) {
            value.animateTo(targetValue = target, animationSpec = fallback)
        } else if (durationMillis == 0L) {
            value.snapTo(target)
        } else {
            val spec = tween<Float>(durationMillis = durationMillis.toInt(), easing = Easing)
            withContext(MoveTimeScale) { value.animateTo(targetValue = target, animationSpec = spec) }
        }
    }

    /**
     * Czeka do spoczynku kamery po pierwszym ruchu po ruchu numer [after] (wartość [moves] z chwili, gdy element
     * czeka), także po wznowieniu przerwanego ruchu; bez ruchu w ciągu [MOVE_WAIT_MILLIS] zegara klatek kończy
     * od razu.
     */
    public suspend fun awaitEnd(after: Int) {
        if (moves > after || awaitMove(after)) {
            while (isMoving) withFrameMillis {}
        }
    }

    private suspend fun awaitMove(after: Int): Boolean {
        val start = withFrameMillis { it }
        while (moves <= after) {
            if (withFrameMillis { it } - start >= MOVE_WAIT_MILLIS) return false
        }
        return true
    }

    /** Krzywa przesunięcia mapy. */
    public companion object {
        /** Krzywa przesunięcia MapLibre, cubic-bezier(0; 0; 0,25; 1). */
        public val Easing: Easing = CubicBezierEasing(a = 0f, b = 0f, c = 0.25f, d = 1f)
    }
}

private object MoveTimeScale : MotionDurationScale {
    override val scaleFactor: Float = 1f
}
