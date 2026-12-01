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

private const val MAX_RAMP_TO_PATH_METERS = 1.0

/**
 * Uwaga odcinka ścieżki dostosowanej z danych PWr ze znakiem „Uwaga na ścieżce” na mapie V1.
 *
 * Wymagania: US1.4
 *
 * @property id identyfikator odcinka z danych PWr
 * @property text uwaga odcinka, np. „Na ścieżkę wystaje krzak”; nie jest pusta
 * @property location punkt znaku w połowie długości odcinka
 */
@Immutable
data class PathRemark(val id: String, val text: String, val location: GeoPoint)

/**
 * Pochylnia na mapie V1 z uwagami odcinków, do których należy.
 *
 * Wymagania: US1.4
 *
 * @property id identyfikator pochylni z danych PWr
 * @property location położenie pochylni
 * @property remarks uwagi odcinków z pochylnią do 1 m od linii, w kolejności odcinków; pusta, gdy ich nie ma
 */
@Immutable
data class RampNote(val id: String, val location: GeoPoint, val remarks: List<String> = emptyList())

/**
 * Znaki „Uwaga na ścieżce” i pochylnie, które mapa pokazuje, w klasie stabilnej dla Compose.
 *
 * Wymagania: US1.4
 *
 * @property remarks znaki uwag w połowie odcinków bez pochylni
 * @property ramps wszystkie pochylnie, każda z uwagami swoich odcinków
 */
@Immutable
data class PathSigns(val remarks: List<PathRemark> = emptyList(), val ramps: List<RampNote> = emptyList())

/** Znak uwagi o identyfikatorze [id]; `null`, gdy takiego nie ma. */
fun PathSigns.remark(id: String?): PathRemark? = remarks.firstOrNull { it.id == id }

/** Pochylnia o identyfikatorze [id]; `null`, gdy takiej nie ma. */
fun PathSigns.ramp(id: String?): RampNote? = ramps.firstOrNull { it.id == id }

/**
 * Znaki sieci na mapie V1. Uwaga odcinka z pochylnią do [MAX_RAMP_TO_PATH_METERS] od linii należy do najbliższej takiej
 * pochylni i nie ma znaku w połowie odcinka; reszta uwag stoi w połowie długości odcinka, w kolejności odcinków.
 * Odcinek bez uwagi albo z uwagą z samych spacji znaku nie ma.
 *
 * Wymagania: US1.4
 */
fun PathNetwork.signs(): PathSigns {
    val noted = paths.mapNotNull { path -> path.remarks?.takeIf(String::isNotBlank)?.let { path to it } }
    val byRamp = noted.groupBy { (path, _) -> nearestRamp(path)?.id }
    val remarks =
        byRamp[null].orEmpty().map { (path, text) ->
            PathRemark(id = path.id, text = text, location = halfwayAlong(path.line))
        }
    val notes =
        ramps.map { ramp ->
            val texts = byRamp[ramp.id].orEmpty().map { (_, text) -> text }
            RampNote(id = ramp.id, location = ramp.location, remarks = texts)
        }
    return PathSigns(remarks = remarks, ramps = notes)
}

private fun PathNetwork.nearestRamp(path: AccessiblePath): Ramp? =
    ramps
        .map { it to it.location.metersToLine(path.line) }
        .filter { (_, meters) -> meters <= MAX_RAMP_TO_PATH_METERS }
        .minByOrNull { (_, meters) -> meters }
        ?.first
