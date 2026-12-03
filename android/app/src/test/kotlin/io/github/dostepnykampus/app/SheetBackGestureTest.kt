/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsCompat.Type
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import io.github.dostepnykampus.app.navigation.sheet.SheetSceneStrategy
import io.github.dostepnykampus.app.navigation.sheet.isExpanded
import io.github.dostepnykampus.app.navigation.sheet.sceneStrategies
import io.github.dostepnykampus.app.navigation.sheet.sheetBackOffset
import io.github.dostepnykampus.core.designsystem.CeleDotyku
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val MIDWAY_MILLIS = 150L
private const val SLIDE_STEP_MILLIS = 64L

/** ViewModel V1: ten sam obiekt po geście znaczy ten sam stan mapy. */
private class MapModel : ViewModel()

/** Arkusz V2 nad V1 przy przewidywanym geście „Wstecz”: gest z dyspozytora zdarzeń, zegar Compose zatrzymany. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SheetBackGestureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()
    private val models = mutableSetOf<ViewModel>()
    private val gesture = DirectNavigationEventInput()
    private var cardExtra by mutableStateOf(0.dp)

    @Composable
    private fun Shell() {
        AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) { route ->
            if (route is MapRoute) {
                models += viewModel { MapModel() }
                val map = Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.Green, Color.Blue)))
                Text(text = "A-1", modifier = map.clickable { openBuilding(symbol = "A-1") })
            } else {
                Column {
                    Text(text = "karta")
                    Spacer(Modifier.height(cardExtra))
                }
            }
        }
    }

    private fun openSheet(isExpanded: Boolean) {
        compose.onNodeWithText("A-1").performClick()
        if (isExpanded) compose.onNode(sheetHandle(isExpanded = false)).performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
    }

    private fun sheetTop(moment: String): Dp {
        val handle = hasContentDescription(EXPAND_HANDLE)
        return compose
            .onNode(handle)
            .assertExists("arkusz V2 $moment")
            .getUnclippedBoundsInRoot()
            .top
    }

    private fun move(progress: Float) {
        val event = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = progress)
        compose.runOnUiThread {
            if (progress == 0f) compose.activity.navigationEventDispatcher.addInput(gesture)
            if (progress == 0f) gesture.backStarted(event) else gesture.backProgressed(event)
        }
        compose.mainClock.advanceTimeBy(MIDWAY_MILLIS * 4)
    }

    private fun finish(event: DirectNavigationEventInput.() -> Unit, midway: () -> Unit = {}) {
        compose.runOnUiThread { gesture.event() }
        compose.mainClock.advanceTimeBy(MIDWAY_MILLIS)
        midway()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    private fun mapBand(): IntArray {
        val screen = compose.onRoot().captureToImage().asAndroidBitmap()
        val rows = with(compose.density) { 300.dp.roundToPx() }
        return IntArray(screen.width * rows).also { screen.getPixels(it, 0, screen.width, 0, 0, screen.width, rows) }
    }

    private fun checkCancel(isExpanded: Boolean) {
        compose.setContent { Shell() }
        openSheet(isExpanded)
        val before = sheetTop("przed gestem")
        move(0f)
        move(0.2f)
        val first = sheetTop("przy postępie 0,2") - before
        move(0.6f)
        val second = sheetTop("przy postępie 0,6") - before
        assertTrue("arkusz V2 niżej przy postępie 0,2: $first", first > 0.dp)
        assertEquals("przy 0,6 trzy razy dalej niż przy 0,2", first.value * 3, second.value, 1f)
        finish({ backCancelled() })
        assertEquals("góra arkusza po anulowaniu", before.value, sheetTop("po anulowaniu").value, 1f)
    }

    /**
     * Wiersz: mała karta, gest „Wstecz” 0,6 i anulowanie → arkusz w dół, potem znów mała karta, V2 zostaje.
     *
     * Wymagania: US2
     */
    @Test
    fun keepsHalfSheetOnCancel() = checkCancel(isExpanded = false)

    /**
     * Wiersz: V2 rozwinięte, gest „Wstecz” 0,6 i anulowanie → arkusz w dół, potem znów rozwinięty, V2 zostaje.
     *
     * Wymagania: US2
     */
    @Test
    fun keepsFullSheetOnCancel() = checkCancel(isExpanded = true)

    /**
     * Wiersz: V2, gest „Wstecz” 0,5 i zakończenie → mapa V1 nad arkuszem nie przenika i nie blaknie;
     * V2 zdjęte z historii, V1 z tym samym ViewModel; kolejne „Wstecz” zamyka aplikację.
     *
     * Wymagania: US2, US1.1, NFR-15
     */
    @Test
    fun closesCardOnGesture() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        val before = mapBand()
        move(0f)
        move(0.5f)
        assertArrayEquals("mapa V1 przy postępie 0,5", before, mapBand())
        finish({ backCompleted() }) { assertArrayEquals("mapa V1 w trakcie zamykania", before, mapBand()) }
        assertArrayEquals("mapa V1 po zakończeniu gestu", before, mapBand())
        compose.onNodeWithText("karta").assertDoesNotExist()
        assertEquals("ViewModel V1 po geście", 1, models.size)
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        assertTrue("„Wstecz” na V1 zamyka aplikację", compose.activity.isFinishing)
    }

    /** Wiersz: V1, dotknięcie konturu → V2, „Wstecz” przyciskiem → V1: mapa nie miga. Wymagania: US2 */
    @Test
    fun keepsMapOnOpenAndClose() {
        compose.setContent { Shell() }
        val before = mapBand()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("A-1").performClick()
        compose.mainClock.advanceTimeBy(MIDWAY_MILLIS)
        assertArrayEquals("mapa V1 przy otwieraniu V2", before, mapBand())
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.mainClock.advanceTimeBy(MIDWAY_MILLIS)
        assertArrayEquals("mapa V1 przy zamykaniu V2", before, mapBand())
    }

    /** Wiersz: V2 rozwinięte, odtworzenie aktywności → arkusz dalej rozwinięty. Wymagania: NFR-22 */
    @Test
    fun restoresFullSheet() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Shell() }
        openSheet(isExpanded = true)
        compose.mainClock.autoAdvance = true
        restoration.emulateSavedInstanceStateRestore()
        compose.onNode(sheetHandle(isExpanded = true)).assertExists("arkusz V2 rozwinięty po odtworzeniu")
    }

    private fun mapBottom(): Dp = compose.onNodeWithText("A-1").getUnclippedBoundsInRoot().bottom

    private fun pressBack() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    private fun checkClosed() {
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("karta").assertDoesNotExist()
        assertEquals("ViewModel V1 po zamknięciu V2", 1, models.size)
        pressBack()
        assertTrue("„Wstecz” na V1 zamyka aplikację", compose.activity.isFinishing)
    }

    private fun checkSlideOut(isExpanded: Boolean) {
        compose.setContent { Shell() }
        openSheet(isExpanded)
        val bottom = mapBottom()
        move(0f)
        move(0.4f)
        val start = sheetTop("przy postępie 0,4")
        compose.runOnUiThread { gesture.backCompleted() }
        compose.mainClock.advanceTimeByFrame()
        val first = sheetTop("na początku dojazdu")
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        val midway = sheetTop("w trakcie dojazdu")
        compose.onNodeWithText("karta").assertExists("V2 w historii w trakcie dojazdu")
        assertTrue("dojazd od postępu 0,4, nie wyżej: $first < $start", first >= start - 1.dp)
        assertTrue("w trakcie dojazdu niżej niż przy 0,4: $midway, $start", midway > start + 1.dp)
        assertTrue("w trakcie dojazdu arkusz widoczny: $midway, dół $bottom", midway < bottom)
        checkClosed()
    }

    /**
     * Wiersz: mała karta, gest „Wstecz” 0,4 i zakończenie → arkusz dojeżdża w dół, potem V2 zdjęte z historii,
     * V1 z tym samym ViewModel.
     *
     * Wymagania: US1.1
     */
    @Test
    fun slidesHalfSheetOut() = checkSlideOut(isExpanded = false)

    /**
     * Wiersz: pełny ekran po małej karcie, „Wstecz” przyciskiem albo gestem → znowu mała karta, V2 zostaje;
     * z małej karty „Wstecz” → V1.
     * Scenariusz: przegladanie-mapy.feature: „Wstecz” zwija rozwiniętą kartę budynku do niskiej
     *
     * Wymagania: NFR-15, US2.8
     */
    @Test
    fun collapsesFullOnBack() {
        compose.setContent { Shell() }
        openSheet(isExpanded = true)
        compose.mainClock.autoAdvance = true
        pressBack()
        compose.onNode(sheetHandle(isExpanded = false)).assertExists("mała karta po „Wstecz” przyciskiem")
        compose.onNode(sheetHandle(isExpanded = false)).performClick()
        compose.mainClock.autoAdvance = false
        move(0f)
        move(0.4f)
        finish({ backCompleted() })
        compose.onNode(sheetHandle(isExpanded = false)).assertExists("mała karta po geście „Wstecz”")
        pressBack()
        checkClosed()
    }

    /**
     * Wiersz: mała karta, przeciągnięcie uchwytu w górę poza uchwyt → rozwinięta karta do góry ekranu, także krótka.
     *
     * Wymagania: US2.8, NFR-53
     */
    @Test
    fun expandsOnHandleDrag() {
        compose.setContent { Shell() }
        compose.onNodeWithText("A-1").performClick()
        compose.onNode(sheetHandle(isExpanded = false)).performTouchInput {
            down(center)
            repeat(times = 10) { moveBy(Offset(x = 0f, y = -60f)) }
            up()
        }
        compose.onNode(sheetHandle(isExpanded = true)).assertExists("rozwinięta karta po przeciągnięciu")
        val top = sheetTop("po przeciągnięciu")
        assertEquals("krótka treść też do góry ekranu", 0f, top.value, 1f)
    }

    private fun checkSlideBack(isExpanded: Boolean) {
        compose.setContent { Shell() }
        openSheet(isExpanded)
        val before = sheetTop("przed gestem")
        move(0f)
        move(0.6f)
        val start = sheetTop("przy postępie 0,6")
        compose.runOnUiThread { gesture.backCancelled() }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        val midway = sheetTop("w trakcie powrotu")
        assertTrue("w trakcie powrotu wyżej niż przy 0,6: $midway, $start", midway < start - 1.dp)
        assertTrue("w trakcie powrotu niżej niż przed gestem: $midway, $before", midway > before + 1.dp)
        compose.mainClock.autoAdvance = true
        assertEquals("góra arkusza po powrocie", before.value, sheetTop("po powrocie").value, 1f)
        compose.onNode(sheetHandle(isExpanded)).assertExists("rozwinięcie arkusza po anulowaniu")
    }

    /**
     * Wiersz: mała karta, gest „Wstecz” 0,6 i anulowanie → arkusz wraca płynnie na miejsce, V2 zostaje.
     *
     * Wymagania: US2
     */
    @Test
    fun slidesHalfSheetBack() = checkSlideBack(isExpanded = false)

    /**
     * Wiersz: V2 rozwinięte, gest „Wstecz” 0,6 i anulowanie → arkusz wraca płynnie i zostaje rozwinięty.
     *
     * Wymagania: US2
     */
    @Test
    fun slidesFullSheetBack() = checkSlideBack(isExpanded = true)

    /**
     * Wiersz: mała karta, „Wstecz” przyciskiem, bez gestu → arkusz dojeżdża w dół, potem V2 zdjęte z historii.
     *
     * Wymagania: US1.1
     */
    @Test
    fun slidesOutOnBackButton() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        val bottom = mapBottom()
        val before = sheetTop("przed „Wstecz”")
        pressBack()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        val midway = sheetTop("w trakcie dojazdu po „Wstecz”")
        assertTrue("w trakcie dojazdu niżej niż przed „Wstecz”: $midway, $before", midway > before + 1.dp)
        assertTrue("w trakcie dojazdu arkusz widoczny: $midway, dół $bottom", midway < bottom)
        checkClosed()
    }

    /** Wiersz: mała karta, gest „Wstecz” 0,2 → 0,6 → arkusz od razu tam, gdzie palec, bez animacji. Wymagania: US2 */
    @Test
    fun followsFinger() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        val before = sheetTop("przed gestem")
        val height = mapBottom() - before
        move(0f)
        move(0.2f)
        val event = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0.6f)
        compose.runOnUiThread { gesture.backProgressed(event) }
        compose.mainClock.advanceTimeByFrame()
        val offset = sheetTop("tuż po postępie 0,6") - before
        assertEquals("przy 0,6 od razu", sheetBackOffset(progress = 0.6f, height = height).value, offset.value, 1f)
    }

    /**
     * Wiersz: V2, drugie „Wstecz” w trakcie dojazdu arkusza → V2 zdjęte z historii raz, V1 zostaje.
     *
     * Wymagania: US1.1
     */
    @Test
    fun closesOnceOnSecondBack() {
        var backs = 0
        compose.setContent {
            NavDisplay(
                backStack = listOf<NavKey>(MapRoute(), BuildingRoute(symbol = "A-1")),
                onBack = { backs++ },
                sceneStrategies = listOf(SheetSceneStrategy(MapMotion())),
            ) { route: NavKey ->
                NavEntry(key = route, metadata = SheetSceneStrategy.metadata(route)) { Text(text = "$route") }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        pressBack()
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        pressBack()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("zdjęcia V2 z historii po dwóch „Wstecz”", 1, backs)
    }

    /**
     * Wiersz: mała karta, „Wstecz” przyciskiem, w trakcie dojazdu początek gestu → arkusz dojeżdża do końca,
     * V2 zdjęte z historii.
     *
     * Wymagania: US1.1
     */
    @Test
    fun handlesGestureWhileClosing() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        pressBack()
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        val event = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0f)
        compose.runOnUiThread {
            compose.activity.navigationEventDispatcher.addInput(gesture)
            gesture.backStarted(event)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("karta").assertDoesNotExist()
    }

    /**
     * Wiersz: V2 zamknięte po dojeździe, ponowne otwarcie tego samego budynku → arkusz na swoim miejscu
     * i znów idzie za gestem „Wstecz”.
     *
     * Wymagania: US1.1, US2
     */
    @Test
    fun reopensAfterSlideOut() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        val before = sheetTop("przed zamknięciem")
        pressBack()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        openSheet(isExpanded = false)
        assertEquals("góra ponownie otwartego V2", before.value, sheetTop("po ponownym otwarciu").value, 1f)
        move(0f)
        move(0.5f)
        val moved = sheetTop("ponownie otwarte przy postępie 0,5")
        assertTrue("ponownie otwarte V2 idzie za gestem: $moved, $before", moved > before + 1.dp)
    }

    /**
     * Wiersz: mała karta, postęp 0,6 i anulowanie w tej samej klatce → arkusz wraca płynnie od 0,6, nie skokiem.
     *
     * Wymagania: US2
     */
    @Test
    fun slidesOnSameFrameCancel() {
        compose.setContent { Shell() }
        openSheet(isExpanded = false)
        val before = sheetTop("przed gestem")
        move(0f)
        val event = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = 0.6f)
        compose.runOnUiThread {
            gesture.backProgressed(event)
            gesture.backCancelled()
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(SLIDE_STEP_MILLIS)
        val midway = sheetTop("w trakcie powrotu od 0,6")
        assertTrue("w trakcie powrotu niżej niż przed gestem: $midway, $before", midway > before + 1.dp)
    }

    /**
     * Wiersz: pasek stanu 24 px → uchwyt długiej karty rozwiniętej pod paskiem stanu, niskiej przy górze arkusza.
     *
     * Wymagania: NFR-52
     */
    @Test
    fun keepsSheetBelowStatusBar() {
        compose.setContent { Shell() }
        val bars = WindowInsetsCompat.Builder().setInsets(Type.statusBars(), Insets.of(0, 24, 0, 0)).build()
        val view = compose.activity.findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(view, bars) }
        val top = compose.onNodeWithText("A-1").getUnclippedBoundsInRoot().top
        openSheet(isExpanded = false)
        val card = compose.onNodeWithText("karta").getUnclippedBoundsInRoot()
        val compact = mapBottom() - CeleDotyku.minimum - (card.bottom - card.top)
        assertEquals("uchwyt małej karty przy górze arkusza", compact.value, sheetTop("niska").value, 1f)
        compose.mainClock.autoAdvance = true
        cardExtra = 1000.dp
        compose.waitForIdle()
        compose.onNode(hasContentDescription(EXPAND_HANDLE)).performClick()
        val belowStatusBar = top + with(compose.density) { 24.toDp() }
        assertEquals("uchwyt rozwiniętego V2 pod paskiem stanu", belowStatusBar.value, sheetTop("cały ekran").value, 1f)
    }
}
