/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

/** Nagranie jednej wypowiedzi: PCM 16 bitów, 16 kHz, mono. Adapter nad `InMemoryRecording` jest w `app`. */
fun interface VoiceRecorder {
    /** Nagrywa wypowiedź do końca i zwraca próbki. */
    suspend fun record(): ShortArray
}

/** Stan ekranu dialogu głosowego dla modelu widoku. */
sealed interface VoiceScreenState {
    /** Mikrofon nagrywa wypowiedź. */
    data object Listening : VoiceScreenState

    /** Nagranie czeka na wynik rozpoznawania mowy. */
    data object Recognizing : VoiceScreenState

    /** Dialog wypowiada `prompt` stanu [dialog] i pokazuje go na ekranie. */
    data class Asking(val dialog: QuickReportDialog) : VoiceScreenState

    /** Aparat jest otwarty; dialog czeka na zdjęcie. */
    data object TakingPhoto : VoiceScreenState

    /** Dialog [dialog] skończony: potwierdzony, anulowany albo przejście do V4 ([QuickReportDialog.ToForm]). */
    data class Finished(val dialog: QuickReportDialog) : VoiceScreenState

    /** Rozpoznawanie mowy niedostępne; aplikacja otwiera V4 z wypełnionymi slotami [frame]. */
    data class Unavailable(val frame: QuickReportFrame) : VoiceScreenState
}

/**
 * Jedna rozmowa zgłoszenia szybkiego: nagranie, rozpoznanie, odpowiedź dialogu mową i zdjęcie z aparatu, aż do
 * końca dialogu. Każdą zmianę stanu ekranu dostaje [onState]. Brak mowy powtarza pytanie bez liczenia błędu.
 *
 * TODO(#4900): próg braku mowy. TODO(#1533): komunikat przy niedostępnej usłudze mowy.
 * TODO(#1535): słuchanie dopiero po końcu mówienia.
 *
 * Wymagania: US4.3
 */
class VoiceDialogSession(
    private val recorder: VoiceRecorder,
    private val speechToText: SpeechToText,
    private val speech: SpeechOutput,
    private val camera: DialogCamera,
    private val onState: (VoiceScreenState) -> Unit,
) {
    /** Prowadzi rozmowę od pierwszej wypowiedzi do końca i zwraca stan końcowy ekranu. */
    suspend fun run(): VoiceScreenState {
        var dialog: QuickReportDialog? = null
        var heard = listen()
        while (heard !is SpeechResult.Unavailable) {
            if (heard is SpeechResult.Recognized) {
                val answered = withPhoto(dialog?.answer(heard.text) ?: startQuickReport(heard.text))
                if (answered.isFinished()) return finish(answered)
                dialog = answered
            }
            dialog?.let { ask(it) }
            heard = listen()
        }
        return show(VoiceScreenState.Unavailable(dialog?.frame ?: QuickReportFrame()))
    }

    private suspend fun listen(): SpeechResult {
        show(VoiceScreenState.Listening)
        val samples = recorder.record()
        show(VoiceScreenState.Recognizing)
        return speechToText.recognize(samples)
    }

    private suspend fun withPhoto(dialog: QuickReportDialog): QuickReportDialog {
        if (dialog !is QuickReportDialog.AwaitingPhoto) return dialog
        ask(dialog)
        show(VoiceScreenState.TakingPhoto)
        return dialog.takePhoto(camera)
    }

    private fun ask(dialog: QuickReportDialog) {
        show(VoiceScreenState.Asking(dialog))
        speech.speak(dialog.spokenText())
    }

    private fun finish(dialog: QuickReportDialog): VoiceScreenState {
        speech.speak(dialog.spokenText())
        return show(VoiceScreenState.Finished(dialog))
    }

    private fun show(state: VoiceScreenState): VoiceScreenState = state.also(onState)
}
