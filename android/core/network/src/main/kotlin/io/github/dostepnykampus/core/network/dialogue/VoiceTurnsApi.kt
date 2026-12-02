/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network.dialogue

import io.github.dostepnykampus.core.model.dialogue.DialogueAction
import io.github.dostepnykampus.core.model.dialogue.DialogueExchange
import io.github.dostepnykampus.core.model.dialogue.DialogueState
import io.github.dostepnykampus.core.model.dialogue.DialogueTone
import io.github.dostepnykampus.core.model.dialogue.DialogueTranscript
import io.github.dostepnykampus.core.model.dialogue.DialogueTurn
import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.core.network.decodeContract
import io.github.dostepnykampus.core.network.decodedResult
import io.github.dostepnykampus.core.network.encodeContract
import io.github.dostepnykampus.core.network.exchange
import io.github.dostepnykampus.core.network.json.DialogueHistory
import io.github.dostepnykampus.core.network.json.VoiceAction
import io.github.dostepnykampus.core.network.json.VoiceTurnRequest
import io.github.dostepnykampus.core.network.json.VoiceTurnResponse
import io.github.dostepnykampus.core.network.speech.encodeWav
import io.github.dostepnykampus.core.network.unexpectedResult
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.HttpURLConnection.HTTP_NO_CONTENT
import java.net.HttpURLConnection.HTTP_OK
import java.util.concurrent.TimeUnit

/**
 * Klient HTTP silnika dialogu: `POST /voice/turns` (JSON lub multipart WAV), `GET /voice/turns/current`
 * oraz `DELETE /voice/turns/current`.
 *
 * Wymagania: US4.2, US4.3, US19.1, NFR-57
 *
 * @param http klient OkHttp
 * @param json parser JSON kontraktu
 * @param baseUrl adres serwera
 */
public class VoiceTurnsApi(http: OkHttpClient, private val json: Json, baseUrl: String) {
    private val turnsUrl =
        baseUrl
            .toHttpUrl()
            .newBuilder()
            .addPathSegment("voice")
            .addPathSegment("turns")
            .build()
    private val currentUrl = turnsUrl.newBuilder().addPathSegment("current").build()
    private val dialogueHttp = http.newBuilder().callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()

    /**
     * Wysyła wypowiedź tekstową [text] jako JSON na `POST /voice/turns`.
     *
     * @param text treść wypowiedzi
     * @param sessionId opcjonalny identyfikator sesji
     * @param screenBuilding opcjonalny symbol budynku z ekranu
     * @param wantAudio czy serwer ma dołączyć nagranie WAV
     */
    public suspend fun sendText(
        text: String,
        sessionId: String? = null,
        screenBuilding: String? = null,
        wantAudio: Boolean = false,
    ): ApiResult<DialogueTurn> {
        val payload =
            VoiceTurnRequest(
                sessionId = sessionId,
                text = text,
                screenBuilding = screenBuilding,
                wantAudio = wantAudio,
            )
        val body = json.encodeContract(VoiceTurnRequest.serializer(), payload).toRequestBody(JSON)
        val request = requestBuilder(turnsUrl).post(body).build()
        return dialogueHttp.exchange(request, ::decodeTurn)
    }

    /**
     * Wysyła nagranie PCM 16 bitów, 16 kHz, mono ([samples]) z kontekstem jako multipart na `POST /voice/turns`.
     *
     * @param samples próbki nagrania mowy
     * @param sessionId opcjonalny identyfikator sesji
     * @param screenBuilding opcjonalny symbol budynku z ekranu
     * @param wantAudio czy serwer ma dołączyć nagranie WAV
     */
    public suspend fun sendAudio(
        samples: ShortArray,
        sessionId: String? = null,
        screenBuilding: String? = null,
        wantAudio: Boolean = true,
    ): ApiResult<DialogueTurn> {
        val context = VoiceTurnRequest(sessionId = sessionId, screenBuilding = screenBuilding, wantAudio = wantAudio)
        val contextJson = json.encodeContract(VoiceTurnRequest.serializer(), context)
        val body =
            MultipartBody
                .Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(name = "audio", filename = "turn.wav", body = encodeWav(samples).toRequestBody(WAV))
                .addFormDataPart(name = "context", filename = null, body = contextJson.toRequestBody(JSON))
                .build()
        val request = requestBuilder(turnsUrl).post(body).build()
        return dialogueHttp.exchange(request, ::decodeTurn)
    }

