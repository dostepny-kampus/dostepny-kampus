/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.capture.report.edit

import io.github.dostepnykampus.core.data.barrier.AcceptedBarrier
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.Severity
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Miejsce na C2 przy poprawianiu zgłoszenia przyjętego z karty. Wymagania: BR-18, US6.5 */
class AcceptedReplaceMappingTest {
    /** Wiersz: „Popraw zgłoszenie” pokazuje dokładność i ręczną poprawkę zapisane w zgłoszeniu. */
    @Test
    fun keepsSavedAccuracy() {
        val place = barrier(accuracy = 1.0, isManual = true).toReplaceUiState().form.place

        assertEquals(1.0 to true, place.accuracyMeters to place.isManualCorrection, "dokładność i poprawka zgłoszenia")
    }

    /** Wiersz: zgłoszenie bez dokładności, np. szybkie, daje 0 m jak dotąd. */
    @Test
    fun givesZeroWithoutAccuracy() {
        val place = barrier(accuracy = null, isManual = false).toReplaceUiState().form.place

        assertEquals(0.0, place.accuracyMeters, "dokładność zgłoszenia bez pomiaru")
    }

    private fun barrier(accuracy: Double?, isManual: Boolean) =
        AcceptedBarrier(
            id = "z1",
            location = GeoPoint(longitude = 17.06, latitude = 51.107),
            severity = Severity.HINDRANCE,
            type = null,
            buildingSymbol = "A-7",
            verifiedAt = null,
            accuracyMeters = accuracy,
            isManualCorrection = isManual,
        )
}
