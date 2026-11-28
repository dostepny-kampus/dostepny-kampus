/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Pierwsze użycie głosu: przyznanie i odmowa dostępu do mikrofonu. */
class MicrophonePermissionTest {
    private class FakeMicrophone(private val granted: Boolean, private val answer: Boolean) : MicrophonePermission {
        var requests = 0
            private set

        override fun isGranted(): Boolean = granted

        override suspend fun request(): Boolean {
            requests++
            return answer
        }
    }

    @Test
    fun grantedListensWithoutAsking() =
        runTest {
            val microphone = FakeMicrophone(granted = true, answer = false)

            assertEquals(VoiceStart.LISTEN, startVoice(microphone), "Z dostępem dialog słucha")
            assertEquals(0, microphone.requests, "Bez ponownego pytania")
        }

    @Test
    fun asksAndListensAfterGrant() =
        runTest {
            val microphone = FakeMicrophone(granted = false, answer = true)

            assertEquals(VoiceStart.LISTEN, startVoice(microphone), "Po przyznaniu dialog słucha")
            assertEquals(1, microphone.requests, "Pytanie przy pierwszym użyciu głosu")
        }

    @Test
    fun deniedOpensFormWithoutVoice() =
        runTest {
            val microphone = FakeMicrophone(granted = false, answer = false)

            assertEquals(VoiceStart.FORM_WITHOUT_VOICE, startVoice(microphone), "Odmowa prowadzi do V4 bez głosu")
        }
}
