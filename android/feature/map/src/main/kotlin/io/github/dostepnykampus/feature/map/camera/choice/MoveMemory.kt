/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera.choice

import io.github.dostepnykampus.feature.map.camera.CameraTransition
import io.github.dostepnykampus.feature.map.camera.MapCamera

/**
 * Ruch kamery wybrany ostatnio w tabeli zamiarów ([chose]). Ruch do widoku, w którym mapa już stoi po tym ruchu, to
 * ten sam ruch ([repeat]), więc ponowna kompozycja nie daje nowej czynności. Gest osoby ([forget]) albo widok inny
 * niż cel ruchu ([shown]) go kasuje. Kandydaci policzeni bez wyboru nie zostawiają tu śladu.
 *
 * Wymagania: US18.1, NFR-56
 */
internal class MoveMemory {
    private var last: CameraTransition? = null

    /** Ruch [move] wybrany w tej klatce. */
    fun chose(move: CameraTransition) {
        last = move
    }

    /** Wybrany ruch do [target], gdy mapa stoi w [target] ([at]) po tym ruchu; inaczej `null`. */
    fun repeat(target: MapCamera?, at: MapCamera?): CameraTransition? =
        last.takeIf { target != null && target == at && it?.camera == target }

    /** Mapa dostała nowy widok [view]; wybrany ruch zostaje tylko, gdy prowadził do [view]. */
    fun shown(view: MapCamera?) {
        if (view != last?.camera) last = null
    }

    /** Mapa stanęła po geście osoby: wybrany ruch przestaje obowiązywać. */
    fun forget() {
        last = null
    }
}
