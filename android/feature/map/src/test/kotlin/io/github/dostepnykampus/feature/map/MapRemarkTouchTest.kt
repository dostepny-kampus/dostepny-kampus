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
import io.github.dostepnykampus.feature.map.path.PathSigns
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Dotknięcie znaku „Uwaga na ścieżce” albo pochylni i czynność węzła TalkBack otwierają arkusz znaku, na widoku
 * zastępczym mapy.
 *
 * Wymagania: US1.4, NFR-17, NFR-18, NFR-53
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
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
     * Wiersz: V1, dotknięcie pochylni na odcinku z uwagą → arkusz „Pochylnia” z uwagą odcinka i pinezka z podpisem
     *   „Pochylnia”; odcinek nie ma osobnego węzła uwagi.
     * Scenariusz: przegladanie-mapy.feature: Dotknięcie pochylni pokazuje uwagę odcinka, na którym leży
     *
     * Wymagania: US1.4, NFR-17, NFR-21
     */
    @Test
    fun opensRampSheetWithPathRemark() {
        start(ramps = listOf(RAMP))
        compose.runOnIdle { map.touchSign(TouchSign.RAMP, RAMP.id) }

        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertExists()
        val marked = SelectedSign(id = RAMP.id, location = RAMP.location, label = "Pochylnia")
        compose.runOnIdle { assertEquals("pinezka z podpisem na pochylni", marked, map.remark) }
        compose.onNodeWithContentDescription("Uwaga na ścieżce", substring = true).assertDoesNotExist()
    }

    /**
     * Wiersz: V1 z TalkBack, węzeł „Pochylnia, uwaga: …” otwiera arkusz pochylni, a potem czyta się jako zaznaczony.
     *
     * Wymagania: US1.4, NFR-18, NFR-19
     */
    @Test
    fun opensRampSheetFromTalkBackNode() {
        start(ramps = listOf(RAMP))
        compose
            .onNodeWithContentDescription("Pochylnia, uwaga: Na ścieżkę wystaje krzak.")
            .performSemanticsAction(SemanticsActions.OnClick)

        compose.onNodeWithText("Źródło: Politechnika Wrocławska").assertExists()
        compose.onNodeWithContentDescription("Zaznaczona pochylnia, uwaga: Na ścieżkę wystaje krzak.").assertExists()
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
        val ui = viewModel.uiState
        compose.waitUntil { ui.value.pathSigns != PathSigns() }
        compose.waitForIdle()
    }

    private companion object {
        val PATH =
            AccessiblePath(
                id = "s-1",
                line = listOf(GeoPoint(longitude = 0.2, latitude = 0.2), GeoPoint(longitude = 0.4, latitude = 0.2)),
                remarks = "Na ścieżkę wystaje krzak",
            )

        /** Pochylnia na linii odcinka [PATH]. */
        val RAMP = Ramp(id = "p-1", location = GeoPoint(longitude = 0.3, latitude = 0.2))
    }
}