    /** Pobiera historię bieżącej rozmowy z `GET /voice/turns/current`. */
    public suspend fun current(): ApiResult<DialogueTranscript> {
        val request = requestBuilder(currentUrl).get().build()
        return dialogueHttp.exchange(request) { code, body ->
            if (code == HTTP_OK) decodedResult(code) { decodeHistory(body) } else unexpectedResult(code)
        }
    }

    /** Usuwa bieżącą sesję rozmowy wywołaniem `DELETE /voice/turns/current`. */
    public suspend fun reset(): ApiResult<Unit> {
        val request = requestBuilder(currentUrl).delete().build()
        return dialogueHttp.exchange(request) { code, _ ->
            if (code == HTTP_NO_CONTENT) ApiResult.Success(Unit) else unexpectedResult(code)
        }
    }

    private fun requestBuilder(url: HttpUrl): Request.Builder =
        Request.Builder().url(url).header(name = "Accept", value = ACCEPT)

    private fun decodeTurn(code: Int, body: String): ApiResult<DialogueTurn> =
        if (code == HTTP_OK) {
            decodedResult(code) { json.decodeContract(VoiceTurnResponse.serializer(), body).toTurn() }
        } else {
            unexpectedResult(code)
        }

    private fun decodeHistory(body: String): DialogueTranscript {
        val dto = json.decodeContract(DialogueHistory.serializer(), body)
        return DialogueTranscript(
            sessionId = dto.sessionId.orEmpty(),
            exchanges = dto.exchanges.map { DialogueExchange(user = it.user, reply = it.reply) },
        )
    }

    private fun VoiceTurnResponse.toTurn(): DialogueTurn =
        DialogueTurn(
            sessionId = sessionId,
            transcript = transcript,
            replyText = replyText,
            ttsText = ttsText,
            audioBase64 = audioBase64.orEmpty(),
            tone = DialogueTone.valueOf(tone.name),
            state = DialogueState.valueOf(state.name),
            chips = chips,
            action = action.toAction(),
        )

    private fun VoiceAction.toAction(): DialogueAction {
        val building = buildingSymbol.orEmpty()
        val group = barrierGroup.orEmpty()
        return when (type) {
            VoiceAction.Type.STAY_IN_SHEET -> {
                DialogueAction.StayInSheet
            }

            VoiceAction.Type.FOCUS_BUILDING -> {
                DialogueAction.FocusBuilding(buildingSymbol = building)
            }

            VoiceAction.Type.OPEN_BUILDING_CARD -> {
                DialogueAction.OpenBuildingCard(buildingSymbol = building)
            }

            VoiceAction.Type.OPEN_ENTRANCE -> {
                DialogueAction.OpenEntrance(buildingSymbol = building, entranceId = entranceId.orEmpty())
            }

            VoiceAction.Type.OPEN_ROOM_CARD -> {
                DialogueAction.OpenRoomCard(
                    buildingSymbol = building,
                    roomId = roomId.orEmpty(),
                    roomNumber = roomNumber.orEmpty(),
                )
            }

            VoiceAction.Type.REQUEST_PHOTO -> {
                DialogueAction.RequestPhoto(buildingSymbol = building, barrierGroup = group)
            }

            VoiceAction.Type.SAVE_QUICK_REPORT -> {
                DialogueAction.SaveQuickReport(
                    buildingSymbol = building,
                    barrierGroup = group,
                    note = note.orEmpty(),
                )
            }

            VoiceAction.Type.REQUIRE_SIGN_IN -> {
                DialogueAction.RequireSignIn
            }

            VoiceAction.Type.FALLBACK_TO_REPORT_FORM -> {
                DialogueAction.FallbackToReportForm(buildingSymbol = building, barrierGroup = group)
            }

            VoiceAction.Type.OPEN_HELP -> {
                DialogueAction.OpenHelp
            }
        }
    }

    private companion object {
        const val ACCEPT = "application/json, application/problem+json"
        const val CALL_TIMEOUT_SECONDS = 30L
        val JSON: MediaType = "application/json".toMediaType()
        val WAV: MediaType = "audio/wav".toMediaType()
    }
}
