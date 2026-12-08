/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.path

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.geo.path.nearestPath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.submission.Severity

/**
 * Odcinki, do których należą bariery poza budynkiem z [barriers]: identyfikator bariery na identyfikator odcinka.
 * Bariera należy do najbliższego odcinka w promieniu z [nearestPath]; bariera w budynku nie należy do żadnego.
 *
 * Wymagania: US1.3, US1.4, NFR-19
 */
public fun PathNetwork.barrierPaths(barriers: List<AcceptedBarrier>): Map<String, String> =
    barriers
        .filter { it.buildingSymbol == null }
        .mapNotNull { barrier -> nearestPath(barrier.location, paths)?.let { barrier.id to it.id } }
        .toMap()

/**
 * Odcinki, do których należy przyjęta „Blokada” z [barriers] według [barrierPaths].
 *
 * Wymagania: US1.3, US1.4, NFR-19
 */
public fun PathNetwork.blockedPaths(barriers: List<AcceptedBarrier>): Set<String> {
    val linked = barrierPaths(barriers)
    return barriers.filter { it.severity == Severity.BLOCKING }.mapNotNullTo(mutableSetOf()) { linked[it.id] }
}
