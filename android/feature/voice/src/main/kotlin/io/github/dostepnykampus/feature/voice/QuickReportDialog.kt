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

    /** Grupa i zdjęcie są wypełnione; dialog streszcza zgłoszenie i pyta, czy je wysłać. */
    data class Confirming(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.CONFIRM
    }

    /**
     * Osoba potwierdziła zgłoszenie.
     *
     * TODO(#1526): zapis zgłoszenia i zdjęcia przez wspólne API.
     */
    data class Confirmed(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.CONFIRMED
    }

    /** Osoba anulowała zgłoszenie. */
    data class Cancelled(override val frame: QuickReportFrame) : QuickReportDialog {
        override val prompt: DialogPrompt get() = DialogPrompt.CANCELLED
    }
}

/** Rozpoczyna dialog od pierwszej wypowiedzi [text]; grupa podana w niej pomija pytanie o grupę. */
fun startQuickReport(text: String): QuickReportDialog = fill(frame = QuickReportFrame(), text = text)

/**
 * Przejście po odpowiedzi [text]; po każdym dialog wypowiada `prompt` nowego stanu. „Anuluj”, „powtórz”
 * i „wróć” działają w każdym stanie, a „wróć” cofa o krok bez utraty wypełnionych slotów. „Nie” przy
 * potwierdzeniu wraca do pytania o grupę; nowa grupa zastępuje poprzednią, a zdjęcie zostaje.
 *
 * TODO(#1525): pytanie innymi słowami i przejście do V4 po nieudanych próbach.
 */
fun QuickReportDialog.answer(text: String): QuickReportDialog {
    if (this is QuickReportDialog.Confirmed || this is QuickReportDialog.Cancelled) return this
    return when (recognizeSpeechCommand(text)) {
        SpeechCommand.CANCEL -> QuickReportDialog.Cancelled(frame)
        SpeechCommand.REPEAT -> this
        SpeechCommand.BACK -> back()
        SpeechCommand.YES, SpeechCommand.NO, null -> step(text = text)
    }
}

/** Uruchamia aparat; bez nowego zdjęcia wraca do dialogu, a wcześniejsze zdjęcie zostaje w ramce. */
suspend fun QuickReportDialog.AwaitingPhoto.takePhoto(camera: DialogCamera): QuickReportDialog {
    val photoId = camera.takePhoto()
    return when {
        photoId != null -> QuickReportDialog.Confirming(frame.copy(photoId = photoId))
        frame.photoId != null -> QuickReportDialog.Confirming(frame)
        else -> QuickReportDialog.PhotoMissing(frame)
    }
}

private fun QuickReportDialog.step(text: String): QuickReportDialog =
    when (this) {
        is QuickReportDialog.AskingBarrierGroup -> fill(frame = frame, text = text)
        is QuickReportDialog.PhotoMissing -> retryPhoto(text = text)
        is QuickReportDialog.Confirming -> confirm(text = text)
        is QuickReportDialog.AwaitingPhoto, is QuickReportDialog.Confirmed, is QuickReportDialog.Cancelled -> this
    }

private fun QuickReportDialog.back(): QuickReportDialog =
    when (this) {
        is QuickReportDialog.AwaitingPhoto -> QuickReportDialog.AskingBarrierGroup(frame)
        is QuickReportDialog.PhotoMissing -> QuickReportDialog.AskingBarrierGroup(frame)
        is QuickReportDialog.Confirming -> QuickReportDialog.AwaitingPhoto(frame)
        is QuickReportDialog.AskingBarrierGroup, is QuickReportDialog.Confirmed, is QuickReportDialog.Cancelled -> this
    }

private fun QuickReportDialog.PhotoMissing.retryPhoto(text: String): QuickReportDialog =
    if (recognizeSpeechCommand(text) == SpeechCommand.YES) QuickReportDialog.AwaitingPhoto(frame) else this

private fun QuickReportDialog.Confirming.confirm(text: String): QuickReportDialog =
    when (recognizeSpeechCommand(text)) {
        SpeechCommand.YES -> QuickReportDialog.Confirmed(frame)
        SpeechCommand.NO -> QuickReportDialog.AskingBarrierGroup(frame)
        SpeechCommand.CANCEL, SpeechCommand.REPEAT, SpeechCommand.BACK, null -> this
    }

private fun fill(frame: QuickReportFrame, text: String): QuickReportDialog {
    val group = recognizeBarrierGroup(text) ?: return QuickReportDialog.AskingBarrierGroup(frame)
    val filled = frame.copy(barrierGroup = group)
    return if (filled.photoId == null) QuickReportDialog.AwaitingPhoto(filled) else QuickReportDialog.Confirming(filled)
}
