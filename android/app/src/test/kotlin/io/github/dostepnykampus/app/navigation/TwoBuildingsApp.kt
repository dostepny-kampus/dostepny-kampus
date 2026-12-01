/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.data.barrier.AcceptedBarriers
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.CampusMapUiState
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.navigation.MapRoute

/**
 * Cała aplikacja nad katalogiem [TwoBuildings] bez planów pięter, z mapą bez MapLibre: zamiast niej pusty widok,
 * który oddaje testowi zgłoszenie postoju kamery ([onIdle]) i dotknięcia konturów ([onBuildings]). Bariery na mapie
 * to [mapBarriers], a karta budynku dostaje zgłoszenia przyjęte z [accepted].
 */
internal class TwoBuildingsApp(
    private val mapBarriers: List<AcceptedBarrier> = emptyList(),
    private val accepted: AcceptedBarriers = AcceptedBarriers { emptyList() },
) {
    /** Zgłoszenie postoju kamery mapy; `null` przed pierwszym rysowaniem mapy. */
    var onIdle: ((MapCamera) -> Unit)? = null
        private set

    /** Dotknięcie konturów budynków o podanych symbolach. */
    var onBuildings: (List<String>) -> Unit = {}
        private set

    /** Model mapy V1, gdy mapa już powstała. */
    lateinit var mapModel: CampusMapViewModel
        private set

    private val fakeMap =
        CampusMapView { _, _, _, _, _, _, idle, touch, _, modifier: Modifier ->
            onIdle = idle
            onBuildings = touch
            Box(modifier)
        }

    /** Treść ekranu: powłoka aplikacji z V1 nad tym katalogiem i kartą budynku z niego. */
    @Composable
    fun Content() {
        val repo = TwoBuildings.repository()
        val server =
            MapServer(
                barriers = { mapBarriers },
                rooms = { ServerReply.Ok(emptyList()) },
                paths = { PathNetwork.EMPTY },
            )
        DostepnyKampusTheme {
            AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
                if (route is MapRoute) {
                    TestMapScreen(route = route, repo = repo, server = server, plans = NoPlans, mapView = fakeMap) {
                        mapModel = it
                    }
                } else {
                    TestOtherScreen(route = route, repo = repo, barriers = accepted)
                }
            }
        }
    }

    /** Czy mapa zgłasza postój kamery i ma już bariery z serwera. */
    fun hasMapBarriers(): Boolean = onIdle != null && mapState().barriers.isNotEmpty()

    /** Czy mapa powstała i zgłasza postój kamery. */
    fun isMapReady(): Boolean = onIdle != null && ::mapModel.isInitialized && mapState().mapData != null

    private fun mapState(): CampusMapUiState = mapModel.uiState.value

    private object NoPlans : FloorPlans {
        override suspend fun download(symbol: String): Boolean = false

        override suspend fun floors(symbol: String): FloorList? = null

        override suspend fun rooms(symbol: String, floor: String): RoomList? = null
    }
}
