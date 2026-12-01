/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.measure

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.building.BuildingHint
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.GeoPolygon
import io.github.dostepnykampus.core.model.building.Building
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Podpowiedź budynku po pomiarze na C1. Wymagania: US6.2, BR-G2, BR-G4 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class PlaceSectionTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val a1 = building(symbol = "A-1", name = "Gmach Główny")
    private val b1 = building(symbol = "B-1", name = "Budynek B-1")
    private val actions = mutableListOf<String>()
    private val nearest =
        Buildings(
            listOf(
                BuildingHint(a1, distanceMeters = 4.6, isInside = false),
                BuildingHint(b1, distanceMeters = 31.0, isInside = false),
            ),
        )

    private fun show(place: PlaceChoice) {
        val record =
            PlaceActions(
                onConfirm = { actions += "confirm" },
                onChoose = { actions += it },
                onOutside = { actions += "outside" },
            )
        compose.setContent {
            DostepnyKampusTheme { PlaceSection(place = place, buildings = nearest, actions = record) }
        }
    }

    /**
     * Wiersz: „Czy to budynek A-1?”, pod pytaniem nazwa z danych i odległość od punktu.
     * Scenariusz: budynki-bez-szczegolow.feature: Poza konturem aplikacja pokazuje podpowiedź najbliższego budynku i
     *   przycisk „Poza budynkiem”
     */
    @Test
    fun showsHintNameAndDistance() {
        show(PlaceChoice.Suggested(BuildingHint(a1, distanceMeters = 12.4, isInside = false)))
        compose
            .onNodeWithText("Czy to budynek A-1?")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
        compose.onNodeWithText("Gmach Główny").assertIsDisplayed()
        compose.onNodeWithText("12 m od punktu").assertIsDisplayed()
        compose.onNodeWithText("Poza budynkiem").assertIsDisplayed()
        compose.onNodeWithText("Potwierdź").performClick()
        assertEquals("Potwierdzenie podpowiedzi wysyła potwierdzenie", listOf("confirm"), actions)
    }

    @Test
    fun choosesFromList() {
        show(PlaceChoice.Suggested(BuildingHint(a1, distanceMeters = 0.0, isInside = true)))
        compose.onNodeWithText("Punkt leży w obrysie budynku").assertIsDisplayed()
        compose.onNodeWithText("Wybierz inny").performClick()
        compose.onNodeWithContentDescription(FAR).performClick()
        assertEquals("Wybór z listy wysyła wybrany budynek", listOf("B-1"), actions)
        compose.onNodeWithText("Wybierz inny").assertIsDisplayed()
    }

    @Test
    fun leavesOutside() {
        show(PlaceChoice.Suggested(BuildingHint(a1, distanceMeters = 30.0, isInside = false)))
        compose.onNodeWithText("Poza budynkiem").performClick()
        assertEquals("„Poza budynkiem” wysyła wybór poza budynkiem", listOf("outside"), actions)
    }

    /** Wiersz: C1 „Wybór innego budynku” → „Poza budynkiem” na końcu listy zamyka wybór. Wymagania: US6.2 */
    @Test
    fun choosesOutsideFromList() {
        show(PlaceChoice.Outside)
        compose.onNodeWithText("Wybierz budynek").performClick()
        compose.onNodeWithContentDescription(FAR).assertIsDisplayed()
        compose.onNodeWithText("Poza budynkiem").performClick()
        assertEquals("„Poza budynkiem” z listy wysyła wybór poza budynkiem", listOf("outside"), actions)
        compose.onNodeWithText("Anuluj").assertDoesNotExist()
    }

    /** „Wybierz inny” pokazuje sekcję na ekranie, nie okno: najbliższe budynki od najbliższego z odległością. */
    @Test
    fun showsNearestSection() {
        show(PlaceChoice.Chosen(b1))
        compose.onNodeWithText("Wybierz inny").performClick()
        compose.onNode(isDialog()).assertDoesNotExist()
        compose
            .onNodeWithText("Wybierz budynek")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        compose.onNodeWithText("Najbliżej punktu, od najbliższego:").assertIsDisplayed()
        val first = compose.onNodeWithContentDescription(NEAR).getUnclippedBoundsInRoot().top
        val second = compose.onNodeWithContentDescription(FAR).getUnclippedBoundsInRoot().top
        assertTrue("Bliższy budynek stoi na liście wyżej", first < second)
        compose.onNodeWithText("Anuluj").performClick()
        compose.onNodeWithText("Budynek: B-1 Budynek B-1").assertIsDisplayed()
    }

    /** Daleko od budynków: „poza budynkiem” bez komunikatu o błędzie, a budynek można wybrać. Wymagania: BR-G4 */
    @Test
    fun showsOutsideWithoutError() {
        show(PlaceChoice.Outside)
        compose.onNodeWithText("Miejsce: poza budynkiem").assertIsDisplayed()
        compose.onNodeWithText("Wybierz budynek").assertIsDisplayed()
    }

    @Test
    fun showsChosenBuilding() {
        show(PlaceChoice.Chosen(b1))
        compose.onNodeWithText("Budynek: B-1 Budynek B-1").assertIsDisplayed()
    }

    private fun building(symbol: String, name: String): Building =
        Building(
            symbol = symbol,
            name = name,
            outline = GeoPolygon(listOf(List(4) { GeoPoint(longitude = 17.06, latitude = 51.11) })),
        )

    private companion object {
        const val NEAR = "Budynek A-1 Gmach Główny, 5 m"
        const val FAR = "Budynek B-1 Budynek B-1, 31 m"
    }
}
