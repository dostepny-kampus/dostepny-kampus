/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Rozmowy dialogu zgłoszenia szybkiego: grupa barier. */
class QuickReportDialogTest {
    /**
     * Bez grupy w pierwszym zdaniu dialog pyta o nią, a odpowiedź wypełnia grupę.
     * Scenariusz (częściowo): glos-zgloszenie-szybkie.feature: Dialog pyta o grupę barier tylko wtedy, gdy jej brakuje
     *
     * Wymagania: US19.2
     */
    @Test
    fun asksForGroupThenFillsIt() {
        val asking = startQuickReport("Zgłoś barierę")
        assertEquals(
            QuickReportDialog.AskingBarrierGroup(QuickReportFrame()),
            asking,
            "Bez grupy w pierwszym zdaniu dialog pyta o grupę",
        )
        assertEquals(DialogPrompt.ASK_BARRIER_GROUP, asking.prompt, "Pytanie o grupę barier")

        val filled = asking.answer("Schody")
        assertEquals(
            QuickReportDialog.AwaitingPhoto(QuickReportFrame(BarrierGroup.VERTICAL_CIRCULATION)),
            filled,
            "Odpowiedź wypełnia slot grupy i prowadzi do zdjęcia",
        )
        assertEquals(DialogPrompt.ASK_PHOTO, filled.prompt, "Dialog potwierdza grupę i prosi o zdjęcie")
    }

    @Test
    fun groupInFirstSentence() {
        assertEquals(
            QuickReportDialog.AwaitingPhoto(QuickReportFrame(BarrierGroup.ENTRANCE_AND_DOORS)),
            startQuickReport("Zgłoś za wąskie drzwi"),
            "Grupa z pierwszego zdania pomija pytanie",
        )
    }

    @Test
    fun asksAgainWithoutGroup() {
        val asking = startQuickReport("zgłoś barierę")
        listOf("", "nie wiem", "drzwi i winda").forEach { answer ->
            val misses = if (answer.isEmpty()) 0 else 1
            val expected = QuickReportDialog.AskingBarrierGroup(asking.frame, misses = misses)
            assertEquals(expected, asking.answer(answer), "Bez jednej grupy dialog dalej pyta: „$answer”")
        }
    }

    @Test
    fun filledGroupStaysFilled() {
        val filled = startQuickReport("toaleta jest zamknięta")
        assertEquals(filled, filled.answer("schody"), "W oczekiwaniu na aparat wypowiedź nie zmienia grupy")
    }
}
