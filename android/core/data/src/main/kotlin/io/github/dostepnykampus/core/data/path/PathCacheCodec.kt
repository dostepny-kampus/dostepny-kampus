/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.path

import io.github.dostepnykampus.core.data.cache.ServerCopy
import io.github.dostepnykampus.core.data.cache.decodeCache
import io.github.dostepnykampus.core.data.cache.encodeCache
import io.github.dostepnykampus.core.database.cache.ACCESSIBLE_PATHS_COPY
import io.github.dostepnykampus.core.database.cache.ServerCopyDao
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import kotlinx.serialization.Serializable
import kotlin.coroutines.CoroutineContext

/**
 * Kopia odcinków z uwagami i pochylni pod kluczem [ACCESSIBLE_PATHS_COPY] w [dao]. Kopia w innym kształcie, np. sama
 * lista odcinków sprzed pochylni, czyta się jak brak kopii; kopia sprzed uwag czyta się z odcinkami bez uwag.
 * Następna odpowiedź serwera ją zastępuje. Wymagania: NFR-10, US1.4
 */
internal fun pathCopy(dao: ServerCopyDao, ioContext: CoroutineContext): ServerCopy<PathNetwork> =
    ServerCopy(
        dao = dao,
        key = ACCESSIBLE_PATHS_COPY,
        encode = { network -> encodeCache(CachedNetwork.serializer(), cached(network)) },
        decode = { json -> runCatching { decodeCache(CachedNetwork.serializer(), json).toNetwork() }.getOrNull() },
        ioContext = ioContext,
    )

@Serializable
private data class CachedNetwork(val paths: List<CachedPath>, val ramps: List<CachedRamp>)

@Serializable
private data class CachedPath(val id: String, val line: List<CachedPoint>, val remarks: String? = null)

@Serializable
private data class CachedRamp(val id: String, val location: CachedPoint)

@Serializable
private data class CachedPoint(val longitude: Double, val latitude: Double)

private fun cached(network: PathNetwork): CachedNetwork =
    CachedNetwork(
        paths = network.paths.map { CachedPath(id = it.id, line = it.line.map(::cached), remarks = it.remarks) },
        ramps = network.ramps.map { CachedRamp(id = it.id, location = cached(it.location)) },
    )

private fun cached(point: GeoPoint): CachedPoint = CachedPoint(longitude = point.longitude, latitude = point.latitude)

private fun CachedNetwork.toNetwork(): PathNetwork =
    PathNetwork(
        paths = paths.map { AccessiblePath(it.id, line = it.line.map(CachedPoint::toPoint), remarks = it.remarks) },
        ramps = ramps.map { Ramp(id = it.id, location = it.location.toPoint()) },
    )

private fun CachedPoint.toPoint(): GeoPoint = GeoPoint(longitude = longitude, latitude = latitude)
