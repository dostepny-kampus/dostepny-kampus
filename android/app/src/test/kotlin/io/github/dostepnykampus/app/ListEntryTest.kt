/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import io.github.dostepnykampus.app.navigation.sheet.isExpanded
import io.github.dostepnykampus.feature.map.CampusMapViewModel
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Przycisk pełnego ekranu V2 otwartego od razu. Wymagania: US2.9 */
internal const val BUILDING_ON_MAP = "Pokaż budynek na mapie"

/** Karta budynku [symbol] na liście albo w wynikach: nazwa dla TalkBack ma „Budynek [symbol]” jako osobną część. */
internal fun listedBuilding(symbol: String): SemanticsMatcher {
    val part = Regex("(^|, )Budynek ${Regex.escape(symbol)}(,|$)")
    return SemanticsMatcher("karta budynku $symbol") { node ->
        val spoken = node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
        spoken.any { part.containsMatchIn(it) }
    }
}

/** Budynek A-1 na liście V1 z katalogu w zasobach aplikacji. Wymagania: NFR-19 */
internal val ListedA1 = listedBuilding("A-1")

private const val OSM = "© OpenStreetMap"

/** Budynek z listy V1, z wyszukiwania albo z mapy: tryb karty V2 przy TalkBack i bez niego. Wymagania: NFR-19 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp")
class ListEntryTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val choice = TestMapListChoice().apply { savedChoice.value = true }
    private var touch: (List<String>) -> Unit = {}
    private val fakeMap = CampusMapView { _, _, _, _, _, _, _, onBuildingsTouch, _, _ -> touch = onBuildingsTouch }
    private lateinit var appViewModel: CampusMapViewModel

    @Before
    fun talkBackOn() {
        shadowOf(compose.activity.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        appViewModel = compose.activity.appMapViewModel(choice)
    }

    @Composable
    private fun Shell() {
        AppShell(firstLaunch = false, roles = TestRoles(), onFirstHelpLeft = {}) {
            TestAppScreen(it, appViewModel, fakeMap)
        }
    }

    private fun showApp() {
        compose.setContent { Shell() }
    }

    private fun pickA1() {
        compose.waitUntil { compose.onAllNodes(ListedA1).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(ListedA1).performClick()
        compose.waitForIdle()
    }

    private fun checkCompact(moment: String) {
        compose.onNode(sheetHandle(isExpanded = false)).assertExists("mała karta: $moment")
        compose.onNodeWithText(BUILDING_ON_MAP).assertDoesNotExist()
    }

    /** Wiersz: V1, dotknięcie konturu budynku → V2, mała karta nad mapą także przy TalkBack. Wymagania: US2.8 */
    @Test
    fun keepsCompactForContour() {
        choice.savedChoice.value = false
        showApp()
        compose.waitUntil { compose.onAllNodesWithText(OSM).fetchSemanticsNodes().isNotEmpty() }
        compose.runOnUiThread { touch(listOf("A-1")) }
        compose.waitForIdle()
        checkCompact("kontur przy TalkBack")
    }

    /**
     * Wiersze: V1 bez TalkBack, dotknięcie budynku na liście przy zwykłej czcionce → V1 w widoku mapy z małą kartą
     * V2; „Wstecz” → lista, zapamiętany widok listy bez zmian, także po odtworzeniu aktywności.
     *
     * Wymagania: US2.8, NFR-19, NFR-22
     */
    @Test
    fun returnsCompactToList() {
        shadowOf(compose.activity.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(false)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Shell() }
        pickA1()
        restoration.emulateSavedInstanceStateRestore()
        checkCompact("budynek z listy bez TalkBack, po odtworzeniu")
        compose.onNodeWithText(OSM).assertExists("mapa pod małą kartą")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        compose.onNodeWithText("Pokaż mapę").assertExists()
        assertEquals(true, choice.savedChoice.value)
    }

    /**
     * Wiersz: V1, wybór wyniku w polu „Szukaj budynku, np. C-13” → V2, mała karta także przy TalkBack.
     *
     * Wymagania: US1.1, US2.8
     */
    @Test
    fun keepsCompactForSearch() {
        choice.savedChoice.value = false
        showApp()
        compose.onNode(hasSetTextAction()).performTextInput("A-1")
        pickA1()
        checkCompact("wynik wyszukiwania przy TalkBack")
    }
}
