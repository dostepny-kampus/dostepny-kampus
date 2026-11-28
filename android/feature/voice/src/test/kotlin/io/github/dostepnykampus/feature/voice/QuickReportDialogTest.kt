/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Rozmowy dialogu zgłoszenia szybkiego do wypełnienia grupy barier. */
class QuickReportDialogTest {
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
            QuickReportDialog.BarrierGroupFilled(QuickReportFrame(BarrierGroup.VERTICAL_CIRCULATION)),
            filled,
            "Odpowiedź wypełnia slot grupy",
        )
        assertEquals(DialogPrompt.BARRIER_GROUP_FILLED, filled.prompt, "Dialog potwierdza grupę")
    }

    @Test
    fun groupInFirstSentence() {
        assertEquals(
            QuickReportDialog.BarrierGroupFilled(QuickReportFrame(BarrierGroup.ENTRANCE_AND_DOORS)),
            startQuickReport("Zgłoś za wąskie drzwi"),
            "Grupa z pierwszego zdania pomija pytanie",
        )
    }

    @Test
    fun asksAgainWithoutGroup() {
        val asking = startQuickReport("zgłoś barierę")
        listOf("", "nie wiem", "drzwi i winda").forEach { answer ->
            assertEquals(asking, asking.answer(answer), "Bez jednej grupy dialog dalej pyta: „$answer”")
        }
    }

    @Test
    fun filledGroupStaysFilled() {
        val filled = startQuickReport("toaleta jest zamknięta")
        assertEquals(filled, filled.answer("schody"), "Kolejna wypowiedź nie zmienia wypełnionej grupy")
    }
}
