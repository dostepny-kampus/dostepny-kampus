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

/** Rozmowa zgłoszenia szybkiego z atrapami mikrofonu, rozpoznawania, mowy i aparatu. */
class VoiceDialogSessionTest {
    private val spoken = mutableListOf<String>()
    private val states = mutableListOf<VoiceScreenState>()
    private val full = QuickReportFrame(barrierGroup = BarrierGroup.VERTICAL_CIRCULATION, photoId = "p1")

    private fun session(stt: SpeechToText, camera: DialogCamera = FakeDialogCamera("p1")) =
        VoiceDialogSession(
            recorder = { ShortArray(SAMPLES) },
            speechToText = stt,
            speech = { text -> spoken.add(text) },
            camera = camera,
            onState = { states.add(it) },
        )

    private fun heard(vararg texts: String): Array<SpeechResult> =
        texts.map { SpeechResult.Recognized(it) }.toTypedArray()

    @Test
    fun confirmsWholeReport() =
        runTest {
            val end = session(FakeSpeechToText(*heard("zepsuta winda", "tak"))).run()
            assertEquals(VoiceScreenState.Finished(QuickReportDialog.Confirmed(full)), end, "Zgłoszenie potwierdzone")
            assertEquals(
                listOf(
                    "Rozumiem: schody, windy i pochylnie. Teraz zrób zdjęcie bariery.",
                    "Zgłaszam: schody, windy i pochylnie, ze zdjęciem. Wysłać? Powiedz tak albo nie.",
                    "Wysyłam zgłoszenie.",
                ),
                spoken,
                "Dialog mówi kolejne kroki",
            )
        }

    @Test
    fun statesFollowConversation() =
        runTest {
            session(FakeSpeechToText(*heard("zepsuta winda", "tak"))).run()
            val awaiting = QuickReportDialog.AwaitingPhoto(full.copy(photoId = null))
            assertEquals(
                listOf(
                    VoiceScreenState.Listening,
                    VoiceScreenState.Recognizing,
                    VoiceScreenState.Asking(awaiting),
                    VoiceScreenState.TakingPhoto,
                    VoiceScreenState.Asking(QuickReportDialog.Confirming(full)),
                    VoiceScreenState.Listening,
                    VoiceScreenState.Recognizing,
                    VoiceScreenState.Finished(QuickReportDialog.Confirmed(full)),
                ),
                states,
                "Słucham, rozpoznaję, pytanie, aparat, potwierdzenie",
            )
        }

    @Test
    fun asksForGroupWhenMissing() =
        runTest {
            val stt = FakeSpeechToText(*heard("zgłoś barierę", "winda", "tak"))
            session(stt).run()
            assertEquals(
                "Jaka to bariera? Na przykład drzwi, schody, winda, próg, toaleta albo oznakowanie.",
                spoken.first(),
                "Pierwsza wypowiedź bez grupy daje pytanie o grupę",
            )
            assertEquals(3, stt.recordings.size, "Trzy wypowiedzi")
        }

    @Test
    fun noSpeechRepeatsQuestion() =
        runTest {
            val first = SpeechResult.Recognized("zgłoś barierę")
            val end = session(FakeSpeechToText(first, SpeechResult.NoSpeech, *heard("bla", "coś"))).run()
            val ask = QuickReportDialog.AskingBarrierGroup(QuickReportFrame()).spokenText()
            assertEquals(listOf(ask, ask), spoken.take(2), "Brak mowy powtarza pytanie")
            assertEquals(
                VoiceScreenState.Finished(QuickReportDialog.ToForm(QuickReportFrame())),
                end,
                "Brak mowy nie liczy się jako błąd: V4 dopiero po dwóch niezrozumiałych odpowiedziach",
            )
        }

    @Test
    fun twoMissesEndInForm() =
        runTest {
            val end = session(FakeSpeechToText(*heard("zgłoś barierę", "bla", "coś"))).run()
            val form = QuickReportDialog.ToForm(QuickReportFrame())
            assertEquals(VoiceScreenState.Finished(form), end, "Dwa błędy rozpoznania prowadzą do V4")
            assertEquals(form.spokenText(), spoken.last(), "Zapowiedź formularza")
        }

    @Test
    fun unavailableKeepsSlots() =
        runTest {
            val stt = FakeSpeechToText(SpeechResult.Recognized("schody"), SpeechResult.Unavailable)
            val end = session(stt, camera = FakeDialogCamera(null)).run()
            val frame = QuickReportFrame(barrierGroup = BarrierGroup.VERTICAL_CIRCULATION)
            assertEquals(VoiceScreenState.Unavailable(frame), end, "V4 dostaje wypełnioną grupę")
        }

    @Test
    fun cancelEndsDialog() =
        runTest {
            val end = session(FakeSpeechToText(*heard("schody", "anuluj"))).run()
            assertEquals(VoiceScreenState.Finished(QuickReportDialog.Cancelled(full)), end, "Anulowanie kończy rozmowę")
            assertEquals("Zgłoszenie anulowane.", spoken.last(), "Dialog mówi, że anulował")
        }

    private companion object {
        const val SAMPLES = 160
    }
}
