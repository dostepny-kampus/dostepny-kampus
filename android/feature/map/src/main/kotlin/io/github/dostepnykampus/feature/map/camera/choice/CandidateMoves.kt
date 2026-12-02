/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera.choice

import io.github.dostepnykampus.feature.map.camera.CONTROL_MILLIS
import io.github.dostepnykampus.feature.map.camera.CameraMotion
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapCamera
import kotlin.math.roundToLong

/**
 * Ruch bez arkusza do [target] ([uncoveredMove]) z widoku startowego ([originOf]); gdy mapa już stoi w [target] po
 * geście ([rest]), skok bez ruchu na ekranie, jak do obrazu z chwili zamknięcia [closed]. `null` bez celu.
 */
internal fun ShownCamera.moveTo(target: MapCamera?, closed: MapCamera?, free: FreeMap): CameraTransition? =
    target?.uncoveredMove(closed = target.takeIf(::isRestedAt) ?: closed, from = originOf(target), free = free)

/**
 * Skok do [target] bez ruchu na ekranie po dotknięciu na planie; do widoku, w którym mapa już stoi po wybranym
 * ruchu ([MoveMemory.chose]), ten sam ruch. `null` bez celu.
 */
internal fun ShownCamera.stay(target: MapCamera?, free: FreeMap): CameraTransition? =
    memory.repeat(target = target, at = camera)
        ?: target?.uncoveredMove(closed = target, from = originOf(target), free = free)

/**
 * Przesunięcie w pionie do [target] w 300 ms × [animationScale] bez przelotu, dla odsłonięcia znaku; do widoku,
 * w którym mapa już stoi po wybranym ruchu ([MoveMemory.chose]), ten sam ruch.
 */
internal fun ShownCamera.reveal(target: MapCamera?, animationScale: Float = 1f): CameraTransition? {
    memory.repeat(target = target, at = camera)?.let { return it }
    val millis = (CONTROL_MILLIS * animationScale).roundToLong()
    val motion = if (millis == 0L) CameraMotion.NONE else CameraMotion.EASE
    return target?.let { CameraTransition(camera = it, motion = motion, durationMillis = millis) }
}
