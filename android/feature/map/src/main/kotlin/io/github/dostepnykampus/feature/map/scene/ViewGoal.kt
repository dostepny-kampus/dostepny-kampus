/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.scene

import io.github.dostepnykampus.feature.map.camera.CameraChoice
import io.github.dostepnykampus.feature.map.camera.CameraIntent
import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.CameraView
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.ShownCamera
import io.github.dostepnykampus.feature.map.camera.chosen

/**
 * Widok do pokazania bez karty: cel [target], obraz mapy z chwili zamknięcia arkusza [closed], wolna część mapy
 * [free] i skala animacji systemu [scale].
 */
internal data class ViewGoal(val target: MapCamera?, val closed: MapCamera?, val free: FreeMap, val scale: Float)

/**
 * Zamiar ekranu sali dla kamery: skok do sali bez ruchu na ekranie ([isJump]) albo odsłonięcie dotkniętego znaku
 * ([isReveal]).
 */
internal data class RoomIntent(val isJump: Boolean = false, val isReveal: Boolean = false)

/**
 * Zamiar ruchu kamery tej klatki z tabeli [CameraChoice]: budynek nad kartą [overCard], wybrany teren z widoku
 * [view], odsłonięcie znaku albo pokazany widok [goal], przy sali według [room]. Pamięć ruchu dostaje tylko wybrany.
 */
internal fun ShownCamera.choice(
    overCard: CameraTransition?,
    goal: ViewGoal,
    view: CameraView,
    room: RoomIntent,
): Pair<CameraIntent, CameraTransition>? {
    val reveal = reveal(target = goal.target, animationScale = goal.scale).takeIf { room.isReveal }
    val area = goal.run { landingMove(target = target, view = view, closed = closed, free = free, scale = scale) }
    val shown =
        if (reveal == null) {
            moveTo(target = goal.target, closed = goal.closed, free = goal.free, isJump = room.isJump)
        } else {
            null
        }
    val choice = CameraChoice(overCard = overCard, area = area, sign = reveal, shown = shown).chosen()
    choice?.let { chose(it.second) }
    return choice
}
