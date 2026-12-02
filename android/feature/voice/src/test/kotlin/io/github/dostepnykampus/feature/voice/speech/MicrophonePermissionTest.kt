/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.feature.voice.speech

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Pierwsze użycie głosu: przyznanie i odmowa dostępu do mikrofonu. */
class MicrophonePermissionTest {
    private class FakeMicrophone(private val isAllowed: Boolean, private val isGrantedOnRequest: Boolean) :
        MicrophonePermission {
        var requests = 0
            private set

        override fun isGranted(): Boolean = isAllowed

        override suspend fun request(): Boolean {
            requests++
            return isGrantedOnRequest
        }
    }

    @Test
    fun grantedListensWithoutAsking() =
        runTest {
            val microphone = FakeMicrophone(isAllowed = true, isGrantedOnRequest = false)

            assertEquals(VoiceStart.LISTEN, startVoice(microphone), "Z dostępem dialog słucha")
            assertEquals(0, microphone.requests, "Bez ponownego pytania")
        }

    @Test
    fun asksAndListensAfterGrant() =
        runTest {
            val microphone = FakeMicrophone(isAllowed = false, isGrantedOnRequest = true)

            assertEquals(VoiceStart.LISTEN, startVoice(microphone), "Po przyznaniu dialog słucha")
            assertEquals(1, microphone.requests, "Pytanie przy pierwszym użyciu głosu")
        }

    @Test
    fun deniedOpensFormWithoutVoice() =
        runTest {
            val microphone = FakeMicrophone(isAllowed = false, isGrantedOnRequest = false)

            assertEquals(VoiceStart.FORM_WITHOUT_VOICE, startVoice(microphone), "Odmowa prowadzi do V4 bez głosu")
        }
}
