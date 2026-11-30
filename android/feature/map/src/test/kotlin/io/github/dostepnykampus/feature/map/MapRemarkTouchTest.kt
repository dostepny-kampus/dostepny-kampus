/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.halfwayAlong
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.path.AccessiblePath
import io.github.dostepnykampus.core.model.path.PathNetwork
import io.github.dostepnykampus.core.model.path.Ramp
import io.github.dostepnykampus.feature.map.camera.TouchSign
import io.github.dostepnykampus.feature.map.campus.NO_SERVER
import io.github.dostepnykampus.feature.map.campus.SelectedSign
import io.github.dostepnykampus.feature.map.campus.campusMapData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Dotknięcie znaku „Uwaga na ścieżce” i czynność jego węzła TalkBack otwierają arkusz uwagi, na widoku zastępczym
 * mapy.
 *
 * Wymagania: US1.4, NFR-17, NFR-18, NFR-53
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MapRemarkTouchTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val map = TouchableMap()

    /**
     * Wiersz: V1, dotknięcie znaku uwagi → arkusz z treścią i źródłem, znak zaznaczony pinezką z podpisem „Uwaga na
     *   ścieżce” w połowie odcinka; pusta mapa zamyka arkusz i zdejmuje zaznaczenie.
     * Scenariusz: przegladanie-mapy.feature: Dotknięcie znaku uwagi na ścieżce pokazuje uwagę z danych PWr
     *
     * Wymagania: US1.4, NFR-17, NFR-21
     */
    @Test
    fun opensSheetAndClosesOnEmptyMap() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.REMARK, PATH.id) }

        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertExists()
        compose.onNodeWithText("Źródło: Politechnika Wrocławska").assertExists()
        val marked = SelectedSign(id = PATH.id, location = halfwayAlong(PATH.line), label = "Uwaga na ścieżce")
        compose.runOnIdle { assertEquals("pinezka z podpisem w połowie odcinka", marked, map.remark) }
        compose.runOnIdle { map.touchBuildings(emptyList()) }
        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertDoesNotExist()
        compose.runOnIdle { assertNull("bez zaznaczenia po zamknięciu", map.remark) }
    }

    /** Wiersz: V1, „Wstecz” przy otwartym arkuszu uwagi zamyka arkusz. Wymagania: NFR-15, NFR-53 */
    @Test
    fun closesSheetOnBack() {
        start()
        compose.runOnIdle { map.touchSign(TouchSign.REMARK, PATH.id) }
        compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertDoesNotExist()
    }

    /**
     * Wiersz: V1 z TalkBack, węzeł „Uwaga na ścieżce: Na ścieżkę wystaje krzak.” otwiera arkusz, a potem czyta się
     *   jako zaznaczony.
     *
     * Wymagania: US1.4, NFR-18, NFR-19
     */
    @Test
    fun opensSheetFromTalkBackNode() {
        start()
        compose
            .onNodeWithContentDescription("Uwaga na ścieżce: Na ścieżkę wystaje krzak.")
            .performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("Źródło: Politechnika Wrocławska").assertExists()
        compose.onNodeWithContentDescription("Zaznaczona uwaga na ścieżce: Na ścieżkę wystaje krzak.").assertExists()
    }

    /**
     * Wiersz: V1 z TalkBack, uwaga przy pochylni → węzeł „Pochylnia, uwaga: …” otwiera arkusz „Uwaga przy pochylni”,
     *   a pochylnia jest zaznaczona pinezką z tym podpisem.
     * Scenariusz (częściowo, bez mapy): przegladanie-mapy.feature: Uwaga odcinka z pochylnią stoi przy pochylni
     *
     * Wymagania: US1.4, NFR-18, NFR-19
     */
    @Test
    fun opensRampRemarkFromTalkBackNode() {
        start(ramps = listOf(RAMP))
        compose
            .onNodeWithContentDescription("Pochylnia, uwaga: Na ścieżkę wystaje krzak.")
            .performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("Uwaga przy pochylni").assertExists()
        val marked = SelectedSign(id = PATH.id, location = RAMP.location, label = "Uwaga przy pochylni")
        compose.runOnIdle { assertEquals("pinezka z podpisem na pochylni", marked, map.remark) }
    }

    private fun start(ramps: List<Ramp> = emptyList()) {
        val network = PathNetwork(paths = listOf(PATH), ramps = ramps)
        val viewModel =
            CampusMapViewModel(
                repository = unitSquareCatalog("C-13"),
                networkStatus = { flowOf(true) },
                mapListChoice = TestMapListChoice(),
                computeContext = UnconfinedTestDispatcher(),
                geometry = ::campusMapData,
                server = NO_SERVER.copy(paths = { network }),
            )
        compose.setContent {
            val state by viewModel.uiState.collectAsState()
            DostepnyKampusTheme {
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = map.view,
                )
            }
        }
        compose.waitUntil { viewModel.uiState.value.pathRemarks.isNotEmpty() }
        compose.waitForIdle()
    }

    private companion object {
        val PATH =
            AccessiblePath(
                id = "s-1",
                line = listOf(GeoPoint(longitude = 0.2, latitude = 0.2), GeoPoint(longitude = 0.4, latitude = 0.2)),
                remarks = "Na ścieżkę wystaje krzak",
            )
        val RAMP = Ramp(id = "p-1", location = GeoPoint(longitude = 0.3, latitude = 0.2))
    }
}
