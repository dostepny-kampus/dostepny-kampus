/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.scene

import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.CameraView
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.camera.choice.CameraChoice
import io.github.dostepnykampus.feature.map.camera.choice.CameraIntent
import io.github.dostepnykampus.feature.map.camera.choice.PlanTouchMove
import io.github.dostepnykampus.feature.map.camera.choice.ShownCamera
import io.github.dostepnykampus.feature.map.camera.choice.chosen
import io.github.dostepnykampus.feature.map.camera.choice.moveTo
import io.github.dostepnykampus.feature.map.camera.choice.reveal
import io.github.dostepnykampus.feature.map.camera.choice.stay

/**
 * Widok do pokazania bez karty: cel [target], obraz mapy z chwili zamknięcia arkusza [closed], wolna część mapy
 * [free] i skala animacji systemu [scale].
 */
internal data class ViewGoal(val target: MapCamera?, val closed: MapCamera?, val free: FreeMap, val scale: Float)

/**
 * Zamiar ruchu kamery tej klatki z tabeli [CameraChoice]: budynek nad kartą [overCard], wybrany teren z widoku
 * [view], odpowiedź na dotknięcie na planie [touch] albo pokazany widok [goal]. Pamięć ruchu dostaje tylko wybrany.
 */
internal fun ShownCamera.choice(
    overCard: CameraTransition?,
    goal: ViewGoal,
    view: CameraView,
    touch: PlanTouchMove,
): Pair<CameraIntent, CameraTransition>? {
    val reveal = reveal(target = goal.target, animationScale = goal.scale).takeIf { touch == PlanTouchMove.REVEAL }
    val kept = stay(target = goal.target, free = goal.free).takeIf { touch == PlanTouchMove.STAY }
    val area = goal.run { landingMove(target = target, view = view, closed = closed, free = free, scale = scale) }
    val shown = moveTo(target = goal.target, closed = goal.closed, free = goal.free)
    val choice = CameraChoice(overCard = overCard, area = area, sign = reveal, kept = kept, shown = shown).chosen()
    choice?.let { memory.chose(it.second) }
    return choice
}
