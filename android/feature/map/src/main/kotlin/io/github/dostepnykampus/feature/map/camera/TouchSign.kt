/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.map.style.PATH_ID
import io.github.dostepnykampus.core.map.style.RAMP_SIGNS_LAYER
import io.github.dostepnykampus.core.map.style.REMARK_SIGNS_LAYER
import io.github.dostepnykampus.feature.map.campus.BARRIER_ID
import io.github.dostepnykampus.feature.map.campus.ENTRANCE_ID
import io.github.dostepnykampus.feature.map.style.BARRIERS_LAYER
import io.github.dostepnykampus.feature.map.style.ENTRANCES_LAYER
import io.github.dostepnykampus.feature.map.style.PLAN_ROOMS_LAYER
import io.github.dostepnykampus.feature.map.style.PLAN_ROOM_ID
import io.github.dostepnykampus.feature.map.style.PLAN_SIGNS_LAYER
import io.github.dostepnykampus.feature.map.style.PLAN_TAPPABLE_ROOM
import io.github.dostepnykampus.feature.map.style.ROOM_STEPS_LAYER
import io.github.dostepnykampus.feature.map.style.ROOM_STEP_INDEX

/**
 * Znak mapy V1, który reaguje na dotknięcie, z warstwą [layer] i właściwością [idKey] z identyfikatorem obiektu.
 * Kolejność wpisów to pierwszeństwo przy kilku znakach w zasięgu dotknięcia.
 *
 * Wymagania: US1.5, US2.1, US16.1, US1.4, NFR-17
 */
enum class TouchSign(internal val layer: String, internal val idKey: String) {
    /** Znak bariery ze zgłoszenia przyjętego. */
    BARRIER(layer = BARRIERS_LAYER, idKey = BARRIER_ID),

    /** Znak wejścia do budynku. */
    ENTRANCE(layer = ENTRANCES_LAYER, idKey = ENTRANCE_ID),

    /** Znak windy, toalety dostosowanej albo schodów na planie piętra. */
    PLAN(layer = PLAN_SIGNS_LAYER, idKey = PLAN_ROOM_ID),

    /** Znak „Uwaga na ścieżce” w połowie odcinka ścieżki dostosowanej z uwagą. */
    REMARK(layer = REMARK_SIGNS_LAYER, idKey = PATH_ID),

    /** Znak pochylni z mapy kampusu PWr. */
    RAMP(layer = RAMP_SIGNS_LAYER, idKey = PATH_ID),

    /** Numer kroku drogi do sali. */
    ROOM_STEP(layer = ROOM_STEPS_LAYER, idKey = ROOM_STEP_INDEX),

    /** Obrys sali z numerem na widocznym piętrze. */
    ROOM(layer = PLAN_ROOMS_LAYER, idKey = PLAN_TAPPABLE_ROOM),
}
