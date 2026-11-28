/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.app.voice

import io.github.dostepnykampus.core.model.submission.BarrierGroup
import io.github.dostepnykampus.feature.voice.QuickReportDialog
import io.github.dostepnykampus.feature.voice.QuickReportFrame
import io.github.dostepnykampus.feature.voice.SpeechResult
import io.github.dostepnykampus.feature.voice.VoiceDialogSession
import io.github.dostepnykampus.feature.voice.VoiceScreenState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** Model widoku dialogu głosowego z sesją na atrapach nagrania, rozpoznawania, mowy i aparatu. */
@OptIn(ExperimentalCoroutinesApi::class)
class VoiceDialogViewModelTest {
    private val heard = mutableListOf<CompletableDeferred<SpeechResult>>()
    private var asked = 0
    private var sessions = 0

    @BeforeEach
    fun mainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun resetDispatcher() {
        Dispatchers.resetMain()
    }

    private fun model(): VoiceDialogViewModel =
        VoiceDialogViewModel { onState ->
            sessions++
            VoiceDialogSession(
                recorder = { ShortArray(SAMPLES) },
                speechToText = { heard[asked++].await() },
                speech = { true },
                camera = { "zdjecie-1" },
                onState = onState,
            )
        }

    private fun answer(text: String) {
        heard.first { !it.isCompleted }.complete(SpeechResult.Recognized(text))
    }

    @Test
    fun showsRecognizingWhileWaiting() {
        val model = model()
        heard += CompletableDeferred()
        model.start()
        assertEquals(VoiceScreenState.Recognizing, model.state.value, "Nagranie czeka na rozpoznanie")
    }

    @Test
    fun finishesConfirmedReport() {
        val model = model()
        repeat(2) { heard += CompletableDeferred() }
        model.start()
        answer("schody")
        answer("tak")
        val frame = QuickReportFrame(barrierGroup = BarrierGroup.VERTICAL_CIRCULATION, photoId = "zdjecie-1")
        assertEquals(
            VoiceScreenState.Finished(QuickReportDialog.Confirmed(frame)),
            model.state.value,
            "Rozmowa kończy się potwierdzeniem",
        )
    }

    @Test
    fun startsOneConversation() {
        val model = model()
        heard += CompletableDeferred()
        model.start()
        model.start()
        assertEquals(1, sessions, "Drugie „start” w trakcie rozmowy nic nie robi")
    }

    @Test
    fun stopCancelsConversation() {
        val model = model()
        heard += CompletableDeferred()
        model.start()
        model.stop()
        heard += CompletableDeferred()
        model.start()
        assertEquals(2, sessions, "Po przerwaniu można zacząć nową rozmowę")
    }

    private companion object {
        const val SAMPLES = 160
    }
}
