/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.dostepnykampus.core.designsystem.DostepnyKampusTheme
import io.github.dostepnykampus.core.designsystem.layout.SideSheetWidth
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val CARD = "karta"

/**
 * Wiersz nagłówka V1 przy karcie V2 z boku mapy w niskim oknie.
 *
 * Wymagania: N9, NFR-51, NFR-53
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class SideCardHeaderTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var isCardOpen by mutableStateOf(false)

    /**
     * Wiersz: okno 800 × 360 dp, karta z boku otwarta → pola wyszukiwania nie ma, a karta sięga górnej krawędzi;
     * po zamknięciu karty pole wraca.
     */
    @Test
    fun hidesHeaderBesideCard() {
        show()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)

        isCardOpen = true
        compose.waitForIdle()

        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        val card = compose.onNodeWithTag(CARD).getBoundsInRoot()
        assertEquals("karta od górnej krawędzi", 0f, card.top.value, 0.5f)

        isCardOpen = false
        compose.waitForIdle()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
    }

    private fun show() {
        val model = testMapViewModel(repository = unitSquareCatalog(symbol = "C-13"))
        compose.setContent {
            DostepnyKampusTheme {
                val state by model.uiState.collectAsState()
                CampusMapScreen(
                    state = state,
                    onListChange = {},
                    onSearch = {},
                    onBuildingClick = {},
                    mapView = TouchableMap().view,
                    content =
                        if (isCardOpen) {
                            { Box(Modifier.fillMaxHeight().width(SideSheetWidth).testTag(CARD)) }
                        } else {
                            null
                        },
                )
            }
        }
        compose.waitUntil { model.uiState.value.mapData != null }
        compose.waitForIdle()
    }
}
