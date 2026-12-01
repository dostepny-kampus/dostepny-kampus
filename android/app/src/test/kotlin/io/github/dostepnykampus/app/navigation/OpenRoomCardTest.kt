/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import io.github.dostepnykampus.feature.map.navigation.MapFocus
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Numer w „Sale piętra” na V2 prowadzi do V1 z zaznaczeniem, które raz otwiera kartę sali, także po odtworzeniu
 * stanu przy obrocie.
 *
 * Wymagania: US18.1
 */
@RunWith(RobolectricTestRunner::class)
class OpenRoomCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<Triple<String, String, String>>()
    private val record: (String, String, String) -> Unit = { building, floor, room ->
        opened += Triple(first = building, second = floor, third = room)
    }

    /** Zaznaczenie z kartą sali otwiera ją raz mimo ponownej kompozycji i odtworzenia stanu. */
    @Test
    fun opensRoomCardOnce() {
        var tick by mutableIntStateOf(0)
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            if (tick >= 0) OpenRoomCard(focus = ROOM, onOpen = record)
        }
        compose.runOnIdle { tick++ }
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()

        val room = Triple(first = "A-1", second = "a1-2", third = "329")
        assertEquals("Karta sali nie otworzyła się raz", listOf(room), opened)
    }

    /** Zaznaczenie sali bez karty sali, np. z „Pokaż na planie”, nie otwiera karty. */
    @Test
    fun skipsFocusWithoutRoomCard() {
        compose.setContent {
            OpenRoomCard(focus = ROOM.copy(isRoomCard = false), onOpen = record)
        }
        compose.waitForIdle()

        assertEquals("Zaznaczenie bez karty sali otworzyło kartę", emptyList<Triple<String, String, String>>(), opened)
    }

    private companion object {
        val ROOM = MapFocus.Building(symbol = "A-1", command = 1L, floor = "a1-2", room = "329", isRoomCard = true)
    }
}
