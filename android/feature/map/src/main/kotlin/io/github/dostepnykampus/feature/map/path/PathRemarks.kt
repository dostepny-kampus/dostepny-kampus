/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.compose.runtime.Immutable
import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.geo.metersToLine
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp

/** Największa odległość pochylni od linii odcinka, przy której uwaga odcinka stoi przy tej pochylni. */
private const val RAMP_REACH_METERS = 1.0

/**
 * Znak uwag z danych PWr na mapie V1: znak „Uwaga na ścieżce” w połowie odcinka albo pochylnia z plakietką „!”.
 *
 * Wymagania: US1.4
 *
 * @property id identyfikator pierwszego odcinka z uwagą przy tym znaku; inny przy każdym znaku
 * @property texts uwagi odcinków w kolejności odcinków, np. „Na ścieżkę wystaje krzak”; żadna nie jest pusta
 * @property location punkt znaku: połowa długości odcinka albo pochylnia
 * @property atRamp znak to pochylnia z plakietką, a nie osobny znak uwagi
 */
@Immutable
data class PathRemark(val id: String, val texts: List<String>, val location: GeoPoint, val atRamp: Boolean = false)

/**
 * Znaki uwag sieci. Uwaga odcinka z pochylnią do [RAMP_REACH_METERS] od linii stoi przy najbliższej takiej pochylni,
 * a pochylnia zbiera uwagi wszystkich takich odcinków; reszta uwag stoi w połowie długości odcinka. Odcinek bez uwagi
 * albo z uwagą z samych spacji znaku nie ma. Znaki w połowie odcinków idą w kolejności odcinków, po nich pochylnie
 * w kolejności pierwszego odcinka.
 *
 * Wymagania: US1.4
 */
fun PathNetwork.remarks(): List<PathRemark> {
    val noted = paths.mapNotNull { path -> path.remarks?.takeIf(String::isNotBlank)?.let { path to it } }
    val byRamp = noted.groupBy { (path, _) -> nearestRamp(path) }
    val alone =
        byRamp[null].orEmpty().map { (path, text) ->
            PathRemark(id = path.id, texts = listOf(text), location = halfwayAlong(path.line))
        }
    val atRamps =
        byRamp.mapNotNull { (ramp, group) ->
            val texts = group.map { (_, text) -> text }
            ramp?.let { PathRemark(id = group.first().first.id, texts = texts, location = it.location, atRamp = true) }
        }
    return alone + atRamps
}

private fun PathNetwork.nearestRamp(path: AccessiblePath): Ramp? =
    ramps
        .map { it to it.location.metersToLine(path.line) }
        .filter { (_, meters) -> meters <= RAMP_REACH_METERS }
        .minByOrNull { (_, meters) -> meters }
        ?.first
