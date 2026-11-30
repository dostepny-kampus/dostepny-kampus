/*
 * Dostępny Kampus
 * Author: Myroslav Hryniuka, Vladyslav Yevkov, Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.network.submission

import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.core.network.QueueOwner
import io.github.dostepnykampus.core.network.decodedResult
import io.github.dostepnykampus.core.network.exchange
import io.github.dostepnykampus.core.network.exchangeBody
import io.github.dostepnykampus.core.network.exchangeResponse
import io.github.dostepnykampus.core.network.problemResult
import io.github.dostepnykampus.core.network.unexpectedResult
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_CREATED
import java.net.HttpURLConnection.HTTP_NO_CONTENT
import java.net.HttpURLConnection.HTTP_OK
import java.util.concurrent.TimeUnit

/**
 * Klient HTTP zgłoszeń: wysłanie, edycja z kontrolą wersji, zdjęcia i zgłoszenia przyjęte (`/submissions`).
 *
 * Wynik to [ApiResult]: błąd sieci i zła treść nie wychodzą jako wyjątek. Odpowiedź z kodem spoza kontraktu,
 * np. 400 przy złamanej regule zgłoszenia, to [ApiResult.ServerError] z tym kodem; wysłanie i edycja dodają pole
 * `type` problemu, np. `urn:dostepny-kampus:poza-terenem-pwr` dla miejsca poza terenem PWr. Anulowanie korutyny
 * wywołującej każdą funkcję `suspend`, także wysyłkę zdjęcia, przerywa jej żądanie HTTP, również w trakcie
 * czytania odpowiedzi, i kończy się [kotlinx.coroutines.CancellationException], nie [ApiResult.NetworkError].
 *
 * Wymagania: NFR-55
 *
 * @param http klient OkHttp; wysyłka zdjęcia używa jego kopii z dłuższym limitem czasu
 * @param json parser JSON kontraktu
 * @param baseUrl adres serwera, np. `http://10.0.2.2:8080/` z emulatora
 */
public class SubmissionsApi(private val http: OkHttpClient, private val json: Json, baseUrl: String) {
    private val base = baseUrl.toHttpUrl()
    private val photoHttp by lazy { http.newBuilder().callTimeout(PHOTO_TIMEOUT_SECONDS, TimeUnit.SECONDS).build() }

    /**
     * Bieżąca wersja zgłoszenia; brak dostępu lub zgłoszenia to [ApiResult.NotFound].
     *
     * Wymagania: US10.8, BR-5
     *
     * @param id identyfikator zgłoszenia
     */
    public suspend fun submission(id: String): ApiResult<Submission> {
        val request = request(target = path(id), body = null, method = GET)
        return http.exchange(request) { code, body ->
            if (code == HTTP_OK) decodedResult(code) { json.decodeSubmission(body) } else unexpectedResult(code)
        }
    }

    /**
     * Wysyła nowe zgłoszenie. Ponowne wysłanie tego samego [id] zwraca zgłoszenie zapisane wcześniej.
     *
     * Wymagania: BR-9
     *
     * @param id identyfikator UUID nadany w telefonie
     * @param content treść zgłoszenia
     * @param owner konto zapisujące wpis w kolejce; `null` wysyła na bieżącym koncie
     */
    public suspend fun create(id: String, content: SubmissionContent, owner: String? = null): ApiResult<Submission> {
        val body = JSON.body(json.encodeNewSubmission(id, content))
        val request = request(target = path(), body = body, method = POST, owner = owner)
        return http.exchange(request) { code, body ->
            if (code == HTTP_OK || code == HTTP_CREATED) {
                decodedResult(code) { json.decodeSubmission(body) }
            } else {
                json.problemResult(code, body)
            }
        }
    }

    /**
     * Wysyła edycję zaczętą od wersji [version]. Inna wersja na serwerze daje [SubmissionEdit.Conflict]
     * z wersją z serwera; nic nie zapisuje się samo.
     *
     * Wymagania: NFR-9, BR-10
     *
     * @param id identyfikator zgłoszenia
     * @param version wersja, od której zaczęto edycję w telefonie
     * @param content treść po edycji
     * @param owner konto zapisujące wpis w kolejce; `null` wysyła na bieżącym koncie
     */
    public suspend fun update(
        id: String,
        version: Int,
        content: SubmissionContent,
        owner: String? = null,
    ): ApiResult<SubmissionEdit> {
        val body = JSON.body(json.encodeSubmissionUpdate(version, content))
        val request = request(target = path(id), body = body, method = PUT, owner = owner)
        return http.exchange(request) { code, body ->
            when (code) {
                HTTP_OK -> decodedResult(code) { SubmissionEdit.Saved(json.decodeSubmission(body)) }
                HTTP_CONFLICT -> decodedResult(code) { SubmissionEdit.Conflict(json.decodeConflict(body)) }
                else -> json.problemResult(code, body)
            }
        }
    }

