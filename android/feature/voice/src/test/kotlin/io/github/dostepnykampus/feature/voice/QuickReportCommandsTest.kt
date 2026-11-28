/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Rozmowy z potwierdzeniem przed wysłaniem i poleceniami „anuluj”, „powtórz”, „wróć”. */
class QuickReportCommandsTest {
    private val full = QuickReportFrame(barrierGroup = BarrierGroup.TOILETS, photoId = "zdjecie-1")
    private val confirming = QuickReportDialog.Confirming(full)

    private val everyState =
        listOf(
            QuickReportDialog.AskingBarrierGroup(QuickReportFrame()),
            QuickReportDialog.AwaitingPhoto(full.copy(photoId = null)),
            QuickReportDialog.PhotoMissing(full.copy(photoId = null)),
            confirming,
        )

    @Test
    fun yesConfirmsReport() {
        assertEquals(QuickReportDialog.Confirmed(full), confirming.answer("Tak, poproszę."), "„Tak” potwierdza")
    }

    @Test
    fun noReturnsToGroupKeepingPhoto() {
        val asking = confirming.answer("nie")
        assertEquals(QuickReportDialog.AskingBarrierGroup(full), asking, "„Nie” wraca do pytania o grupę")

        assertEquals(
            QuickReportDialog.Confirming(full.copy(barrierGroup = BarrierGroup.VERTICAL_CIRCULATION)),
            asking.answer("winda"),
            "Nowa grupa zastępuje poprzednią, a zdjęcie zostaje",
        )
    }

    @Test
    fun cancelInEveryState() {
        everyState.forEach { state ->
            assertEquals(QuickReportDialog.Cancelled(state.frame), state.answer("Anuluj zgłoszenie"), "Anuluj w $state")
        }
    }

    @Test
    fun repeatInEveryState() {
        everyState.forEach { state ->
            assertEquals(state, state.answer("powtórz"), "Powtórz zostawia stan, więc dialog mówi to samo: $state")
        }
    }

    @Test
    fun backStepsWithoutLosingSlots() {
        val awaiting = confirming.answer("wróć")
        assertEquals(QuickReportDialog.AwaitingPhoto(full), awaiting, "Z potwierdzenia do zdjęcia")
        assertEquals(QuickReportDialog.AskingBarrierGroup(full), awaiting.answer("cofnij"), "Ze zdjęcia do grupy")

        val missing = QuickReportDialog.PhotoMissing(full.copy(photoId = null))
        assertEquals(QuickReportDialog.AskingBarrierGroup(missing.frame), missing.answer("wróć"), "Z braku zdjęcia")
        val first = QuickReportDialog.AskingBarrierGroup(QuickReportFrame())
        assertEquals(first, first.answer("wróć"), "Pierwszy krok zostaje")
    }

    @Test
    fun closedCameraKeepsOldPhoto() =
        runTest {
            val awaiting = confirming.answer("wróć") as QuickReportDialog.AwaitingPhoto

            assertEquals(confirming, awaiting.takePhoto(FakeDialogCamera(null)), "Wcześniejsze zdjęcie zostaje")
        }

    @Test
    fun finishedDialogIgnoresAnswers() {
        listOf(QuickReportDialog.Confirmed(full), QuickReportDialog.Cancelled(full)).forEach { state ->
            listOf("anuluj", "wróć", "tak").forEach { answer ->
                assertEquals(state, state.answer(answer), "Zakończony dialog nie zmienia się po „$answer”")
            }
        }
    }
}
