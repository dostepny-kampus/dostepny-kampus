/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import io.github.dostepnykampus.core.data.room.RoomSummary
import io.github.dostepnykampus.core.geo.metersTo
import io.github.dostepnykampus.core.model.building.Entrance

/**
 * Najbliższa sala z numerem spośród [numbered] dla każdego znaku z [signs]: numer sali według identyfikatora
 * znaku. Każda sala służy jednemu znakowi; pary idą od najbliższej.
 *
 * Wymagania: US16.1, NFR-19
 */
internal fun nearestRooms(signs: List<RoomSummary>, numbered: List<RoomSummary>): Map<String, String> {
    val pairs = mutableListOf<Triple<RoomSummary, RoomSummary, Double>>()
    for (sign in signs) {
        for (room in numbered) {
            pairs += Triple(first = sign, second = room, third = sign.labelPoint.metersTo(room.labelPoint))
        }
    }
    val chosen = mutableMapOf<String, String>()
    val taken = mutableSetOf<String>()
    for ((sign, room) in pairs.sortedBy { it.third }) {
        if (sign.id !in chosen && room.id !in taken) {
            chosen[sign.id] = room.number.orEmpty()
            taken += room.id
        }
    }
    return chosen
}

/**
 * Fakty z punktem orientacyjnym znaków bez sali z numerem: najbliższe wejście z nazwą w danych spośród [entrances]
 * na piętrze znaku. Znak bez takiego wejścia zostaje bez punktu orientacyjnego.
 *
 * Wymagania: US16.1, NFR-19
 */
internal fun FloorFacts.withEntrances(entrances: List<Entrance>): FloorFacts {
    val named = entrances.filter { it.hasName && it.floorId != null }
    if (named.isEmpty()) return this
    return copy(
        floors =
            floors.map { described ->
                val onFloor = named.filter { it.floorId == described.floor.id }
                described.copy(signs = described.signs.map { it.nearEntrance(onFloor) })
            },
    )
}

private fun FloorSign.nearEntrance(entrances: List<Entrance>): FloorSign {
    val nearest = entrances.takeIf { landmark == null }?.minByOrNull { it.location.metersTo(point) }
    return nearest?.name?.let { name -> copy(landmark = SignLandmark.NamedEntrance(name)) } ?: this
}
