/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.plans

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.dostepnykampus.app.EXPAND_HANDLE
import io.github.dostepnykampus.app.navigation.BuildingCard
import io.github.dostepnykampus.app.openCardOverMap
import io.github.dostepnykampus.core.data.building.BuildingCatalogRepository
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerBuildings
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.building.BuildingCardViewModel
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Import planów pięter pięciu budynków szczegółowych z uszkodzonymi danymi B-1 i karta B-1 po imporcie.
 *
 * Wymagania: US16.2, BR-G3, NFR-48
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class DamagedPlansCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Import z uszkodzonym B-1 zostawia plany pozostałych, a karta B-1 pokazuje napis o braku planu.
     * Scenariusz: budynki-bez-szczegolow.feature: Budynek z uszkodzonymi danymi planów działa jako budynek podstawowy
     */
    @Test
    fun showsDamagedBuildingAsBasic() {
        val plans = ImportedPlans(damaged = setOf("B-1"))
        val report = runBlocking { plans.importAll(SYMBOLS) }
        val withPlans = runBlocking { SYMBOLS.filter { plans.floors(it) != null } }
        assertEquals("raport importu wskazuje uszkodzony budynek", listOf("B-1"), report.failed)
        assertEquals("budynki z planami pięter", listOf("A-1", "C-13", "D-1", "D-2"), withPlans)

        compose.openCardOverMap {
            val card = remember { cardOf(symbol = "B-1", plans = plans) }
            val state by card.uiState.collectAsStateWithLifecycle()
            BuildingCard(symbol = "B-1", state = state, isOnline = true, onRetry = card::retry)
        }
        compose.onNodeWithContentDescription(EXPAND_HANDLE).performClick()
        compose.waitUntil(WAIT_MS) { compose.onAllNodesWithText(NO_PLAN).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(NO_PLAN).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Parter").assertDoesNotExist()
    }

    private fun cardOf(symbol: String, plans: FloorPlans): BuildingCardViewModel =
        BuildingCardViewModel(symbol = symbol, repository = REPOSITORY, networkStatus = { flowOf(true) }, plans = plans)

    private class ImportedPlans(private val damaged: Set<String>) : FloorPlans {
        private val stored = mutableSetOf<String>()
        private val lost = mutableSetOf<String>()

        override suspend fun download(symbol: String): Boolean {
            val isReadable = symbol !in damaged
            (if (isReadable) stored else lost) += symbol
            return isReadable
        }

        override suspend fun isDamaged(symbol: String): Boolean = symbol in lost

        override suspend fun floors(symbol: String): FloorList? =
            FloorList(source = SOURCE, floors = listOf(Floor(id = "P0", label = "Parter", order = 0)))
                .takeIf { symbol in stored }

        override suspend fun rooms(symbol: String, floor: String): RoomList? = null
    }

    private companion object {
        const val WAIT_MS = 5_000L
        const val SOURCE = "Politechnika Wrocławska"
        const val NO_PLAN = "Nie mamy planu pięter tego budynku."
        const val GEOJSON = """{"type":"FeatureCollection","attribution":"© OSM","features":[]}"""
        val SYMBOLS = listOf("A-1", "B-1", "C-13", "D-1", "D-2")
        val SERVER_BUILDINGS =
            ServerBuildings(
                source = SOURCE,
                buildings = SYMBOLS.mapIndexed { index, symbol -> building(symbol = symbol, west = index * 0.002) },
                detailed = SYMBOLS.toSet(),
            )
        val REPOSITORY =
            BuildingCatalogRepository(
                ioContext = EmptyCoroutineContext,
                listBuildings = { ServerReply.Ok(SERVER_BUILDINGS) },
                readGeoJson = { GEOJSON },
            )

        fun building(symbol: String, west: Double): Building {
            val east = west + 0.001
            val ring = listOf(west to 0.0, east to 0.0, east to 0.001, west to 0.001, west to 0.0)
            val outline = GeoPolygon(listOf(ring.map { (lon, lat) -> GeoPoint(longitude = lon, latitude = lat) }))
            return Building(symbol = symbol, name = null, outline = outline)
        }
    }
}
