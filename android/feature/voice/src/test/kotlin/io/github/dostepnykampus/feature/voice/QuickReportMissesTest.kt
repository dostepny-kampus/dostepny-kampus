/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Ścieżki błędów rozpoznania: pytanie innymi słowami, przejście do V4, cisza i szum. */
class QuickReportMissesTest {
    private val full = QuickReportFrame(barrierGroup = BarrierGroup.TOILETS, photoId = "zdjecie-1")
    private val asking = QuickReportDialog.AskingBarrierGroup(QuickReportFrame())

    @Test
    fun firstMissRephrases() {
        val again = asking.answer("bla bla")
        assertEquals(QuickReportDialog.AskingBarrierGroup(QuickReportFrame(), misses = 1), again, "Druga próba")
        assertEquals(DialogPrompt.ASK_BARRIER_GROUP_AGAIN, again.prompt, "Pytanie innymi słowami")
    }

    @Test
    fun secondMissOpensForm() {
        val form = asking.answer("bla bla").answer("coś tam")
        assertEquals(QuickReportDialog.ToForm(QuickReportFrame()), form, "Po dwóch próbach formularz V4")
        assertEquals(DialogPrompt.TO_FORM, form.prompt, "Zapowiedź formularza")
    }

    /**
     * Dwie nierozpoznane odpowiedzi przy potwierdzeniu prowadzą do V4 z grupą i zdjęciem.
     * Scenariusz (częściowo): glos-zgloszenie-szybkie.feature: Po dwóch nierozpoznanych odpowiedziach aplikacja przechodzi do kroków V4
     *
     * Wymagania: US19.5
     */
    @Test
    fun formKeepsFilledSlots() {
        val confirming = QuickReportDialog.Confirming(full)
        val again = confirming.answer("hmm")
        assertEquals(DialogPrompt.CONFIRM_AGAIN, again.prompt, "Pytanie o wysłanie innymi słowami")
        assertEquals(QuickReportDialog.ToForm(full), again.answer("eee"), "Formularz z grupą i zdjęciem")
    }

    @Test
    fun photoMissRephrases() {
        val missing = QuickReportDialog.PhotoMissing(full.copy(photoId = null))
        val again = missing.answer("może później")
        assertEquals(DialogPrompt.PHOTO_MISSING_AGAIN, again.prompt, "Propozycja zdjęcia innymi słowami")
        assertEquals(
            QuickReportDialog.AwaitingPhoto(missing.frame),
            again.answer("tak"),
            "Zrozumiana odpowiedź wraca do zwykłej ścieżki",
        )
    }

    @Test
    fun silenceIsNoAnswer() {
        listOf("", "   ", "...", "?!").forEach { noise ->
            assertEquals(asking, asking.answer(noise), "Cisza albo szum nie liczy się: „$noise”")
        }
        val again = asking.answer("bla")
        assertEquals(again, again.answer(""), "Cisza po błędzie nie prowadzi do V4")
    }

    @Test
    fun understoodAnswerResetsMisses() {
        val understood = asking.answer("bla").answer("winda")
        assertEquals(
            QuickReportDialog.AwaitingPhoto(QuickReportFrame(BarrierGroup.VERTICAL_CIRCULATION)),
            understood,
            "Zrozumiana grupa prowadzi dalej",
        )
        assertEquals(0, understood.misses, "Nowy krok zaczyna bez błędów")
    }

    @Test
    fun noAfterMissIsMiss() {
        val again = asking.answer("bla")
        assertEquals(QuickReportDialog.ToForm(QuickReportFrame()), again.answer("nie"), "„Nie” bez grupy to błąd")
    }

    @Test
    fun commandsWorkAfterMiss() {
        val again = asking.answer("bla")
        assertEquals(again, again.answer("powtórz"), "Powtórz zostawia pytanie innymi słowami")
        assertEquals(QuickReportDialog.Cancelled(again.frame), again.answer("anuluj"), "Anuluj po błędzie")
    }

    @Test
    fun formIsFinal() {
        val form = QuickReportDialog.ToForm(full)
        assertEquals(form, form.answer("tak"), "Po przejściu do V4 dialog nie odpowiada")
    }

    @Test
    fun rephrasedTexts() {
        assertEquals(
            "Nie rozumiem. Wysłać zgłoszenie: toalety? Powiedz tak albo nie.",
            QuickReportDialog.Confirming(full, misses = 1).spokenText(),
            "Podsumowanie innymi słowami",
        )
        assertEquals(
            "Nie rozumiem odpowiedzi. Otwieram formularz zgłoszenia z tym, co już mam.",
            QuickReportDialog.ToForm(full).spokenText(),
            "Zapowiedź V4",
        )
    }
}
