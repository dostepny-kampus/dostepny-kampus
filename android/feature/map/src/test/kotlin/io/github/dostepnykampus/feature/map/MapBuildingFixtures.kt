/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.map.camera.CameraTransition
import io.github.dostepnykampus.core.map.camera.MapInset
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.campus.SelectedSign
import kotlin.coroutines.EmptyCoroutineContext

internal fun unitSquareBuilding(symbol: String): Building {
    val corners = listOf(0.0 to 0.0, 1.0 to 0.0, 1.0 to 1.0, 0.0 to 0.0)
    val outline = GeoPolygon(listOf(corners.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
    return Building(symbol = symbol, name = "Budynek testowy", outline = outline)
}

internal fun unitSquareCatalog(symbol: String, entrances: List<String> = emptyList()): BuildingCatalogRepository =
    BuildingCatalogRepository(ioContext = EmptyCoroutineContext) {
        val building =
            """{"type":"Feature","properties":{"kind":"building","symbols":["$symbol"],"osm_id":"way/1"},""" +
                """"geometry":{"type":"Polygon","coordinates":[[[0,0],[1,0],[1,1],[0,0]]]}}"""
        val features = (listOf(building) + entrances).joinToString(separator = ",")
        """{"type":"FeatureCollection","attribution":"© OpenStreetMap contributors","features":[$features]}"""
    }

/** Obiekt GeoJSON wejścia [id] budynku [symbol] w punkcie (0, 0) z polami OpenStreetMap [tags]. */
internal fun entranceFeature(symbol: String, id: String, tags: String): String =
    """{"type":"Feature","properties":{"kind":"entrance","symbols":["$symbol"],"osm_id":"$id",$tags},""" +
        """"geometry":{"type":"Point","coordinates":[0,0]}}"""

/**
 * Widok zastępczy mapy [view]: budynek [selected], wejście z pinezką [pinned], znak planu z pinezką [planSign],
 * zaznaczona uwaga na ścieżce [remark],
 * ruch [camera] z historią ruchów [moves], dotknięcia [touchBuildings], [touchSign] i kolejne rozmiary widoku [sizes].
 */
internal class TouchableMap {
    var selected: String? = null
        private set
    var pinned: String? = null
        private set
    var planSign: String? = null
        private set
    var remark: SelectedSign? = null
        private set
    var camera: Pair<CameraTransition, MapInset>? = null
        private set
    val moves = mutableListOf<Pair<CameraTransition, MapInset>>()
    var touchSign: (TouchSign, String) -> Unit = { _, _ -> }
        private set
    var touchBuildings: (List<String>) -> Unit = {}
        private set
    val sizes = mutableListOf<IntSize>()
    val view =
        CampusMapView {
            _: CampusMapData,
            selection,
            move,
            inset,
            _,
            _,
            _,
            onBuildingsTouch,
            onSignTouch,
            modifier: Modifier,
            ->
            selected = selection.building
            pinned = selection.entrance?.id
            planSign = selection.planSign?.id
            remark = selection.pathSign
            camera = move to inset
            moves += move to inset
            touchBuildings = onBuildingsTouch
            touchSign = onSignTouch
            Box(modifier.fillMaxSize().onSizeChanged { sizes += it })
        }
}
