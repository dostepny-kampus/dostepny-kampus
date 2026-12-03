/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.camera

import io.github.dostepnykampus.core.map.camera.FreeMap
import io.github.dostepnykampus.core.map.camera.MapCamera
import io.github.dostepnykampus.core.map.camera.MapLimits
import io.github.dostepnykampus.core.map.camera.centered
import io.github.dostepnykampus.core.map.camera.fitted
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.style.Basemap

/**
 * Widok na [outline] jak w [fitted], po podniesieniu powiększenia do najmniejszego dla terenu [area] (`null`: dla
 * granic [limits]). Podniesione powiększenie wyśrodkowuje [outline] na całej wolnej części, bo pas przycisków nie
 * zostawia wtedy dość miejsca obok.
 *
 * Wymagania: US1.7, BR-G5
 */
internal fun landed(
    outline: CampusBounds,
    free: FreeMap,
    maxZoom: Double,
    limits: MapLimits?,
    area: CampusBounds?,
): MapCamera {
    val fit = fitted(outline = outline, free = free, maxZoom = maxZoom)
    val next = limits?.run { MapLimits(bounds = area ?: bounds, widthDp = widthDp, heightDp = heightDp) }
    val zoom = next?.run { clamp(fit, viewWidthDp = free.widthDp, viewHeightDp = free.heightDp).zoom } ?: fit.zoom
    return centered(outline = outline, zoom = zoom, free = if (zoom > fit.zoom) free.copy(endDp = 0.0) else free)
}

private const val BASEMAP_ZOOM_MARGIN = 0.5

/**
 * Podkład terenu od pół poziomu poniżej [MapLimits.minZoom]. Przelot na inny teren oddala mapę bardziej, więc
 * w jego środku podkładu nie ma, a przy zejściu do celu wraca.
 *
 * Wymagania: NFR-39
 */
internal val MapLimits.basemap: Basemap get() = Basemap(minZoom = minZoom - BASEMAP_ZOOM_MARGIN)