    /**
     * Wysyła zdjęcie z listy `photoIds` zgłoszenia; ponowne wysłanie je zastępuje.
     *
     * Wymagania: BR-9, NFR-26
     *
     * @param submissionId identyfikator zgłoszenia
     * @param photoId identyfikator zdjęcia nadany w telefonie
     * @param jpeg plik JPEG już obrócony, bo serwer usuwa EXIF z orientacją
     * @param owner konto zapisujące wpis w kolejce; `null` wysyła na bieżącym koncie
     */
    public suspend fun putPhoto(
        submissionId: String,
        photoId: String,
        jpeg: ByteArray,
        owner: String? = null,
    ): ApiResult<Unit> {
        val target = path(submissionId, PHOTOS, photoId)
        val request = request(target = target, body = JPEG.body(jpeg), method = PUT, owner = owner)
        return photoHttp.exchange(request) { code, _ ->
            if (code == HTTP_NO_CONTENT) ApiResult.Success(Unit) else unexpectedResult(code)
        }
    }

    /**
     * Zdjęcie zgłoszenia przyjętego jako JPEG do arkusza bariery i karty budynku. Zdjęcie,
     * którego serwer nie pokazuje, daje [ApiResult.NotFound].
     *
     * Wymagania: US1.5, US2.2, BR-6
     *
     * @param submissionId identyfikator zgłoszenia
     * @param photoId identyfikator zdjęcia z listy `photoIds`
     */
    public suspend fun photo(submissionId: String, photoId: String): ApiResult<ByteArray> {
        val photoRequest =
            request(target = path(submissionId, PHOTOS, photoId), body = null, method = GET, accept = PHOTO_TYPES)
        return photoHttp.exchangeBody(photoRequest) { code, body ->
            if (code == HTTP_OK) ApiResult.Success(body.bytes()) else unexpectedResult(code)
        }
    }

    /**
     * Adres zdjęcia zgłoszenia przyjętego, z którego pobiera je biblioteka obrazów. Serwer oddaje zdjęcie
     * przyjęte bez tokenu, a segmenty ścieżki są kodowane, więc identyfikator nie wychodzi poza `/photos`.
     *
     * Wymagania: US1.5, US2.2, BR-17
     *
     * @param submissionId identyfikator zgłoszenia
     * @param photoId identyfikator zdjęcia z listy `photoIds`
     */
    public fun photoUrl(submissionId: String, photoId: String): String = path(submissionId, PHOTOS, photoId).toString()

    /**
     * Zgłoszenia przyjęte do mapy i karty budynku (`status=ACCEPTED`).
     *
     * Wymagania: US1.3, US2.2, BR-6
     *
     * @param buildingSymbol tylko zgłoszenia z tego budynku; `null` dla wszystkich
     */
    public suspend fun accepted(buildingSymbol: String? = null): ApiResult<List<Submission>> {
        val builder = path().newBuilder().addQueryParameter(name = "status", value = "ACCEPTED")
        buildingSymbol?.let { builder.addQueryParameter(name = "buildingSymbol", value = it) }
        return allPages(builder.build(), emptyList(), ::page)
    }

    /**
     * Własne zgłoszenia Zbierającego w każdym statusie, odrzucone z powodem (`mine=true`).
     * Bez tokenu z rolą Zbierającego serwer odpowiada 401 albo 403.
     *
     * Wymagania: US8.1, US8.2
     */
    public suspend fun mine(): ApiResult<List<Submission>> =
        allPages(path().newBuilder().addQueryParameter(name = "mine", value = "true").build(), emptyList(), ::page)

    private suspend fun page(target: HttpUrl): ApiResult<SubmissionPage> =
        http.exchangeResponse(request(target, body = null, method = GET)) { it.submissionPage(target, json) }

    private fun request(
        target: HttpUrl,
        body: RequestBody?,
        method: String,
        accept: String = ACCEPTED_TYPES,
        owner: String? = null,
    ): Request {
        val builder = Request.Builder().url(target).header(name = ACCEPT, value = accept)
        return builder.tag(QueueOwner::class.java, owner?.let(::QueueOwner)).method(method, body).build()
    }

    private fun path(vararg segments: String): HttpUrl {
        val builder = base.newBuilder().addPathSegment(SUBMISSIONS)
        segments.forEach { builder.addPathSegment(it) }
        return builder.build()
    }

    private companion object {
        const val PHOTO_TIMEOUT_SECONDS = 60L
        const val ACCEPT = "Accept"
        const val ACCEPTED_TYPES = "application/json, application/problem+json"
        const val PHOTO_TYPES = "image/jpeg, application/problem+json"
        const val SUBMISSIONS = "submissions"
        const val PHOTOS = "photos"
        const val GET = "GET"
        const val POST = "POST"
        const val PUT = "PUT"
        val JSON = "application/json".toMediaType()
        val JPEG = "image/jpeg".toMediaType()

        fun MediaType.body(text: String): RequestBody = text.toRequestBody(this)

        fun MediaType.body(bytes: ByteArray): RequestBody = bytes.toRequestBody(this)
    }
}

/** Wynik edycji zgłoszenia, które serwer przyjął do sprawdzenia wersji. Wymagania: NFR-9 */
public sealed interface SubmissionEdit {
    /**
     * Serwer zapisał edycję jako kolejną wersję.
     *
     * @property submission zgłoszenie po edycji
     */
    public data class Saved(val submission: Submission) : SubmissionEdit

    /**
     * Serwer ma inną wersję albo zgłoszenie nie pozwala na zmianę; edycja czeka w telefonie na wybór.
     *
     * Wymagania: US9.3
     *
     * @property server zgłoszenie w wersji z serwera
     */
    public data class Conflict(val server: Submission) : SubmissionEdit
}
