/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.app.AppShell
import io.github.dostepnykampus.app.TestRoles
import io.github.dostepnykampus.core.data.room.FloorPlans
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.building.FloorList
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.room.RoomList
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.camera.MapCamera
import io.github.dostepnykampus.feature.map.campus.MapServer
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Wybór budynku w arkuszu „Który budynek?” w szerokim oknie otwiera kartę V2 z boku w węższej szerokości, jak
 * dotknięcie konturu.
 *
 * Wymagania: N9, US2, US2.8
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class ChoiceSideCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var onIdle: ((MapCamera) -> Unit)? = null
    private var onBuildings: (List<String>) -> Unit = {}
    private lateinit var mapModel: CampusMapViewModel
    private val fakeMap =
        CampusMapView { _, _, _, _, _, _, idle, touch, _, modifier: Modifier ->
            onIdle = idle
            onBuildings = touch
            Box(modifier)
        }

    /**
     * Wiersz: okno 800 × 360 dp, dotknięcie obok konturów A-1 i A-4, „Budynek A-1” w „Który budynek?” → karta A-1
     * z boku, uchwyt „Szerokość karty, wąska”.
     *
     * Wymagania: N9, US2.8
     */
    @Test
    fun opensNarrowCardFromChoice() {
        startApp()
        compose.runOnUiThread { onBuildings(listOf("A-1", "A-4")) }
        compose.waitForIdle()
        compose.onNodeWithText("Który budynek?").assertExists("arkusz wyboru budynku")

        compose.onNodeWithContentDescription("Budynek A-1").performClick()
        compose.waitUntil("karta A-1 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose
            .onNode(widthHandle())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "wąska"))
    }

    /**
     * Wiersz: okno 800 × 360 dp, karta A-1 z boku, dotknięcie obok konturów A-1 i A-4, „Budynek A-4” → karta A-4
     * z boku, uchwyt „Szerokość karty, wąska”.
     *
     * Wymagania: N9, US2.8
     */
    @Test
    fun opensNarrowCardFromChoiceOverCard() {
        startApp()
        compose.runOnUiThread { onBuildings(listOf("A-1")) }
        compose.waitUntil("karta A-1 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()
        compose.runOnUiThread { onBuildings(listOf("A-1", "A-4")) }
        compose.waitForIdle()
        compose.onNodeWithText("Który budynek?").assertExists("arkusz wyboru budynku nad kartą A-1")

        compose.onNodeWithContentDescription("Budynek A-4").performClick()
        compose.waitUntil("karta A-4 z boku", timeoutMillis = WAIT_MS) {
            compose.onAllNodes(widthHandle()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitForIdle()

        compose.onNodeWithText("Który budynek?").assertDoesNotExist()
        compose
            .onNode(widthHandle())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "wąska"))
    }

    private fun widthHandle(): SemanticsMatcher =
        SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Szerokość karty"))

    private fun startApp() {
        val repo = TwoBuildings.repository()
        val server =
            MapServer(
                barriers = { emptyList() },
                rooms = { ServerReply.Ok(emptyList()) },
                paths = { PathNetwork.EMPTY },
            )
        compose.setContent {
            DostepnyKampusTheme {
                AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
                    if (route is MapRoute) {
                        TestMapScreen(route = route, repo = repo, server = server, plans = NoPlans, mapView = fakeMap) {
                            mapModel = it
                        }
                    } else {
                        TestOtherScreen(route = route, repo = repo)
                    }
                }
            }
        }
        compose.waitUntil("widok mapy gotowy", timeoutMillis = WAIT_MS) {
            onIdle != null && mapModel.uiState.value.mapData != null
        }
        compose.waitForIdle()
    }

    private object NoPlans : FloorPlans {
        override suspend fun download(symbol: String): Boolean = false

        override suspend fun floors(symbol: String): FloorList? = null

        override suspend fun rooms(symbol: String, floor: String): RoomList? = null
    }

    private companion object {
        const val WAIT_MS = 5_000L
    }
}
