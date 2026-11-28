/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.dostepnykampus.app.TestMapListChoice
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerBuildings
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.entrance.BuildingEntrancesViewModel
import io.github.dostepnykampus.feature.map.entrance.EntranceLiftViewModel
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import io.github.dostepnykampus.feature.map.plan.MapPlanViewModel
import io.github.dostepnykampus.feature.map.room.RoomCardViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.coroutines.EmptyCoroutineContext

/** Dwa sąsiednie budynki testowe: A-1 z planem pięter i wejściem z OpenStreetMap oraz A-4 bez planu. */
internal object TwoBuildings {
    const val SOURCE = "Politechnika Wrocławska"
    val A1 = building(symbol = "A-1", west = 17.0615, east = 17.0623)
    val A4 = building(symbol = "A-4", west = 17.0625, east = 17.0629)
    val SERVER_BUILDINGS = ServerBuildings(source = SOURCE, buildings = listOf(A1, A4), detailed = setOf("A-1"))
    const val GEOJSON =
        """{"type":"FeatureCollection","attribution":"© OSM","features":[""" +
            """{"type":"Feature","properties":{"kind":"building","symbols":["A-1"],"osm_id":"way/a1"},""" +
            """"geometry":{"type":"Polygon","coordinates":[[[17.0615,51.1073],[17.0623,51.1073],""" +
            """[17.0623,51.1077],[17.0615,51.1077],[17.0615,51.1073]]]}},""" +
            """{"type":"Feature","properties":{"kind":"building","symbols":["A-4"],"osm_id":"way/a4"},""" +
            """"geometry":{"type":"Polygon","coordinates":[[[17.0625,51.1073],[17.0629,51.1073],""" +
            """[17.0629,51.1077],[17.0625,51.1077],[17.0625,51.1073]]]}},""" +
            """{"type":"Feature","properties":{"kind":"entrance","symbols":["A-1"],"osm_id":"node/1",""" +
            """"entrance":"main","wheelchair":"yes"},"geometry":{"type":"Point",""" +
            """"coordinates":[17.0619,51.1073]}}]}"""

    /** Katalog obu budynków z serwera i z pliku GeoJSON, bez wątku tła. */
    fun repository(): BuildingCatalogRepository =
        BuildingCatalogRepository(
            ioContext = EmptyCoroutineContext,
            listBuildings = { ServerReply.Ok(SERVER_BUILDINGS) },
            readGeoJson = { GEOJSON },
        )

    private fun building(symbol: String, west: Double, east: Double): Building {
        val pts = listOf(west to 51.1073, east to 51.1073, east to 51.1077, west to 51.1077, west to 51.1073)
        val outline = GeoPolygon(listOf(pts.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
        return Building(symbol = symbol, name = null, outline = outline)
    }
}

/** Model mapy V1 nad katalogiem [repo] i serwerem [server], z siecią włączoną i obliczeniami w wątku testu. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun testMapModel(repo: BuildingCatalogRepository, server: MapServer): CampusMapViewModel =
    CampusMapViewModel(
        repository = repo,
        networkStatus = { flowOf(true) },
        mapListChoice = TestMapListChoice(),
        computeContext = UnconfinedTestDispatcher(),
        geometry = ::campusMapData,
        server = server,
    )

/** Ekran mapy V1 trasy [route] z modelem [mapModel], planami [plans] i widokiem mapy [mapView]; bez wejść z serwera. */
@Composable
internal fun TestMapScreen(
    route: MapRoute,
    mapModel: CampusMapViewModel,
    repo: BuildingCatalogRepository,
    plans: FloorPlans,
    mapView: CampusMapView,
) {
    val entrances = remember { ServerEntrances { emptyList() } }
    val barriers = remember { AcceptedBarriers { emptyList() } }
    val planModel =
        remember { MapPlanViewModel(repository = repo, plans = plans, entrances = entrances, barriers = barriers) }
    val entrModel = remember { BuildingEntrancesViewModel(entrances) }
    val liftModel = remember { EntranceLiftViewModel(plans) }
    val roomModel = remember { RoomCardViewModel(plans = plans, entrances = entrances, barriers = barriers) }
    HiltMapScreen(
        focus = route.focus,
        viewModel = mapModel,
        planViewModel = planModel,
        entrancesViewModel = entrModel,
        liftViewModel = liftModel,
        mapView = mapView,
        roomViewModel = roomModel,
    )
}
