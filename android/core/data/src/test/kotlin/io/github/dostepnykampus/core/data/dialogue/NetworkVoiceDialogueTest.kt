/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.dialogue

import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.network.di.NetworkModule
import io.github.dostepnykampus.core.network.dialogue.VoiceTurnsApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Testy repozytorium [NetworkVoiceDialogue] i mapowania na [ServerReply].
 *
 * Wymagania: US4.2, US4.3, NFR-10
 */
class NetworkVoiceDialogueTest {
    @Test
    fun delegatesTurnsAndReset() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(TURN_JSON))
            server.enqueue(MockResponse().setResponseCode(200).setBody("""{"exchanges":[]}"""))
            server.enqueue(MockResponse().setResponseCode(204))
            server.enqueue(MockResponse().setResponseCode(429))
            server.start()
            val dialogue: VoiceDialogue =
                NetworkVoiceDialogue(VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString()))
            val turn = runBlocking { dialogue.sendText("Pomoc") }
            val current = runBlocking { dialogue.current() }
            val reset = runBlocking { dialogue.reset() }
            val limited = runBlocking { dialogue.sendAudio(shortArrayOf(1)) }
            assertEquals(DialogueAction.OpenHelp, (turn as ServerReply.Ok).value.action, "czynność pomocy z odpowiedzi")
            assertEquals(emptyList<Any>(), (current as ServerReply.Ok).value.exchanges, "pusta historia sesji")
            assertEquals(ServerReply.Ok(Unit), reset, "udany reset sesji")
            assertEquals(ServerReply.Fault(429), limited, "kod limitu żądań jako Fault")
        }
    }

    @Test
    fun mapsClosedServerToOffline() {
        val url =
            MockWebServer().use { server ->
                server.start()
                server.url("/").toString()
            }
        val dialogue: VoiceDialogue =
            NetworkVoiceDialogue(VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), url))
        assertTrue(runBlocking { dialogue.current() } is ServerReply.Offline, "zamknięty serwer daje Offline")
    }

    private companion object {
        const val TURN_JSON =
            """{"sessionId":"s-2","transcript":"Pomoc","replyText":"Pomoc głosowa","ttsText":"Pomoc",""" +
                """"tone":"REASSURING","state":"LISTENING","chips":[],"action":{"type":"OPEN_HELP"}}"""
    }
}
