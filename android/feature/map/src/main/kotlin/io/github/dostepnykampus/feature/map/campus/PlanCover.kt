/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.campus

import io.github.dostepnykampus.core.geo.allRings
import io.github.dostepnykampus.core.geo.toGeometry
import io.github.dostepnykampus.core.geo.toPosition
import org.maplibre.spatialk.turf.booleans.contains

/**
 * Kontury budynków innych niż budynek planu [plan], które przykrywa ściana jego widocznego piętra: punkt podpisu
 * konturu leży wewnątrz ściany. Bez piętra w [ShownPlan.rooms] i dla piętra bez ściany wynik jest pusty.
 *
 * Wymagania: US16.1
 */
internal fun CampusMapData.outlinesCoveredBy(plan: ShownPlan): List<List<String>> {
    val wall = plan.rooms[plan.floor]?.run { floorOutline.takeIf { it.allRings().isNotEmpty() } } ?: return emptyList()
    val geometry = wall.toGeometry()
    val own = outlineOf(plan.building)
    return outlines.filter { symbols ->
        val point = labelPointsBySymbol[symbols.firstOrNull()]
        symbols != own && point != null && point.toPosition() in geometry
    }
}
