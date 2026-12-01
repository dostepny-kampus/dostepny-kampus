/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.building.floor

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.building.Floor
import io.github.dostepnykampus.feature.map.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Grupa „Piętra” na karcie V2. Wymagania: US16.3, US16.2, NFR-18 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class FloorsGroupTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun describesFunctionsInOrder() {
        val functions = listOf(Counted("Sala dydaktyczna", 12), Counted("Laboratorium", 3), one("Portiernia"))
        assertEquals(
            "Opis piętra nie ma liczby w nawiasie albo kolejnej funkcji od małej litery",
            "Sala dydaktyczna (12), laboratorium (3), portiernia.",
            floorDescriptionText(functions),
        )
    }

    /**
     * Zwinięte piętro rozwija opis z funkcji pomieszczeń, a zwinięcie i rozwinięcie zmienia stan wiersza.
     *
     * Scenariusz: przegladanie-mapy.feature: Karta budynku szczegółowego opisuje piętra tekstem
     */
    @Test
    fun expandsFloorDescription() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText("Portiernia, aula.").assertDoesNotExist()
        compose.onNodeWithText("Parter").assert(state("zwinięte")).performClick()
        compose.onNodeWithText("Portiernia, aula.").assertExists()
        compose.onNodeWithText("Parter").assert(state("rozwinięte"))
    }

    /**
     * Przycisk „Pokaż na planie” przy piętrze podaje identyfikator tego piętra.
     *
     * Scenariusz: przegladanie-mapy.feature: Karta budynku szczegółowego opisuje piętra tekstem
     */
    @Test
    fun showsPlanOfFloor() {
        val shown = mutableListOf<String>()
        compose.setContent { Group(FACTS, onShowPlan = { shown += it }) }
        compose.onNodeWithContentDescription("Pokaż na planie: Piwnica").performClick()
        assertEquals("„Pokaż na planie” nie dał piętra wiersza", listOf("P-1"), shown)
    }

    /** Rozwinięte piętro ma pod opisem część „Na tym piętrze” z wierszami znaków planu po kolei. Wymagania: US16.1 */
    @Test
    fun listsPlanSignsOnExpandedFloor() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText(HERE).assertDoesNotExist()
        compose.onNodeWithText("Parter").performClick()
        compose.onNodeWithText(HERE).assertExists()
        val names =
            compose
                .onAllNodes(hasClickAction())
                .fetchSemanticsNodes()
                .mapNotNull { it.firstText() }
                .filter { it in SIGN_NAMES }
        assertEquals("Wiersze znaków nie idą po kolei", SIGN_NAMES, names)
    }

    /** Wiersz znaku planu daje piętro i pomieszczenie znaku, jak dotknięcie znaku na planie. Wymagania: US16.1 */
    @Test
    fun showsSignOfFloor() {
        val shown = mutableListOf<Pair<String, String>>()
        compose.setContent { Group(FACTS, onShowSign = { floor, sign -> shown += floor to sign }) }
        compose.onNodeWithText("Parter").performClick()
        compose.onNodeWithText(NORTH).performClick()
        assertEquals("Wiersz schodów nie dał piętra i pomieszczenia znaku", listOf("P0" to "s2"), shown)
    }

    /** TalkBack czyta wiersz windy jako jeden przycisk z nazwą i piętrami windy. Wymagania: NFR-18, NFR-17 */
    @Test
    fun readsSignRowAsOneButton() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText("Parter").performClick()
        compose
            .onNodeWithText("Winda")
            .assert(hasClickAction())
            .assert(hasText("Przy sali 105"))
            .assert(hasText("Jedzie na: Piwnica – 1 piętro"))
            .assert(SemanticsMatcher("czynność Pokaż na planie") { it.config[SemanticsActions.OnClick].label == SHOW })
            .assertHeightIsAtLeast(48.dp)
    }

    /** Winda, która omija piętro pośrodku, podaje listę swoich pięter zamiast zakresu. Wymagania: US16.1 */
    @Test
    fun listsLiftFloorsWithGap() {
        val stops = listOf("Piwnica", "Parter", "2 piętro")
        val skipping = LIFT.copy(lift = LiftStops(floors = stops, isEveryFloor = false))
        val floor = FACTS.floors[1].copy(signs = listOf(skipping))
        compose.setContent { Group(FACTS.copy(floors = listOf(floor))) }
        compose.onNodeWithText("Parter").performClick()
        compose.onNodeWithText("Jedzie na: Piwnica, parter, 2 piętro").assertExists()
    }

    /** Piętro z samymi znakami planu też się rozwija, a piętro bez znaków nie ma części „Na tym piętrze”. */
    @Test
    fun expandsFloorWithOnlySigns() {
        val second =
            FloorDescription(
                floor = Floor(id = "P2", label = "2 piętro", order = 2),
                functions = emptyList(),
                signs = listOf(STAIRS),
            )
        compose.setContent { Group(FACTS.copy(floors = FACTS.floors + second)) }
        compose.onNodeWithText("1 piętro").performClick()
        compose.onNodeWithText(HERE).assertDoesNotExist()
        compose.onNodeWithText("2 piętro").assert(state("zwinięte")).performClick()
        compose.onNodeWithText(HERE).assertExists()
        compose.onNodeWithText("Schody").assertExists()
    }

    @Test
    fun saysBuildingHasNoPlan() {
        compose.setContent { Group(null, isBasic = true) }
        compose.onNodeWithText("Nie mamy planu pięter tego budynku.").assertExists()
    }

    /**
     * Bez danych z serwera grupa mówi, kiedy sprawdzimy plan, zamiast twierdzić, że go nie ma.
     *
     * Scenariusz: budynki-bez-szczegolow.feature: Bez danych z serwera karta nie twierdzi, że budynek nie ma planu
     *
     * Wymagania: US16.2, NFR-10
     */
    @Test
    fun saysPlanIsNotChecked() {
        compose.setContent { Group(null) }
        compose.onNodeWithText("Plan pięter sprawdzimy, gdy telefon połączy się z internetem.").assertExists()
        compose.onNodeWithText("Nie mamy planu pięter tego budynku.").assertDoesNotExist()
    }

    /** Zrzut do porównania z makietą hi-fi „m-v2-karta-budynku-pietro”, parter rozwinięty, motyw jasny. */
    @Test
    fun matchesLightMockup() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText("Parter").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(RIPPLE_END_MS)
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut do porównania z makietą hi-fi „m-v2-karta-budynku-pietro”, motyw ciemny. */
    @Test
    @Config(qualifiers = "+night")
    fun matchesDarkMockup() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText("Parter").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(RIPPLE_END_MS)
        compose.onRoot().captureRoboImage()
    }

    /** Zrzut do porównania z makietą hi-fi „m-v2-karta-budynku-pietro-jasny-200”, parter rozwinięty. */
    @Test
    @Config(qualifiers = "w360dp-h1600dp-xhdpi", fontScale = 2f)
    fun matchesLargeFontMockup() {
        compose.setContent { Group(FACTS) }
        compose.onNodeWithText("Parter").performTouchInput { click() }
        compose.mainClock.advanceTimeBy(RIPPLE_END_MS)
        compose.onRoot().captureRoboImage()
    }

    private fun SemanticsNode.firstText(): String? {
        val texts = config.getOrNull(SemanticsProperties.Text)
        return texts?.firstOrNull()?.text
    }

    private fun state(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun one(name: String) = Counted(name = name, count = 1)

    @Composable
    @OptIn(ExperimentalMaterial3Api::class)
    private fun Group(
        facts: FloorFacts?,
        isBasic: Boolean = false,
        onShowPlan: (String) -> Unit = {},
        onShowSign: (String, String) -> Unit = { _, _ -> },
    ) {
        DostepnyKampusTheme {
            CompositionLocalProvider(LocalRippleConfiguration provides null) {
                Column(Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp)) {
                    FloorsGroup(facts = facts, isBasic = isBasic, onShowPlan = onShowPlan, onShowSign = onShowSign)
                }
            }
        }
    }

    private companion object {
        /** Czas, po którym kończą się fala dotknięcia i rozwinięcie opisu; dotyk nie zostawia fokusu. */
        const val RIPPLE_END_MS = 2_000L
        const val HERE = "Na tym piętrze"
        const val SHOW = "Pokaż na planie"
        const val NORTH = "Najbliżej: Wejście od strony północnej"
        val SIGN_NAMES = listOf("Winda", "Schody", "Schody")
        val POINT = GeoPoint(longitude = 17.06, latitude = 51.11)
        val LIFT =
            FloorSign(
                room = "w1",
                title = R.string.karta_winda,
                point = POINT,
                landmark = SignLandmark.NumberedRoom("105"),
                lift = LiftStops(floors = listOf("Piwnica", "Parter", "1 piętro"), isEveryFloor = true),
            )
        val STAIRS =
            FloorSign(
                room = "s1",
                title = R.string.mapa_plan_schody,
                point = POINT,
                landmark = SignLandmark.NumberedRoom("112"),
            )
        val NORTH_STAIRS =
            STAIRS.copy(room = "s2", landmark = SignLandmark.NamedEntrance("Wejście od strony północnej"))

        val FACTS =
            FloorFacts(
                elevator = null,
                toilet = null,
                floors =
                    listOf(
                        FloorDescription(Floor(id = "P-1", label = "Piwnica", order = -1), emptyList()),
                        FloorDescription(
                            floor = Floor(id = "P0", label = "Parter", order = 0),
                            functions = listOf(Counted("Portiernia", 1), Counted("Aula", 1)),
                            signs = listOf(LIFT, STAIRS, NORTH_STAIRS),
                        ),
                        FloorDescription(
                            Floor(id = "P1", label = "1 piętro", order = 1),
                            listOf(Counted("Sala dydaktyczna", 8)),
                        ),
                    ),
            )
    }
}
