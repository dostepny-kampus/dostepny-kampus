/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.compose.runtime.Immutable
import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.PathNetwork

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
 * Znaki uwag, które mapa pokazuje, w klasie stabilnej dla Compose.
 *
 * Wymagania: US1.4
 *
 * @property remarks znaki uwag w kolejności z [remarks]
 */
@Immutable
data class ShownRemarks(val remarks: List<PathRemark> = emptyList())

/** Znak uwagi o identyfikatorze [id]; `null`, gdy takiego nie ma. */
fun ShownRemarks.byId(id: String?): PathRemark? = remarks.firstOrNull { it.id == id }

/**
 * Uwagi odcinków sieci w kolejności odcinków; odcinek bez uwagi albo z uwagą z samych spacji ich nie ma.
 *
 * Wymagania: US1.4
 */
fun PathNetwork.remarks(): List<PathRemark> =
    paths
        .filterNot { it.remarks.isNullOrBlank() }
        .map { path -> PathRemark(id = path.id, text = path.remarks.orEmpty(), location = halfwayAlong(path.line)) }
