/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Teksty odpowiedzi dialogu z zasobów modułu. */
class DialogPromptTest {
    @Test
    fun asksForGroupWithExamples() {
        assertEquals(
            "Jaka to bariera? Na przykład drzwi, schody, winda, próg, toaleta albo oznakowanie.",
            startQuickReport("zgłoś barierę").spokenText(),
            "Pytanie o grupę z przykładami słów",
        )
    }

    @Test
    fun confirmsEveryGroupByName() {
        BarrierGroup.entries.forEach { group ->
            val text = QuickReportDialog.AwaitingPhoto(QuickReportFrame(group)).spokenText()
            assertTrue(
                text.matches(Regex("""Rozumiem: \p{L}[^{}]+\. Teraz zrób zdjęcie bariery\.""")),
                "Potwierdzenie grupy $group: $text",
            )
        }
        assertEquals(
            "Rozumiem: wejście i drzwi. Teraz zrób zdjęcie bariery.",
            startQuickReport("za wąskie drzwi").spokenText(),
            "Nazwa grupy z zasobów",
        )
    }

    @Test
    fun photoStepTexts() {
        val frame = QuickReportFrame(barrierGroup = BarrierGroup.TOILETS, photoId = "p1")
        assertEquals(
            "Zgłoszenie wymaga zdjęcia. Zrobić je teraz? Powiedz tak.",
            QuickReportDialog.PhotoMissing(frame).spokenText(),
            "Propozycja ponownego zdjęcia",
        )
        assertEquals(
            "Zgłaszam: toalety, ze zdjęciem. Wysłać? Powiedz tak albo nie.",
            QuickReportDialog.Confirming(frame).spokenText(),
            "Podsumowanie jednym zdaniem przed wysłaniem",
        )
        assertEquals("Wysyłam zgłoszenie.", QuickReportDialog.Confirmed(frame).spokenText(), "Po potwierdzeniu")
        assertEquals("Zgłoszenie anulowane.", QuickReportDialog.Cancelled(frame).spokenText(), "Po anulowaniu")
    }
}
