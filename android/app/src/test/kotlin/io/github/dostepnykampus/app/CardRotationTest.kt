/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.NavDisplay
import io.github.dostepnykampus.app.navigation.sheet.CLOSING_SHEET_TAG
import io.github.dostepnykampus.app.navigation.sheet.CLOSING_SIDE_TAG
import io.github.dostepnykampus.app.navigation.sheet.LocalSheetPadding
import io.github.dostepnykampus.app.navigation.sheet.SheetSceneStrategy
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.feature.map.camera.MapMotion
import io.github.dostepnykampus.feature.map.navigation.BuildingRoute
import io.github.dostepnykampus.feature.map.navigation.MapRoute
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Karta V2 przy obrocie: stara karta wychodzi ze swojego miejsca, potem nowa wchodzi w nowym, każdy ruch wzdłuż
 * jednej osi. Wymagania: N7, NFR-22, NFR-54
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h800dp")
class CardRotationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var size by mutableStateOf(Portrait)

    /** Wiersz: pion → poziom z otwartą kartą: karta od dołu zjeżdża w dół, potem karta z boku wjeżdża z prawej. */
    @Test
    fun movesBottomCardToSide() {
        show(Portrait)

        turn(Landscape)
        advanceUntil(CLOSING_SHEET_TAG)
        val entering = compose.onNodeWithText(CARD).getUnclippedBoundsInRoot().left
        assertTrue("karta z boku czeka za prawą krawędzią: $entering", entering >= Landscape.width - 1.dp)
        compose.mainClock.advanceTimeBy(MOVE_MILLIS)

        assertTrue("dolna karta zjechała", compose.onAllNodesWithTag(CLOSING_SHEET_TAG).fetchSemanticsNodes().isEmpty())
        val shown = compose.onNodeWithText(CARD).getUnclippedBoundsInRoot().left
        assertTrue("karta z boku na miejscu: $shown", shown < Landscape.width - 1.dp)
    }

    /** Wiersz: poziom → pion z otwartą kartą: karta z boku wyjeżdża w prawo, potem karta od dołu wsuwa się od dołu. */
    @Test
    fun movesSideCardToBottom() {
        show(Landscape)

        turn(Portrait)
        advanceUntil(CLOSING_SIDE_TAG)
        val entering = compose.onNodeWithText(CARD).getUnclippedBoundsInRoot().top
        assertTrue("karta od dołu czeka pod dolną krawędzią: $entering", entering >= Portrait.height - 1.dp)
        compose.mainClock.advanceTimeBy(MOVE_MILLIS)

        val leaving = compose.onAllNodesWithTag(CLOSING_SIDE_TAG).fetchSemanticsNodes()
        assertTrue("karta z boku wyjechała", leaving.isEmpty())
        val shown = compose.onNodeWithText(CARD).getUnclippedBoundsInRoot().top
        assertTrue("karta od dołu na miejscu: $shown", shown < Portrait.height - 1.dp)
    }

    private fun show(window: DpSize) {
        size = window
        val stack = mutableStateListOf<NavKey>(MapRoute(), BuildingRoute(symbol = "A-1"))
        val sheet = SheetSceneStrategy(MapMotion())
        compose.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(size)) {
                DostepnyKampusTheme {
                    NavDisplay(backStack = stack, onBack = {}, sceneStrategies = listOf(sheet)) { route: NavKey ->
                        NavEntry(key = route, metadata = SheetSceneStrategy.metadata(route)) {
                            if (route is MapRoute) {
                                Box(Modifier.fillMaxSize()) {
                                    val side = LocalSheetPadding.current.side
                                    if (side != null) Box(Modifier.align(Alignment.TopEnd)) { side() }
                                }
                            } else {
                                Text(text = CARD)
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun turn(window: DpSize) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread {
            size = window
            Snapshot.sendApplyNotifications()
        }
    }

    private fun advanceUntil(tag: String) {
        repeat(MAX_FRAMES) {
            compose.mainClock.advanceTimeByFrame()
            if (compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) return
        }
        fail("brak $tag po $MAX_FRAMES klatkach")
    }

    private companion object {
        const val CARD = "Karta A-1"
        const val MOVE_MILLIS = 600L
        const val MAX_FRAMES = 5
        val Portrait = DpSize(width = 360.dp, height = 800.dp)
        val Landscape = DpSize(width = 800.dp, height = 360.dp)
    }
}
