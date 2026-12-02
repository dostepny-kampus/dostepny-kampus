/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.geo.building.searchBuildings
import io.github.dostepnykampus.core.model.building.BuildingCatalog
import io.github.dostepnykampus.feature.map.area.AreaOrder
import io.github.dostepnykampus.feature.map.building.BuildingSearch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Pole symbolu V1 po wyborze wyniku wyszukiwania, na budynku testowym „Budynek testowy” (nie dane PWr). */
@RunWith(RobolectricTestRunner::class)
class SearchFieldTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * Wiersz: V1 z małą kartą V2, tekst wyszukiwania bez zmian. Wybór wyniku zostawia „c13” w polu i chowa wyniki,
     * a dotknięcie pola pokazuje je z powrotem.
     *
     * Wymagania: US1.1, UC1
     */
    @Test
    fun keepsQueryAfterChoice() {
        val opened = mutableListOf<String>()
        compose.setContent { Search(onBuildingClick = { opened += it }) }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("c13")
        compose.onNodeWithContentDescription(RESULT).performClick()

        assertEquals("otwarty budynek", listOf("C-13"), opened)
        field.assertTextEquals("c13", includeEditableText = true)
        compose.onNodeWithContentDescription(RESULT).assertDoesNotExist()
        field.performClick()
        compose.onNodeWithContentDescription(RESULT).assertExists()
    }

    /**
     * Wiersz: okno 800 × 360 dp, „c13” i klawisz „Szukaj” na klawiaturze → wynik zostaje pod polem, a pole zostaje
     * aktywne, więc chowa się tylko klawiatura.
     *
     * Wymagania: US1.1, NFR-22
     */
    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi")
    fun keepsResultsOnSearchKey() {
        compose.setContent { Search(onBuildingClick = {}) }
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("c13")
        field.performImeAction()

        compose.onNodeWithContentDescription(RESULT).assertExists()
        field.assertIsFocused()
    }

    /**
     * Wiersz: V1 z kartą „brak wyniku” po obrocie telefonu, zmianie motywu albo czcionki: tekst w polu i karta zostają.
     * Nowy ekran zaczyna bez fokusu pola, a tylko utrata fokusu po jego zdobyciu chowa wyniki.
     *
     * Wymagania: NFR-22, US1.1
     */
    @Test
    fun keepsNoResultAfterRecreation() {
        val tester = StateRestorationTester(compose)
        tester.setContent { Search(onBuildingClick = {}) }
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.onNodeWithText("Nie znaleźliśmy budynku „zzz”.").assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()

        compose.onNode(hasSetTextAction()).assertTextEquals("zzz", includeEditableText = true)
        compose.onNodeWithText("Nie znaleźliśmy budynku „zzz”.").assertIsDisplayed()
    }

    /**
     * Wiersz: V1 z kartą „brak wyniku” i aktywnym polem, obrót do niskiego okna bez nowego ekranu: pole przechodzi do
     * wiersza nagłówka niskiego okna, a tekst i karta zostają.
     *
     * Wymagania: NFR-22, US1.1
     */
    @Test
    fun keepsNoResultOnShortWindow() {
        var height by mutableStateOf(TALL)
        compose.setContent {
            val window = LocalWindowInfo.current
            val density = LocalDensity.current
            val turned =
                object : WindowInfo by window {
                    override val containerSize: IntSize
                        get() = with(density) { IntSize(width = WIDE.roundToPx(), height = height.roundToPx()) }
                }
            CompositionLocalProvider(LocalWindowInfo provides turned) { Search(onBuildingClick = {}) }
        }
        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.onNodeWithText(NO_RESULT).assertIsDisplayed()

        height = SHORT

        compose.onNode(hasSetTextAction()).assertTextEquals("zzz", includeEditableText = true)
        compose.onNodeWithText(NO_RESULT).assertIsDisplayed()
    }

    /**
     * Pierwsza litera pokazuje budynki w kolejności katalogu, bez komunikatu o braku wyniku.
     *
     * Scenariusz: przegladanie-mapy.feature: Podpowiedzi budynków od pierwszego znaku symbolu
     *
     * Wymagania: US1.1
     */
    @Test
    fun suggestsFromFirstLetter() {
        compose.setContent { Search(onBuildingClick = {}, catalog = catalogOf("A-1", "A-2", "A-10", "C-13")) }
        compose.onNode(hasSetTextAction()).performTextInput("A")
        val shown =
            compose.onAllNodes(hasContentDescription("Budynek testowy", substring = true)).fetchSemanticsNodes().map {
                it.config[SemanticsProperties.ContentDescription].single()
            }
        assertEquals("podpowiedzi", listOf("A-1", "A-2", "A-10").map { "Budynek testowy, Budynek $it" }, shown)
        compose.onNodeWithText("Nie znaleźliśmy budynku", substring = true).assertDoesNotExist()
    }

    /**
     * Wynik dopasowany po nazwie otwiera budynek tak samo jak wynik po symbolu.
     *
     * Scenariusz: przegladanie-mapy.feature: Wyszukanie budynku po nazwie
     *
     * Wymagania: US1.1, UC1
     */
    @Test
    fun opensBuildingFoundByName() {
        val opened = mutableListOf<String>()
        val main = unitSquareBuilding("A-1").copy(name = "Budynek główny")
        val buildings = listOf(main, unitSquareBuilding("C-13"))
        val catalog = BuildingCatalog(buildings, entrances = emptyList(), attribution = "")
        compose.setContent { Search(onBuildingClick = { opened += it }, catalog = catalog) }
        compose.onNode(hasSetTextAction()).performTextInput("glow")
        compose.onNodeWithContentDescription(RESULT).assertDoesNotExist()
        compose.onNodeWithContentDescription("Budynek główny, Budynek A-1").performClick()

        assertEquals("otwarty budynek", listOf("A-1"), opened)
    }

    /** Wyniki pozostają pod polem do zakończenia kolejnego wyszukiwania. Wymagania: US1.1, NFR-56 */
    @Test
    fun keepsResultsWhileTyping() {
        val catalog = catalogOf("C-13")
        var completed by mutableStateOf(BuildingSearch())
        compose.setContent { Search(onBuildingClick = {}, catalog = catalog, completed = completed) }
        val field = compose.onNode(hasSetTextAction())

        field.performTextInput("c")
        compose.runOnIdle { completed = BuildingSearch("c", emptyList()) }
        field.performTextInput("-")
        assertNoResultDuringFrames("c")
        compose.runOnIdle { completed = BuildingSearch("c-", emptyList()) }
        field.performTextInput("1")
        assertNoResultDuringFrames("c-")
        compose.runOnIdle { completed = BuildingSearch("c-1", catalog.buildings) }
        field.performTextInput("3")
        compose.onNodeWithContentDescription(RESULT).assertIsDisplayed()
        compose.runOnIdle { completed = BuildingSearch("c-13", catalog.buildings) }
        compose.onNodeWithContentDescription(RESULT).assertIsDisplayed()

        field.performTextClearance()
        compose.onNodeWithContentDescription(RESULT).assertDoesNotExist()
        field.performTextInput("a")
        compose.onNodeWithContentDescription(RESULT).assertDoesNotExist()
    }

    private fun assertNoResultDuringFrames(query: String) {
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("Nie znaleźliśmy budynku „$query”.").assertIsDisplayed()
        }
    }

    /**
     * Pole wyszukiwania ma dla TalkBack nazwę z podpowiedzi także po wpisaniu tekstu, gdy podpowiedzi nie widać.
     *
     * Wymagania: NFR-18
     */
    @Test
    fun keepsFieldNameWithText() {
        compose.setContent { Search(onBuildingClick = {}) }
        val field = compose.onNode(hasSetTextAction())
        field.assert(hasContentDescription(FIELD_NAME))
        field.performTextInput("c13")
        field.assert(hasContentDescription(FIELD_NAME))
    }

    @Composable
    private fun Search(
        onBuildingClick: (String) -> Unit,
        catalog: BuildingCatalog = catalogOf("C-13"),
        completed: BuildingSearch? = null,
    ) {
        var search by remember { mutableStateOf(BuildingSearch()) }
        DostepnyKampusTheme {
            CampusSearch(
                ui =
                    CampusMapUiState(
                        catalog = catalog,
                        search = completed ?: search,
                    ),
                onSearch = { query ->
                    if (completed == null) search = BuildingSearch(query, searchBuildings(query, catalog.buildings))
                },
                isList = false,
                areas = AreaOrder(emptyList()),
                onListChange = {},
                onBuildingClick = onBuildingClick,
            )
        }
    }

    private fun catalogOf(vararg symbols: String): BuildingCatalog =
        BuildingCatalog(symbols.map(::unitSquareBuilding), entrances = emptyList(), attribution = "")

    private companion object {
        const val FIELD_NAME = "Szukaj budynku, np. C-13"
        const val RESULT = "Budynek testowy, Budynek C-13"
        const val NO_RESULT = "Nie znaleźliśmy budynku „zzz”."
        val TALL = 800.dp
        val SHORT = 360.dp
        val WIDE = 400.dp
    }
}
