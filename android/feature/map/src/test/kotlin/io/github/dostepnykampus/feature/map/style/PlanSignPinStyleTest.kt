/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.map.style.expression
import io.github.dostepnykampus.core.map.style.numbers
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.SelectedPlanSign
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Wybrany znak planu ma pinezkę czubkiem w punkcie znaku i podpis z nazwą znaku pod znakiem. Kontur
 * „Budynek testowy” (nie dane PWr).
 *
 * Wymagania: US16.1, NFR-21
 */
class PlanSignPinStyleTest {
    private val data = campusMapData(styleCatalog())
    private val point = GeoPoint(longitude = 17.1, latitude = 51.1)
    private val stairs = SelectedPlanSign(id = "schody", location = point, label = "Schody")

    /** Wiersz: wybrane schody → jedna pinezka w punkcie znaku, podpis „Schody” pod znakiem. */
    @Test
    fun pinsChosenPlanSign() {
        val look = selectionLook(data, data.selection().copy(planSign = stairs))
        val feature =
            look.chosenPoint.data
                .getValue("features")
                .jsonArray
                .single()
                .jsonObject
        val geometry = feature.getValue("geometry").jsonObject
        val tip = geometry.getValue("coordinates").jsonArray
        val properties = feature.getValue("properties").jsonObject
        val label = properties.getValue(LABEL).jsonPrimitive.content
        assertEquals(listOf(17.1, 51.1), tip.map { it.jsonPrimitive.double }, "czubek pinezki w punkcie znaku")
        assertEquals("Schody", label, "podpis to nazwa znaku")
        assertEquals(expression("literal", numbers(0.0, 0.0)), pinOffset(look), "pinezka bez przesunięcia")
        val below = expression("literal", numbers(0.0, PLAN_SIGN_DP / 2 + 2))
        assertEquals(below, captionOffset(look), "podpis pod znakiem planu")
    }

    /** Wiersz: arkusz zamknięty (bez znaku w zaznaczeniu) → bez pinezki. */
    @Test
    fun dropsPinWithoutChosenSign() {
        val look = selectionLook(data, data.selection())
        val chosen = look.chosenPoint.data
        val features = chosen.getValue("features").jsonArray
        assertTrue(features.isEmpty(), "bez pinezki")
    }
}
