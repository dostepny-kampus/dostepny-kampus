/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.model.CampusBounds
import io.github.dostepnykampus.feature.map.camera.CoveredEdges
import io.github.dostepnykampus.feature.map.camera.FreeMap
import io.github.dostepnykampus.feature.map.camera.MapFrame
import io.github.dostepnykampus.feature.map.camera.frameOf

/**
 * Rozmiar mapy i to, co ją zasłania, z jednego pomiaru ekranu.
 *
 * @property size wolna część mapy w pikselach, bez arkusza z boku
 * @property end szerokość arkusza z boku w pikselach
 * @property top pasek u góry; `null`, gdy kamera czeka na pomiar
 * @property cover wysokość karty V2 od dołu
 * @property notice wysokość napisu o zmianie terenu
 */
internal data class SceneSize(val size: IntSize, val end: Int, val top: Dp?, val cover: Dp, val notice: Dp)

/**
 * Geometria mapy z jednego pomiaru: granice kamery i obszar podkładu [frame], wolna część mapy nad kartą [free]
 * i ta sama bez miejsca na napis o terenie [fit], krawędzie zasłonięte kartą [card] oraz góra [topInset] i dół
 * [bottomInset] kamery w pikselach.
 *
 * Wymagania: US1.8, US2.8, NFR-51, NFR-53, NFR-56
 */
internal data class SceneGeometry(
    val frame: MapFrame,
    val free: FreeMap,
    val fit: FreeMap,
    val card: CoveredEdges,
    val topInset: Double,
    val bottomInset: Double,
)

/**
 * Geometria mapy o rozmiarze [scene] z terenem w prostokącie [bounds]; miejsce na napis o terenie zostaje od wyboru
 * budynku [building] ([rememberNoticeReserve]).
 */
@Composable
internal fun rememberSceneGeometry(scene: SceneSize, bounds: CampusBounds?, building: String?): SceneGeometry {
    val density = LocalDensity.current
    val cover = scene.cover
    val topInset = with(density) { (scene.top ?: 0.dp).toPx() }.toDouble()
    val whole = IntSize(width = scene.size.width + scene.end, height = scene.size.height)
    val frame =
        remember(bounds, whole, density, topInset) { density.frameOf(bounds = bounds, size = whole, top = topInset) }
    val reserve = rememberNoticeReserve(building = building, notice = scene.notice)
    val free = density.freeMap(scene.size, cover)
    val endDp = with(density) { scene.end.toDp() }.value.toDouble()
    return SceneGeometry(
        frame = frame,
        free = free,
        fit = free.copy(heightDp = free.heightDp - reserve.value),
        card = CoveredEdges(bottomDp = (cover + reserve).value.toDouble(), endDp = endDp),
        topInset = topInset,
        bottomInset = with(density) { (cover + reserve).toPx() }.toDouble(),
    )
}
