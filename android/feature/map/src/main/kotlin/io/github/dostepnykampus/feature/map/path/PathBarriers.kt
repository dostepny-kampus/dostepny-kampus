/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.geo.path.nearestPath
import io.github.dostepnykampus.core.model.path.PathNetwork

/**
 * Odcinki, do których należą bariery poza budynkiem z [barriers]: identyfikator bariery na identyfikator odcinka.
 * Bariera należy do najbliższego odcinka w promieniu z [nearestPath]; bariera w budynku nie należy do żadnego.
 *
 * Wymagania: US1.3, US1.4, NFR-19
 */
internal fun PathNetwork.barrierPaths(barriers: List<AcceptedBarrier>): Map<String, String> =
    barriers
        .filter { it.buildingSymbol == null }
        .mapNotNull { barrier -> nearestPath(barrier.location, paths)?.let { barrier.id to it.id } }
        .toMap()
