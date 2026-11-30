/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.campus

import io.github.dostepnykampus.core.model.room.RoomCategory
import io.github.dostepnykampus.feature.map.R

/**
 * Rodzaje znaków planu: grupa funkcji pomieszczenia ze znakiem na planie i nazwa tego znaku, w kolejności rodzajów.
 * Grupa spoza tej listy ma na planie sam kolor.
 *
 * Wymagania: US16.1, US16.3
 */
internal val PLAN_SIGN_TITLES: Map<RoomCategory, Int> =
    mapOf(
        RoomCategory.ELEVATOR to R.string.karta_winda,
        RoomCategory.ACCESSIBLE_TOILET to R.string.karta_toaleta,
        RoomCategory.STAIRCASE to R.string.mapa_plan_schody,
    )
