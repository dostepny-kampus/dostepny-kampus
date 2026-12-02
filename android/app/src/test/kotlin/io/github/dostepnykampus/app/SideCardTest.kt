/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.app.navigation.AppNavigator
import io.github.dostepnykampus.app.navigation.AppScreen
import io.github.dostepnykampus.app.navigation.MapScreen
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import io.github.dostepnykampus.feature.map.campus.CampusMapData
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SHOW_ON_MAP = "Pokaż budynek na mapie"

private const val CLOSE = "Zamknij"

private const val WIDTH_HANDLE = "Szerokość karty"

private const val LEGEND = "Legenda i źródła mapy"

private const val AREA = "Zmień teren"

private val ExpandedLeftMax = 200.dp

private val StatusBar = 48.dp

private const val DRAG_PX = 400f

private val ZoomIn = hasContentDescription("Powiększ")

private val Portrait = DpSize(width = 360.dp, height = 800.dp)

private val Landscape = DpSize(width = 800.dp, height = 360.dp)

/**
 * Karta V2 z boku mapy w szerokim oknie, gdy obok zostaje co najmniej 320 dp mapy, np. w telefonie w poziomie: jedna
 * wysokość, treść karty rozwiniętej bez „Pokaż budynek na mapie”, mapa obok z przyciskami, bez wiersza nagłówka V1.
 * Natywnej mapy MapLibre w testach JVM nie ma: zamiast niej jest tło lądu z palety mapy.
 *
 * Wymagania: NFR-51, NFR-22, US2.8
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class SideCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var navigator: AppNavigator? = null
    private var maps = 0
    private var cards = 0
    private val mapSizes = mutableListOf<IntSize>()
    private val landOnly =
        CampusMapView { _: CampusMapData, _, _, _, _, _, _, _, _, modifier: Modifier ->
            DisposableEffect(Unit) {
                maps++
                onDispose {}
            }
            Box(
                modifier =
                    modifier
                        .fillMaxSize()
                        .background(DostepnyKampusTheme.mapColors.lad)
                        .onSizeChanged { mapSizes += it },
            )
        }

    /** Wiersz: okno 800 × 360 dp, wybór budynku → V2 z boku mapy, mapa z przyciskami obok, bez nagłówka V1. */
    @Test
    fun opensCardBesideMap() {
        open()

        val sheetStart = compose.onRoot().getBoundsInRoot().right - SideSheetWidth
        val close = compose.onNodeWithText(CLOSE).getBoundsInRoot()
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("„$CLOSE” karty z boku: $close", close.left >= sheetStart)
        assertTrue("przyciski mapy obok karty: $zoom", zoom.right <= sheetStart)
        compose.onNode(hasText("Pokaż listę")).assertDoesNotExist()
        compose.onNodeWithText(SHOW_ON_MAP).assertDoesNotExist()
        compose.onNodeWithContentDescription(EXPAND_HANDLE).assertDoesNotExist()
    }

    /**
     * Wiersz: okno 800 × 360 dp z paskiem stanu 48 dp, karta z boku → „Zamknij” zaczyna się pod paskiem stanu, a nie
     * pod jego ikonami. Wymagania: N2, NFR-22
     */
    @Test
    fun keepsHeaderUnderStatusBar() {
        open()
        dispatchStatusBar(compose.activity)
        compose.waitForIdle()

        val close = compose.onNodeWithText(CLOSE).getBoundsInRoot()
        assertTrue("„$CLOSE” pod paskiem stanu 48 dp: $close", close.top >= StatusBar)
    }

    /** Wiersz: „Zamknij” karty z boku → mapa wraca na całą szerokość, bez karty. */
    @Test
    fun givesMapBackOnClose() {
        open()
        compose.onNodeWithText(CLOSE).performClick()
        compose.waitForIdle()

        compose.onNodeWithText(CLOSE).assertDoesNotExist()
        val width = compose.onRoot().getBoundsInRoot().right
        val zoom = compose.onNode(ZoomIn).getBoundsInRoot()
        assertTrue("przyciski mapy przy prawej krawędzi: $zoom", zoom.right > width - SideSheetWidth + 1.dp)
    }

    /**
     * Wiersz: dotknięcie pionowego uchwytu → karta na całą szerokość mapy; drugie dotknięcie → z powrotem 360 dp przy
     * prawej krawędzi. Wymagania: N9
     */
    @Test
    fun handleTapTogglesWidth() {
        open()
        val narrowLeft = compose.onRoot().getBoundsInRoot().right - SideSheetWidth

        handle().performClick()
        compose.waitForIdle()
        assertTrue("rozwinięta na całą mapę: ${handleLeft()}", handleLeft() < ExpandedLeftMax)

        handle().performClick()
        compose.waitForIdle()
        assertEquals("zwinięta do 360 dp", narrowLeft.value, handleLeft().value, 1f)
    }

    /** Wiersz: TalkBack czyta „Szerokość karty, wąska”, akcja „Rozwiń” rozwija kartę na cały ekran. Wymagania: N9 */
    @Test
    @OptIn(ExperimentalTestApi::class)
    fun handleReadsWidthForTalkBack() {
        open()
        handle().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "wąska"))

        handle().performCustomAccessibilityActionWithLabel("Rozwiń")
        compose.waitForIdle()

        handle().assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "na cały ekran"))
    }

    /** Wiersz: przeciągnięcie uchwytu w lewo → karta staje na całej szerokości mapy. Wymagania: N9 */
    @Test
    fun handleDragExpandsCard() {
        open()

        handle().performTouchInput { swipeLeft(startX = centerX, endX = centerX - DRAG_PX) }
        compose.waitForIdle()

        assertTrue("rozwinięta przeciągnięciem: ${handleLeft()}", handleLeft() < ExpandedLeftMax)
    }

    /** Wiersz: „Wstecz” przy rozwiniętej karcie → karta wraca do 360 dp i zostaje otwarta. Wymagania: N9 */
    @Test
    fun backCollapsesExpandedCard() {
        open()
        val narrowLeft = compose.onRoot().getBoundsInRoot().right - SideSheetWidth
        handle().performClick()
        compose.waitForIdle()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText(CLOSE).assertExists()
        assertEquals("zwinięta po „Wstecz”", narrowLeft.value, handleLeft().value, 1f)
    }

    /** Zrzut V1 w poziomie z kartą V2 z boku, do porównania z makietą. Wymagania: NFR-22 */
    @Test
    fun matchesLandscapeMockup() {
        open()

        compose.onRoot().captureRoboImage()
    }

    /**
     * Zrzut karty V2 rozwiniętej na całą mapę, do porównania z makietą. Rozwija akcja uchwytu, bez warstwy dotknięcia:
     * jej gaśnięcie idzie poza zegarem testu, więc po dotknięciu zrzut bywa z szarym pasem uchwytu.
     *
     * Wymagania: N9, NFR-22
     */
    @Test
    @OptIn(ExperimentalTestApi::class)
    fun matchesExpandedMockup() {
        open()
        handle().performCustomAccessibilityActionWithLabel("Rozwiń")
        compose.waitForIdle()

        compose.onRoot().captureRoboImage()
    }

    /**
     * Wiersz: obrót z otwartą kartą A-1 z pionu w poziom i z powrotem. Karta przechodzi z dołu na bok i wraca, a mapa
     * i karta zostają te same, bez tworzenia od nowa i bez zamknięcia aplikacji.
     *
     * Wymagania: NFR-51, US2.8
     */
    @Test
    fun keepsMapAndCardAcrossRotation() {
        var size by mutableStateOf(Portrait)
        compose.setContent {
            val window = DeviceConfigurationOverride.WindowSize(size)
            DeviceConfigurationOverride(window) { DostepnyKampusTheme { Shell() } }
        }
        compose.waitForIdle()
        compose.runOnUiThread { checkNotNull(navigator).openBuilding("A-1") }
        compose.waitForIdle()

        size = Landscape
        compose.waitForIdle()
        compose.onNodeWithText(SHOW_ON_MAP).assertDoesNotExist()
        size = Portrait
        compose.waitForIdle()

        compose.onNodeWithText(CLOSE).assertExists()
        assertEquals("widok mapy utworzony raz", 1, maps)
        assertEquals("karta utworzona raz", 1, cards)
    }

    /**
     * Wiersz: okno wysokie i niskie, karta A-1, „ⓘ” i „Teren na mapie” otwierane i zamykane, obrót między oknami →
     * widok mapy powstaje raz, a jego rozmiar zmienia tylko obrót okna. Wymagania: NFR-51, NFR-53
     */
    @Test
    fun keepsMapViewThroughSheets() {
        var size by mutableStateOf(Portrait)
        compose.setContent {
            val window = DeviceConfigurationOverride.WindowSize(size)
            DeviceConfigurationOverride(window) { DostepnyKampusTheme { Shell() } }
        }
        compose.waitForIdle()

        openAndCloseSheets()
        size = Landscape
        compose.waitForIdle()
        openAndCloseSheets()
        size = Portrait
        compose.waitForIdle()

        assertEquals("widok mapy utworzony raz", 1, maps)
        assertEquals("rozmiary widoku mapy tylko z okien: $mapSizes", 2, mapSizes.distinct().size)
    }

    private fun openAndCloseSheets() {
        compose.runOnUiThread { checkNotNull(navigator).openBuilding("A-1") }
        compose.waitForIdle()
        compose.onNodeWithText(CLOSE).performClick()
        compose.waitForIdle()
        listOf(hasContentDescription(LEGEND), hasContentDescription(AREA, substring = true)).forEach { button ->
            compose.onNode(button).performClick()
            compose.waitForIdle()
            compose.onNodeWithText(CLOSE).performClick()
            compose.waitForIdle()
        }
    }

    private fun handle() = compose.onNodeWithContentDescription(WIDTH_HANDLE)

    private fun handleLeft() = handle().getBoundsInRoot().left

    private fun open() {
        compose.setContent { DostepnyKampusTheme { Shell() } }
        compose.waitForIdle()
        compose.runOnUiThread { checkNotNull(navigator).openBuilding("A-1") }
        compose.waitForIdle()
    }

    @Composable
    private fun Shell() {
        AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
            navigator = this
            if (route is MapRoute) {
                val context = LocalContext.current
                val model = remember { context.appMapViewModel(TestMapListChoice()) }
                val state by model.uiState.collectAsStateWithLifecycle()
                MapScreen(
                    focus = route.focus,
                    state = state,
                    onListChange = model::chooseList,
                    onSearch = model::search,
                    mapView = landOnly,
                )
            } else if (route is BuildingRoute) {
                DisposableEffect(Unit) {
                    cards++
                    onDispose {}
                }
                TestBuildingCard(route.symbol)
            } else {
                AppScreen(route)
            }
        }
    }
}
