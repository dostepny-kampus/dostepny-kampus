/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup

/**
 * Ramka zgłoszenia szybkiego: sloty wypełniane z wypowiedzi osoby.
 * Pozycja przychodzi z V4 bez pytania, więc nie jest slotem dialogu.
 *
 * Wymagania: NFR-27, BR-8
 *
 * @property barrierGroup grupa barier; `null`, dopóki osoba jej nie podała
 * @property photoId identyfikator zrobionego zdjęcia; `null`, dopóki zdjęcia nie ma
 */
data class QuickReportFrame(val barrierGroup: BarrierGroup? = null, val photoId: String? = null)

/**
 * Stan dialogu zgłoszenia szybkiego. Przejścia są czystymi funkcjami, a zdjęcie robi [DialogCamera].
 *
 * Wymagania: US4.3
 */
sealed interface QuickReportDialog {
    /** Sloty wypełnione do tej pory. */
    val frame: QuickReportFrame

    /** Odpowiedź, którą dialog wypowiada w tym stanie. */
    val prompt: DialogPrompt

    /** Dialog pyta o grupę barier, bo pierwsza wypowiedź jej nie zawierała. */
    data class AskingBarrierGroup(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.ASK_BARRIER_GROUP
    }

    /** Grupa jest wypełniona; dialog czeka na zdjęcie z aparatu ([takePhoto]). */
    data class AwaitingPhoto(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.ASK_PHOTO
    }

    /** Aparat zamknięto bez zdjęcia; dialog proponuje zrobić je ponownie. */
    data class PhotoMissing(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.PHOTO_MISSING
    }

    /**
     * Grupa i zdjęcie są wypełnione.
     *
     * TODO(#1524): potwierdzenie przed wysłaniem.
     */
    data class PhotoTaken(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.PHOTO_TAKEN
    }
}

/** Rozpoczyna dialog od pierwszej wypowiedzi [text]; grupa podana w niej pomija pytanie o grupę. */
fun startQuickReport(text: String): QuickReportDialog = fill(frame = QuickReportFrame(), text = text)

/**
 * Przejście po odpowiedzi [text]. Bez jednej grupy dialog dalej pyta o grupę, a po zamknięciu aparatu
 * „tak” wraca do zdjęcia. W oczekiwaniu na aparat wypowiedź niczego nie zmienia.
 *
 * TODO(#1525): pytanie innymi słowami i przejście do V4 po nieudanych próbach.
 */
fun QuickReportDialog.answer(text: String): QuickReportDialog =
    when (this) {
        is QuickReportDialog.AskingBarrierGroup -> fill(frame = frame, text = text)
        is QuickReportDialog.PhotoMissing -> retryPhoto(text = text)
        is QuickReportDialog.AwaitingPhoto, is QuickReportDialog.PhotoTaken -> this
    }

private fun QuickReportDialog.PhotoMissing.retryPhoto(text: String): QuickReportDialog =
    if (recognizeSpeechCommand(text) == SpeechCommand.YES) QuickReportDialog.AwaitingPhoto(frame) else this

/** Uruchamia aparat i przechodzi do zrobionego zdjęcia albo, bez zdjęcia, z powrotem do dialogu. */
suspend fun QuickReportDialog.AwaitingPhoto.takePhoto(camera: DialogCamera): QuickReportDialog {
    val photoId = camera.takePhoto()
    return if (photoId == null) {
        QuickReportDialog.PhotoMissing(frame)
    } else {
        QuickReportDialog.PhotoTaken(frame.copy(photoId = photoId))
    }
}

private fun fill(frame: QuickReportFrame, text: String): QuickReportDialog {
    val filled = frame.copy(barrierGroup = frame.barrierGroup ?: recognizeBarrierGroup(text))
    return if (filled.barrierGroup == null) {
        QuickReportDialog.AskingBarrierGroup(filled)
    } else {
        QuickReportDialog.AwaitingPhoto(filled)
    }
}
