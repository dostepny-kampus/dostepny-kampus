/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.submission

import io.github.dostepnykampus.core.data.location.QuickLocation
import io.github.dostepnykampus.core.data.photo.PhotoResult
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.core.data.submission.sync.SavedSubmission
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Rozmowa kończy się zgłoszeniem szybkim w kolejce, z atrapami aparatu i kolejki.
 *
 * Wymagania: US4.2, US4.3, BR-8, BR-14
 */
class VoiceQuickReportTest {
    private val saved = mutableListOf<Pair<SubmissionContent, List<PendingPhotoDraft>>>()
    private val queue =
        VoiceSubmissionQueue { content, photos ->
            saved += content to photos
            SavedSubmission(id = "zgloszenie-${saved.size}")
        }
    private val action =
        DialogueAction.SaveQuickReport(buildingSymbol = "A-1", barrierGroup = "TOILETS", note = "brak poręczy")
    private val location =
        QuickLocation(
            point = GeoPoint(longitude = 17.06, latitude = 51.11),
            accuracyMeters = 8.0,
            isInBuilding = true,
            buildingSymbol = "A-1",
        )

    /** Wiersz: zdjęcie i zapis → zgłoszenie szybkie w kolejce z grupą, miejscem i zdjęciem, bez piętra. */
    @Test
    fun savesQuickReportInQueue() =
        runTest {
            val report = report(ready = true)

            report.takePhoto()
            val result = report.save(action = action, location = location)

            assertEquals(VoiceSaveResult.Saved(SavedSubmission(id = "zgloszenie-1")), result, "wynik zapisu")
            val (content, photos) = saved.single()
            assertEquals(SubmissionKind.QUICK, content.kind, "rodzaj zgłoszenia")
            assertEquals(BarrierGroup.TOILETS, content.barrierGroup, "grupa barier z dialogu")
            assertEquals(location.point, content.location, "miejsce z pozycji")
            assertEquals(8.0, content.accuracyMeters, "dokładność pozycji")
            assertEquals(listOf("zdjecie-1"), content.photoIds, "zdjęcie z aparatu")
            assertNull(content.floor, "dialog nie pyta o piętro")
            val expected = PendingPhotoDraft(photoId = "zdjecie-1", path = "zdjecia/zdjecie-1.jpg")
            assertEquals(listOf(expected), photos, "plik zdjęcia w kolejce")
        }

    /** Wiersz: bez gotowego zdjęcia (osoba zamknęła aparat) nic nie trafia do kolejki. Wymagania: BR-8 */
    @Test
    fun keepsQueueWithoutPhoto() =
        runTest {
            val report = report(ready = false)

            assertTrue(report.takePhoto() is PhotoResult.Cancelled, "rezygnacja z aparatu")
            assertEquals(VoiceSaveResult.NoPhoto, report.save(action = action, location = location), "brak zdjęcia")
            assertTrue(saved.isEmpty(), "kolejka bez zgłoszenia")
        }

    /** Wiersz: grupa spoza kontraktu API → bez zapisu, aplikacja nie zgaduje grupy. */
    @Test
    fun refusesUnknownGroup() =
        runTest {
            val report = report(ready = true)
            report.takePhoto()

            val result = report.save(action = action.copy(barrierGroup = "schody"), location = location)

            assertEquals(VoiceSaveResult.UnknownGroup, result, "grupa spoza kontraktu")
            assertTrue(saved.isEmpty(), "kolejka bez zgłoszenia")
        }

    private fun report(ready: Boolean): VoiceQuickReport {
        var count = 0
        return VoiceQuickReport(
            camera = { request ->
                if (ready) {
                    val photo = PendingPhotoDraft(photoId = request.photoId, path = "zdjecia/${request.photoId}.jpg")
                    PhotoResult.Ready(request = request, photo = photo)
                } else {
                    PhotoResult.Cancelled(request)
                }
            },
            queue = queue,
            newPhotoId = { "zdjecie-${++count}" },
        )
    }
}
