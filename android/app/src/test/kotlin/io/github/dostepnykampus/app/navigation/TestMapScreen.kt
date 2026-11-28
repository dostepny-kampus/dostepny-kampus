/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import io.github.dostepnykampus.app.TestMapListChoice
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.building.ServerEntrances
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.building.BuildingCardViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.entrance.BuildingEntrancesViewModel
import io.github.dostepnykampus.feature.map.entrance.EntranceLiftViewModel
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import io.github.dostepnykampus.feature.map.plan.MapPlanViewModel
import io.github.dostepnykampus.feature.map.room.RoomCardViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/**
 * Ekran mapy V1 trasy [route] nad katalogiem [repo] i serwerem [server], z planami [plans] i widokiem mapy
 * [mapView]; bez wejść z serwera, z siecią włączoną i obliczeniami w wątku testu. Model mapy dostaje [onModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
internal fun AppNavigator.TestMapScreen(
    route: MapRoute,
    repo: BuildingCatalogRepository,
    server: MapServer,
    plans: FloorPlans,
    mapView: CampusMapView,
    onModel: (CampusMapViewModel) -> Unit,
) {
    val mapModel =
        remember {
            CampusMapViewModel(
                repository = repo,
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = server,
            ).also(onModel)
        }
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

/**
 * Ekran trasy innej niż mapa: karta budynku z katalogu [repo] i zgłoszeniami przyjętymi [barriers], a inne trasy
 * jak w aplikacji.
 */
@Composable
internal fun AppNavigator.TestOtherScreen(
    route: NavKey,
    repo: BuildingCatalogRepository,
    barriers: AcceptedBarriers = AcceptedBarriers { emptyList() },
) {
    if (route is BuildingRoute) {
        val card =
            remember(route.symbol) {
                BuildingCardViewModel(
                    symbol = route.symbol,
                    repository = repo,
                    networkStatus = { flowOf(true) },
                    acceptedBarriers = barriers,
                )
            }
        val state by card.uiState.collectAsStateWithLifecycle()
        val isOnline by card.online.collectAsStateWithLifecycle()
        BuildingCard(symbol = route.symbol, state = state, isOnline = isOnline, onRetry = card::retry)
    } else {
        AppScreen(route)
    }
}
