/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.location.GnssSystem
import io.github.dostepnykampus.core.location.PositionAverage
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.capture.navigation.ReportFormRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

/** Napisy C1 z makiety „zespół w terenie” dla każdego stanu pomiaru. Wymagania: US6.1, NFR-2, NFR-18, NFR-23 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class MeasureScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val average = PositionAverage(GeoPoint(longitude = 17.06, latitude = 51.11), 0.8, fixCount = 30)
    private val satellites = mapOf(GnssSystem.GPS to 7, GnssSystem.GALILEO to 5, GnssSystem.GLONASS to 4)

    private val next = mutableListOf<ReportFormRoute>()

    private fun show(state: MeasureUiState, onRepeat: () -> Unit = {}) {
        compose.setContent {
            DostepnyKampusTheme {
                MeasureContent(state = state, onRepeat = onRepeat, onBack = {}, onNext = { next.add(it) })
            }
        }
    }

    /** Wiersz: C1, szukanie satelitów → komunikat i „Powtórz pomiar” jako czynność główna, PW-9. Wymagania: NFR-1 */
    @Test
    fun showsSearchingMessage() {
        var repeats = 0
        show(MeasureUiState.Searching, onRepeat = { repeats++ })
        compose.onNodeWithText("Szukamy satelitów", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Powtórz pomiar").performClick()
        assertEquals(1, repeats)
    }

    /**
     * Wiersz: C1, pomiar trwa → „Pomiar: zostało 12 s”, „Dokładność: 0,8 m (szacunek)”, satelity tekstem.
     *
     * Wymagania: US6.1, NFR-2
     */
    @Test
    fun showsMeasuringTexts() {
        show(MeasureUiState.Measuring(remainingSeconds = 12, average = average, satellites = satellites))
        compose
            .onNodeWithText("Pomiar: zostało 12 s")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Dokładność: 0,8 m (szacunek)").assertIsDisplayed()
        compose.onNodeWithText("Satelity: GPS 7, Galileo 5, GLONASS 4").assertIsDisplayed()
    }

    /** Wiersz: C1, po pomiarze → „Pomiar zakończony” z dokładnością i satelitami z końca pomiaru. Wymagania: US6.1 */
    @Test
    fun showsFinishedTexts() {
        show(MeasureUiState.Finished(average = average, satellites = satellites))
        compose
            .onNodeWithText("Pomiar zakończony")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Dokładność: 0,8 m (szacunek)").assertIsDisplayed()
        compose.onNodeWithText("Powtórz pomiar").assertIsDisplayed()
    }

    /**
     * Wiersz: C1, „Dalej” → C2: po decyzji „poza budynkiem” formularz dostaje punkt bez budynku.
     *
     * Wymagania: BR-G4, US6
     */
    @Test
    fun goesNextAfterPlaceDecision() {
        show(MeasureUiState.Finished(average = average, satellites = satellites, place = PlaceChoice.Outside))
        compose.onNodeWithText("Dalej").performClick()
        val route = ReportFormRoute(longitude = 17.06, latitude = 51.11, accuracyMeters = 0.8, buildingSymbol = null)
        assertEquals(listOf(route), next)
    }

    /** Wiersz: C1, „Dalej” dopiero po decyzji o budynku. Wymagania: US6.2 */
    @Test
    fun hidesNextWhileLocating() {
        show(MeasureUiState.Finished(average = average, satellites = satellites))
        compose.onNodeWithText("Dalej").assertDoesNotExist()
    }

    @Test
    fun showsFixWithoutSatellites() {
        show(MeasureUiState.Measuring(remainingSeconds = 30, average = average, satellites = emptyMap()))
        compose.onNodeWithText("Satelity: brak w pozycji").assertIsDisplayed()
    }

    /** Wiersz: C1, błąd odbiornika → komunikat, co zrobić, i „Powtórz pomiar” bez „Dalej”. Wymagania: NFR-50 */
    @Test
    fun showsSourceErrorMessage() {
        var repeats = 0
        show(MeasureUiState.Failed, onRepeat = { repeats++ })
        compose.onNodeWithText("Nie odczytaliśmy pozycji", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Dalej").assertDoesNotExist()
        compose.onNodeWithText("Powtórz pomiar").performClick()
        assertEquals(1, repeats)
    }

    /** Wiersz: C1, lokalizacja wyłączona → komunikat i „Otwórz ustawienia” lokalizacji, bez „Dalej”. Wymagania: UC7 */
    @Test
    fun opensLocationSettingsWhenOff() {
        show(MeasureUiState.LocationOff)
        compose
            .onNodeWithText("Lokalizacja w telefonie jest wyłączona. Włącz ją, aby zapisać miejsce bariery.")
            .assertIsDisplayed()
        compose.onNodeWithText("Dalej").assertDoesNotExist()
        compose.onNodeWithText("Otwórz ustawienia").performClick()
        val opened = shadowOf(compose.activity).nextStartedActivity
        assertEquals("otwiera ustawienia lokalizacji", Settings.ACTION_LOCATION_SOURCE_SETTINGS, opened.action)
    }

    /** Wiersz: C1, TalkBack ogłasza szukanie i koniec pomiaru, a odliczanie zostaje ciche. Wymagania: NFR-18 */
    @Test
    fun announcesStateChanges() {
        val polite = SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        var state by mutableStateOf<MeasureUiState>(MeasureUiState.Searching)
        compose.setContent {
            DostepnyKampusTheme { MeasureContent(state = state, onRepeat = {}, onBack = {}) }
        }
        compose.onNodeWithText("Szukamy satelitów", substring = true).assert(polite)
        state = MeasureUiState.Measuring(remainingSeconds = 12, average = average, satellites = satellites)
        compose
            .onNodeWithText("Pomiar: zostało 12 s")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
        state = MeasureUiState.Finished(average = average, satellites = satellites)
        compose.onNodeWithText("Pomiar zakończony").assert(polite)
    }

    /**
     * Wiersz: C1, powrót po przerwie → „Pomiar był przerwany, więc zaczęliśmy go od nowa.” przy szukaniu.
     *
     * Wymagania: NFR-27
     */
    @Test
    fun showsRestartMessage() {
        compose.setContent {
            DostepnyKampusTheme {
                MeasureContent(state = MeasureUiState.Searching, onRepeat = {}, onBack = {}, isRestarted = true)
            }
        }
        compose.onNodeWithText("Pomiar był przerwany, więc zaczęliśmy go od nowa.").assertIsDisplayed()
        compose.onNodeWithText("Szukamy satelitów", substring = true).assertIsDisplayed()
    }

    /**
     * Wiersz: C1 bez internetu ma linię „Bez internetu · Ostatnia synchronizacja: …” jak C3, a z internetem jej nie ma.
     *
     * Wymagania: US9.1, NFR-10
     */
    @Test
    fun showsOfflineLine() {
        var connection by mutableStateOf(MeasureConnection(isOnline = false, lastSyncedAt = SYNCED))
        compose.setContent {
            DostepnyKampusTheme {
                MeasureContent(state = MeasureUiState.Searching, onRepeat = {}, onBack = {}, connection = connection)
            }
        }
        compose.onNodeWithText("Bez internetu · Ostatnia synchronizacja: 12.11.2026, 10:42").assertIsDisplayed()
        connection = MeasureConnection()
        compose.onNodeWithText("Bez internetu", substring = true).assertDoesNotExist()
    }

    /** Po pomiarze „Powtórz pomiar” stoi w treści pod wynikiem, a w pasie samo „Dalej”. Wymagania: NFR-18, NFR-52 */
    @Test
    fun placesRepeatInResultAboveNext() {
        var repeats = 0
        show(
            state = MeasureUiState.Finished(average = average, satellites = satellites, place = PlaceChoice.Outside),
            onRepeat = { repeats++ },
        )
        val resultBottom =
            compose
                .onNodeWithText("Satelity: GPS 7, Galileo 5, GLONASS 4")
                .getUnclippedBoundsInRoot()
                .bottom
        val repeatBounds = compose.onNodeWithText("Powtórz pomiar").getUnclippedBoundsInRoot()
        val nextBounds = compose.onNodeWithText("Dalej").getUnclippedBoundsInRoot()
        assertTrue("Powtórz pomiar stoi pod wynikiem", repeatBounds.top >= resultBottom)
        assertTrue("Powtórz pomiar stoi nad przypiętym Dalej", repeatBounds.bottom < nextBounds.top)
        compose.onNodeWithText("Powtórz pomiar").performClick()
        assertEquals("wywołanie Powtórz pomiar", 1, repeats)
    }

    /** Zrzut C1 po pomiarze: „Powtórz pomiar” pod wynikiem, „Dalej” samo w przypiętym pasie. */
    @Test
    fun drawsFinishedWithOutside() {
        show(MeasureUiState.Finished(average = average, satellites = satellites, place = PlaceChoice.Outside))
        compose.onRoot().captureRoboImage()
    }

    private companion object {
        val SYNCED: Instant = Instant.parse("2026-11-12T09:42:00Z")
    }
}
