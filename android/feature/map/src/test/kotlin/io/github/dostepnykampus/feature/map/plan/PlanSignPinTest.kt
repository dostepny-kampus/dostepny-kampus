/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.plan

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.SelectedPlanSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pinezka wybranego znaku planu i jej opis dla TalkBack. Wymagania: US16.1, NFR-18, NFR-21 */
@RunWith(RobolectricTestRunner::class)
class PlanSignPinTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val center = GeoPoint(longitude = 0.5, latitude = 0.5)

    /**
     * Wiersz: toaleta na widocznym parterze ma pinezkę „Toaleta dostosowana”; schody z 1 piętra pinezki
     * na parterze nie mają, a na 1 piętrze mają; zamknięty arkusz i brak planu zdejmują pinezkę.
     */
    @Test
    fun pinsSignOnShownFloor() {
        val chosen = mutableMapOf<String, SelectedPlanSign?>()
        compose.setContent {
            chosen["toaleta"] = SIGN_PLAN.chosenSign("wc")
            chosen["schody na parterze"] = SIGN_PLAN.chosenSign("schody")
            chosen["schody na 1 piętrze"] = SIGN_PLAN.copy(floor = "f1").chosenSign("schody")
            chosen["arkusz zamknięty"] = SIGN_PLAN.chosenSign(null)
            chosen["bez planu"] = null.chosenSign("wc")
        }
        compose.waitForIdle()
        assertEquals("toaleta", SelectedPlanSign("wc", center, "Toaleta dostosowana"), chosen["toaleta"])
        assertNull("zmiana piętra zdejmuje pinezkę", chosen["schody na parterze"])
        assertEquals("schody", SelectedPlanSign("schody", center, "Schody"), chosen["schody na 1 piętrze"])
        assertNull("zamknięcie arkusza zdejmuje pinezkę", chosen["arkusz zamknięty"])
        assertNull("bez planu nie ma pinezki", chosen["bez planu"])
    }

    /** Wiersz: TalkBack czyta rodzaj znaku, piętro i budynek: „Zaznaczona winda: parter, budynek A-1”. */
    @Test
    fun describesChosenSign() {
        compose.setContent {
            Box {
                PlanSignDescription(SIGN_PLAN, SelectedPlanSign("winda", center, "Winda"))
                PlanSignDescription(SIGN_PLAN.copy(floor = "f1"), SelectedPlanSign("schody", center, "Schody"))
            }
        }
        compose.onNodeWithContentDescription("Zaznaczona winda: parter, budynek A-1").assertExists()
        compose.onNodeWithContentDescription("Zaznaczone schody: 1 piętro, budynek A-1").assertExists()
    }
}
