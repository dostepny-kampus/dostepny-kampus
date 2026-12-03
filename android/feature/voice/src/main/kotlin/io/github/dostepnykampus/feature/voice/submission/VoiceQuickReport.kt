/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.submission

import io.github.dostepnykampus.core.data.location.QuickLocation
import io.github.dostepnykampus.core.data.photo.PhotoCapture
import io.github.dostepnykampus.core.data.photo.PhotoRequest
import io.github.dostepnykampus.core.data.photo.PhotoResult
import io.github.dostepnykampus.core.data.submission.content.QuickPlace
import io.github.dostepnykampus.core.data.submission.content.quickContent
import io.github.dostepnykampus.core.data.submission.sync.PendingPhotoDraft
import io.github.dostepnykampus.core.data.submission.sync.SavedSubmission
import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import java.util.UUID

/**
 * Kolejka zgłoszeń widziana przez dialog. Adapter w `app` opiera się na `SubmissionQueue` z `:core:data`, tej samej
 * kolejce, do której zapisuje zgłoszenie szybkie V4.
 *
 * Wymagania: NFR-7, US8.3
 */
fun interface VoiceSubmissionQueue {
    /**
     * Zapisuje treść [content] ze zdjęciami [photos] w kolejce do wysłania.
     *
     * @param content treść zgłoszenia
     * @param photos zdjęcia zgłoszenia
     * @return zapisane zgłoszenie z identyfikatorem
     */
    suspend fun save(content: SubmissionContent, photos: List<PendingPhotoDraft>): SavedSubmission
}

/** Wynik zapisu zgłoszenia z dialogu. Wymagania: US4.2, US4.3 */
sealed interface VoiceSaveResult {
    /**
     * Zgłoszenie czeka w kolejce na wysłanie.
     *
     * @property submission zapisane zgłoszenie
     */
    data class Saved(val submission: SavedSubmission) : VoiceSaveResult

    /**
     * Dialog doszedł do zapisu bez zrobionego zdjęcia; zgłoszenie wymaga co najmniej jednego.
     *
     * Wymagania: BR-8
     */
    data object NoPhoto : VoiceSaveResult

    /** Serwer podał grupę barier spoza kontraktu API; aplikacja nie zgaduje grupy. */
    data object UnknownGroup : VoiceSaveResult
}

/**
 * Zgłoszenie szybkie z dialogu: zdjęcie przez wspólny kontrakt aparatu, treść z tej samej fabryki co V4 i zapis do
 * tej samej kolejki. Budynek ustala serwer z miejsca, jak w V4; dialog nie pyta o piętro, więc zgłoszenie idzie bez
 * piętra.
 *
 * Wymagania: US4.2, US4.3, BR-8, BR-14, NFR-27
 *
 * @param camera aparat z `:core:data`
 * @param queue kolejka zgłoszeń
 * @param newPhotoId identyfikator nadawany zdjęciu przed uruchomieniem aparatu
 */
class VoiceQuickReport(
    private val camera: PhotoCapture,
    private val queue: VoiceSubmissionQueue,
    private val newPhotoId: () -> String = { UUID.randomUUID().toString() },
) {
    private var photo: PendingPhotoDraft? = null

    /**
     * Robi zdjęcie po czynności „poproś o zdjęcie”. Gotowe zdjęcie zastępuje wcześniejsze z tej rozmowy.
     *
     * @return wynik tej próby
     */
    suspend fun takePhoto(): PhotoResult {
        val result = camera.capture(PhotoRequest(newPhotoId()))
        if (result is PhotoResult.Ready) photo = result.photo
        return result
    }

    /**
     * Zapisuje zgłoszenie z czynności [action] w miejscu [location] ze zdjęciem z [takePhoto].
     *
     * @param action czynność zapisu z grupą barier
     * @param location bieżąca pozycja z `:core:data`
     * @return wynik zapisu
     */
    suspend fun save(action: DialogueAction.SaveQuickReport, location: QuickLocation): VoiceSaveResult {
        val taken = photo
        val group = BarrierGroup.entries.firstOrNull { it.name == action.barrierGroup }
        return when {
            taken == null -> VoiceSaveResult.NoPhoto
            group == null -> VoiceSaveResult.UnknownGroup
            else -> VoiceSaveResult.Saved(saveWith(taken = taken, group = group, location = location))
        }
    }

    private suspend fun saveWith(
        taken: PendingPhotoDraft,
        group: BarrierGroup,
        location: QuickLocation,
    ): SavedSubmission {
        val place =
            QuickPlace(
                point = location.point,
                accuracyMeters = location.accuracyMeters,
                isInBuilding = location.isInBuilding,
            )
        val content = quickContent(group = group, photoIds = listOf(taken.photoId), place = place)
        val saved = queue.save(content = content, photos = listOf(taken))
        photo = null
        return saved
    }
}
