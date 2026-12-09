/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.search

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import io.github.dostepnykampus.feature.map.camera.CampusMapView
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Widok mapy zamykający najpierw wyszukiwanie zachowuje cechy widoku, który owija. Wymagania: US3.1, US16.1 */
class SearchFocusMapViewTest {
    /** Wiersz: widok potwierdzający klatkę planu → po owinięciu dalej ją potwierdza. Wymagania: US16.1, NFR-10 */
    @Test
    fun keepsPlanFrameObserver() {
        val observed =
            object : CampusMapView by PLAIN {
                override val hasPlanFrameObserver: Boolean = true
            }

        assertTrue(observed.closingSearchFirst(SearchFocus(NO_FOCUS)).hasPlanFrameObserver, "owinięty widok potwierdza klatkę")
        assertFalse(PLAIN.closingSearchFirst(SearchFocus(NO_FOCUS)).hasPlanFrameObserver, "zwykły widok nie potwierdza klatki")
    }

    private companion object {
        val PLAIN = CampusMapView { _, _, _, _, _, _, _, _, _, _ -> }

        val NO_FOCUS =
            object : FocusManager {
                override fun clearFocus(force: Boolean) = Unit

                override fun moveFocus(focusDirection: FocusDirection): Boolean = false
            }
    }
}
