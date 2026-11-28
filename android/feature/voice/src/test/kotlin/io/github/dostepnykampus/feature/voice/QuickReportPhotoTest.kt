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

/** Rozmowy dialogu zgłoszenia szybkiego z krokiem zdjęcia. */
class QuickReportPhotoTest {
    private val awaiting = QuickReportDialog.AwaitingPhoto(QuickReportFrame(BarrierGroup.ENTRANCE_AND_DOORS))

    @Test
    fun photoFillsFrame() =
        runTest {
            val camera = FakeDialogCamera("zdjecie-1")
            val dialog = startQuickReport("za wąskie drzwi") as QuickReportDialog.AwaitingPhoto

            assertEquals(
                QuickReportDialog.Confirming(
                    QuickReportFrame(barrierGroup = BarrierGroup.ENTRANCE_AND_DOORS, photoId = "zdjecie-1"),
                ),
                dialog.takePhoto(camera),
                "Zdjęcie z aparatu wypełnia ramkę i prowadzi do potwierdzenia",
            )
            assertEquals(1, camera.launches, "Aparat uruchomiony raz")
        }

    @Test
    fun cancelledCameraReturnsToDialog() =
        runTest {
            val missing = awaiting.takePhoto(FakeDialogCamera(null))
            assertEquals(QuickReportDialog.PhotoMissing(awaiting.frame), missing, "Zamknięty aparat wraca do dialogu")

            assertEquals(awaiting, missing.answer("Tak, proszę."), "„Tak” wraca do zdjęcia")
        }

    @Test
    fun secondTryAfterCancel() =
        runTest {
            val camera = FakeDialogCamera(null, "zdjecie-2")
            val retry = awaiting.takePhoto(camera).answer("tak") as QuickReportDialog.AwaitingPhoto

            assertEquals(
                QuickReportDialog.Confirming(awaiting.frame.copy(photoId = "zdjecie-2")),
                retry.takePhoto(camera),
                "Druga próba po zamknięciu aparatu daje zdjęcie",
            )
            assertEquals(2, camera.launches, "Aparat uruchomiony dwa razy")
        }

    @Test
    fun otherAnswersKeepState() {
        val missing = QuickReportDialog.PhotoMissing(awaiting.frame)
        listOf("", "nie wiem", "schody").forEach { answer ->
            val expected = missing.copy(misses = if (answer.isEmpty()) 0 else 1)
            assertEquals(expected, missing.answer(answer), "Bez „tak” dialog dalej proponuje zdjęcie: „$answer”")
        }
        val confirming = QuickReportDialog.Confirming(awaiting.frame.copy(photoId = "p"))
        val expected = confirming.copy(misses = 1)
        assertEquals(expected, confirming.answer("schody"), "Przy potwierdzeniu inna wypowiedź to błąd rozpoznania")
        assertEquals(awaiting, awaiting.answer("tak"), "W oczekiwaniu na aparat wypowiedź nic nie zmienia")
    }
}
