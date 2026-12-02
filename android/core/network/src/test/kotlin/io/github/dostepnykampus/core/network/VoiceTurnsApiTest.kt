/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network

import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.dialogue.DialogueExchange
import io.github.dostepnykampus.core.model.dialogue.DialogueState
import io.github.dostepnykampus.core.model.dialogue.DialogueTone
import io.github.dostepnykampus.core.model.dialogue.DialogueTranscript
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
 * Testy klienta HTTP [VoiceTurnsApi] na atrapie serwera.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-57
 */
class VoiceTurnsApiTest {
    @Test
    fun sendsTextTurnAndMapsAction() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(ROOM_TURN_JSON))
            server.start()
            val api = VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString())
            val reply = runBlocking { api.sendText(text = "Sala 329 w C-1", screenBuilding = "C-1", wantAudio = true) }
            val sent = server.takeRequest()
            val turn = (reply as ApiResult.Success).value
            assertEquals("POST", sent.method, "metoda tury tekstowej")
            assertEquals("/voice/turns", sent.path, "ścieżka tury tekstowej")
            assertTrue(sent.body.readUtf8().contains(""""wantAudio":true"""), "flaga wantAudio w JSON")
            assertEquals(DialogueTone.CALM, turn.tone, "ton odpowiedzi")
            assertEquals(DialogueState.COMPLETED, turn.state, "stan maszyny dialogu")
            assertEquals(
                DialogueAction.OpenRoomCard(buildingSymbol = "C-1", roomId = "r-329", roomNumber = "329"),
                turn.action,
                "czynność otwarcia sali",
            )
            assertEquals("UklGRg==", turn.audioBase64, "nagranie WAV w Base64")
        }
    }

    @Test
    fun sendsMultipartAudioTurn() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(ROOM_TURN_JSON))
            server.start()
            val api = VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString())
            val reply = runBlocking { api.sendAudio(shortArrayOf(1, -2), sessionId = "s-1", screenBuilding = "C-1") }
            val sent = server.takeRequest()
            val raw = sent.body.readUtf8()
            assertTrue(reply is ApiResult.Success, "odpowiedź tury głosowej")
            assertTrue(sent.getHeader("Content-Type").orEmpty().startsWith("multipart/form-data"), "nagłówek multipart")
            assertTrue(raw.contains("""name="audio"""") && raw.contains("RIFF"), "część audio WAV")
            assertTrue(raw.contains("""name="context"""") && raw.contains(""""sessionId":"s-1""""), "część context")
        }
    }

    @Test
    fun fetchesHistoryAndResets() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(HISTORY_JSON))
            server.enqueue(MockResponse().setResponseCode(204))
            server.start()
            val api = VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString())
            val history = runBlocking { api.current() }
            val reset = runBlocking { api.reset() }
            assertEquals(
                ApiResult.Success(
                    DialogueTranscript(
                        sessionId = "s-1",
                        exchanges = listOf(DialogueExchange(user = "Gdzie winda?", reply = "Przy wejściu.")),
                    ),
                ),
                history,
                "odczytana historia rozmowy",
            )
            assertEquals(ApiResult.Success(Unit), reset, "wynik resetu 204")
            assertEquals("GET", server.takeRequest().method, "metoda pobrania historii")
            assertEquals("DELETE", server.takeRequest().method, "metoda resetu sesji")
        }
    }

    @Test
    fun mapsHttpServerError() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(413).setBody("""{"type":"about:blank"}"""))
            server.start()
            val api = VoiceTurnsApi(OkHttpClient(), NetworkModule.json(), server.url("/").toString())
            assertEquals(ApiResult.ServerError(413), runBlocking { api.sendText("za długie") }, "błąd 413")
        }
    }

    private companion object {
        const val ROOM_TURN_JSON =
            """{"sessionId":"s-1","transcript":"Sala 329","replyText":"Sala 329 na 3 piętrze",""" +
                """"ttsText":"Sala trzysta dwadzieścia dziewięć","audioBase64":"UklGRg==",""" +
                """"tone":"CALM","state":"COMPLETED","chips":["Wejście"],""" +
                """"action":{"type":"OPEN_ROOM_CARD","buildingSymbol":"C-1","roomId":"r-329","roomNumber":"329"}}"""
        const val HISTORY_JSON =
            """{"sessionId":"s-1","exchanges":[{"user":"Gdzie winda?","reply":"Przy wejściu."}]}"""
    }
}
