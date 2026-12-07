/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.map

import io.github.dostepnykampus.core.map.style.PATHS_SOURCE
import io.github.dostepnykampus.core.map.style.PATH_BLOCKED
import io.github.dostepnykampus.core.map.style.PATH_ID
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Odcinki ścieżek dostosowanych z [network] jako zbiór linii GeoJSON dla źródła [PATHS_SOURCE], każda z właściwością
 * [PATH_ID]. Odcinki o identyfikatorach z [blocked] mają właściwość [PATH_BLOCKED] równą prawdzie.
 *
 * Wymagania: US1.4, US1.3
 */
public fun framePaths(network: PathNetwork, blocked: Set<String> = emptySet()): JsonElement =
    buildJsonObject {
        put(key = "type", value = "FeatureCollection")
        put(key = "features", element = JsonArray(network.paths.map { it.feature(isBlocked = it.id in blocked) }))
    }

private fun AccessiblePath.feature(isBlocked: Boolean): JsonObject =
    buildJsonObject {
        put(key = "type", value = "Feature")
        put(
            key = "geometry",
            element =
                buildJsonObject {
                    put(key = "type", value = "LineString")
                    put(key = "coordinates", element = JsonArray(line.map { it.position() }))
                },
        )
        put(
            key = "properties",
            element =
                buildJsonObject {
                    put(key = PATH_ID, value = id)
                    put(key = PATH_BLOCKED, value = isBlocked)
                },
        )
    }
