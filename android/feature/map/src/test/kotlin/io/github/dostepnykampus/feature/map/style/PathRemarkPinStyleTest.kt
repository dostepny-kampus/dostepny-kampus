/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.map.style

import io.github.dostepnykampus.core.map.style.RAMP_SIGN_DP
import io.github.dostepnykampus.core.map.style.expression
import io.github.dostepnykampus.core.map.style.numbers
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.feature.map.campus.SelectedSign
import io.github.dostepnykampus.feature.map.campus.campusMapData
import io.github.dostepnykampus.feature.map.campus.selection
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Wybrany znak „Uwaga na ścieżce” ma pinezkę czubkiem w punkcie znaku i podpis „Uwaga na ścieżce” pod znakiem.
 * Kontur „Budynek testowy” (nie dane PWr).
 *
 * Wymagania: US1.4, NFR-21
 */
class PathRemarkPinStyleTest {
    private val data = campusMapData(styleCatalog())
    private val point = GeoPoint(longitude = 17.1, latitude = 51.1)

    /** Wiersz: wybrana uwaga → jedna pinezka w punkcie znaku, podpis „Uwaga na ścieżce” pod znakiem. */
    @Test
    fun pinsChosenRemark() {
        val remark = SelectedSign(id = "s-1", location = point, label = "Uwaga na ścieżce")
        val look = selectionLook(data, data.selection().copy(pathRemark = remark))
        val feature =
            look.chosenPoint.data
                .getValue("features")
                .jsonArray
                .single()
                .jsonObject
        val tip = feature.getValue("geometry").jsonObject.getValue("coordinates").jsonArray
        val label = feature.getValue("properties").jsonObject.getValue(LABEL).jsonPrimitive.content
        assertEquals(listOf(17.1, 51.1), tip.map { it.jsonPrimitive.double }, "czubek pinezki w punkcie znaku")
        assertEquals("Uwaga na ścieżce", label, "podpis to nazwa znaku")
        val below = expression("literal", numbers(0.0, RAMP_SIGN_DP / 2 + 2))
        assertEquals(below, captionOffset(look), "podpis pod znakiem uwagi")
    }
}
