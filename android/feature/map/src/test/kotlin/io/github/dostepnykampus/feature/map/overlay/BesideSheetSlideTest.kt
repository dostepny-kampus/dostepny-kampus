/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.overlay

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val SIDE = "arkusz"
private const val MAP = "mapa"
private const val HALFWAY_MILLIS = 150L
private const val AFTER_SLIDE_MILLIS = 1_000L

/**
 * Wjazd i zjazd arkusza z boku mapy przesunięciem od prawej krawędzi, bez ruchu mapy w czasie `medium2`.
 *
 * Wymagania: N4, NFR-51, NFR-56
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h360dp-xhdpi")
class BesideSheetSlideTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var isOpen by mutableStateOf(false)

    /** Wiersz: otwarcie arkusza → w połowie wjazdu stoi częściowo za prawą krawędzią, po wjeździe cały w oknie. */
    @Test
    fun slidesInFromEnd() {
        show(isOpenFirst = false)
        isOpen = true
        compose.mainClock.advanceTimeBy(HALFWAY_MILLIS)

        val map = compose.onNodeWithTag(MAP).getBoundsInRoot()
        val halfway = compose.onNodeWithTag(SIDE).getBoundsInRoot()
        assertTrue("w połowie wjazdu za krawędzią: $halfway, $map", halfway.right > map.right)
        assertTrue("w połowie wjazdu już widać: $halfway, $map", halfway.left < map.right)

        compose.mainClock.advanceTimeBy(AFTER_SLIDE_MILLIS)
        val shown = compose.onNodeWithTag(SIDE).getBoundsInRoot()
        assertEquals("po wjeździe przy prawej krawędzi", map.right.value, shown.right.value, 0.5f)
    }

    /** Wiersz: zamknięcie arkusza → jego obraz zostaje do końca zjazdu za prawą krawędź, potem znika. */
    @Test
    fun keepsPictureUntilSlidOut() {
        show(isOpenFirst = true)
        val open = compose.onNodeWithTag(SIDE).getBoundsInRoot()
        isOpen = false
        compose.mainClock.advanceTimeBy(HALFWAY_MILLIS)

        val halfway = compose.onNodeWithTag(CLOSING_SIDE_SHEET_TAG, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("w połowie zjazdu dalej widać: $halfway, $open", halfway.left > open.left)
        assertTrue("w połowie zjazdu dalej widać: $halfway, $open", halfway.left < open.right)

        compose.mainClock.advanceTimeBy(AFTER_SLIDE_MILLIS)
        compose.onAllNodesWithTag(CLOSING_SIDE_SHEET_TAG, useUnmergedTree = true).assertCountEquals(0)
    }

    private fun show(isOpenFirst: Boolean) {
        isOpen = isOpenFirst
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MapBesideSheet(
                side =
                    if (isOpen) {
                        { Box(Modifier.fillMaxHeight().width(240.dp).testTag(SIDE)) }
                    } else {
                        null
                    },
                top = null,
                onMapSize = {},
                scene = { Box(Modifier.fillMaxSize().testTag(MAP)) },
                overlay = {},
            )
        }
        compose.mainClock.advanceTimeByFrame()
    }
}
