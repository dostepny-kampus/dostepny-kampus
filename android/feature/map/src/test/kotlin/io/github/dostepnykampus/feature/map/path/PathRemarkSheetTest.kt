/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.path

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SheetPlacement
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.overlay.SheetExits
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Arkusze uwagi odcinka ścieżki dostosowanej i pochylni z danych PWr. Wymagania: US1.4, NFR-40, NFR-53 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class PathRemarkSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val clicks = mutableListOf<String>()

    /**
     * Wiersz: uwaga „Na ścieżkę wystaje krzak” → nagłówek z fokusem, treść z kropką, źródło PWr i „Zamknij”.
     * Scenariusz (częściowo, arkusz po dotknięciu znaku): przegladanie-mapy.feature: Dotknięcie znaku uwagi na
     *   ścieżce pokazuje uwagę z danych PWr
     *
     * Wymagania: US1.4, NFR-40, NFR-53
     */
    @Test
    fun showsRemarkAsSentence() {
        show(REMARK)

        compose.onNodeWithText("Uwaga na ścieżce").assertIsFocused()
        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertExists()
        compose.onNodeWithText("Źródło: Politechnika Wrocławska").assertExists()
        compose.onNodeWithText("Zamknij").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals("„Zamknij” zamyka arkusz", listOf("zamknij"), clicks)
    }

    /** Uwaga małą literą ze spacjami na brzegach staje się zdaniem bez tych spacji. Wymagania: US1.4 */
    @Test
    fun trimsAndCapitalizes() {
        show("  brak przestrzeni manewrowej ")

        compose.onNodeWithText("Brak przestrzeni manewrowej.").assertExists()
    }

    /** Arkusz nie ma czynności zgłoszenia: barierę na ścieżce zgłasza się punktem poza budynkiem. Wymagania: US1.4 */
    @Test
    fun hasNoReportAction() {
        show(REMARK)

        compose.onNodeWithText("Zgłoś", substring = true).assertDoesNotExist()
    }

    /**
     * Wiersz: pochylnia z dwiema uwagami odcinków → nagłówek „Pochylnia” z fokusem, każda uwaga osobnym zdaniem.
     * Scenariusz: przegladanie-mapy.feature: Dotknięcie pochylni pokazuje uwagę odcinka, na którym leży
     */
    @Test
    fun showsRampRemarksAsParagraphs() {
        showRamp(listOf("brak przestrzeni manewrowej", REMARK))

        compose.onNodeWithText("Pochylnia").assertIsFocused()
        compose.onNodeWithText("Brak przestrzeni manewrowej.").assertExists()
        compose.onNodeWithText("Na ścieżkę wystaje krzak.").assertExists()
        compose.onNodeWithText("Źródło: Politechnika Wrocławska").assertExists()
    }

    /** Wiersz: pochylnia bez uwag → zdanie o braku szczegółów w danych PWr. Wymagania: US1.4 */
    @Test
    fun saysRampHasNoDetails() {
        showRamp(emptyList())

        compose.onNodeWithText("Dane PWr nie podają szczegółów tej pochylni.").assertExists()
    }

    /** Wiersz: przy czcionce 200% arkusz mieści nagłówek i treść. Wymagania: NFR-20 */
    @Test
    @Config(fontScale = 2f)
    fun matchesLargeFontMockup() {
        show(REMARK)
        compose.onRoot().captureRoboImage()
    }

    /**
     * Wiersz: niskie okno w poziomie → arkusz z boku mapy; treść i źródło się przewijają, a „Zamknij” zostaje u góry.
     *
     * Wymagania: NFR-20, NFR-22
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi", fontScale = 2f)
    fun matchesLandscapeMockup() {
        show(REMARK, placement = SheetPlacement.Side)
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut arkusza uwagi na ścieżce, motyw jasny. */
    @Test
    fun matchesLightMockup() {
        show(REMARK)
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut arkusza uwagi na ścieżce, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesDarkMockup() {
        show(REMARK)
        compose.onRoot().captureRoboImage()
    }

    private fun show(remarks: String, placement: SheetPlacement = SheetPlacement.Bottom) {
        val exits = SheetExits(onClose = { clicks += "zamknij" })
        val corner = if (placement == SheetPlacement.Side) Alignment.TopEnd else Alignment.BottomCenter
        compose.setContent {
            DostepnyKampusTheme {
                Box(Modifier.fillMaxSize().background(MAP_LAND)) {
                    val modifier = Modifier.align(corner)
                    PathRemarkSheet(remarks = remarks, exits = exits, modifier = modifier, placement = placement)
                }
            }
        }
    }

    private fun showRamp(remarks: List<String>) {
        val ramp = RampNote(id = "p-1", location = POINT, remarks = remarks)
        compose.setContent {
            DostepnyKampusTheme { RampSheet(ramp = ramp, exits = SheetExits(onClose = {})) }
        }
    }

    private companion object {
        const val REMARK = "Na ścieżkę wystaje krzak"
        val POINT = GeoPoint(longitude = 17.1, latitude = 51.1)

        /** Tło jak ląd mapy pod arkuszem, tak jak w zrzutach arkuszy znaków planu. */
        val MAP_LAND = Color(0xFFBEE3F2)
    }
}
