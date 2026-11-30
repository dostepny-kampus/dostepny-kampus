/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.barrier

import io.github.dostepnykampus.core.data.cache.ServerCopy
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.BarrierType
import io.github.dostepnykampus.core.model.submission.Severity
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionFloor
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import java.time.Instant

/**
 * Bariera ze zgłoszenia przyjętego, pokazywana na mapie V1.
 *
 * Wymagania: US1.3, BR-6, NFR-21, BR-G2, BR-17, US1.5
 *
 * @property id identyfikator zgłoszenia
 * @property location punkt bariery
 * @property severity uciążliwość, która wyznacza kształt znaku
 * @property type typ bariery; `null`, gdy zgłoszenie go nie ma albo kod jest spoza klasyfikacji
 * @property buildingSymbol budynek; `null` to „poza budynkiem”
 * @property verifiedAt chwila przyjęcia zgłoszenia
 * @property entranceId wejście, przy którym jest bariera; `null`, gdy zgłoszenie go nie wskazuje
 * @property floor piętro bariery; `null`, gdy zgłoszenie go nie wskazuje
 * @property photoIds zdjęcia zgłoszenia do arkusza bariery
 * @property photoUrl adres pierwszego ze zdjęć [photoIds]; `null`, gdy zgłoszenie nie ma zdjęć albo adres nie jest
 *   nadany
 * @property description opis bariery ze zgłoszenia; `null`, gdy zgłoszenie nie ma opisu
 * @property isQuick czy zgłoszenie pochodzi ze zgłoszenia szybkiego
 * @property replacesSubmissionId zgłoszenie, które to przyjęte zgłoszenie zastąpiło jako zmiana; `null` dla nowej
 *   bariery
 * @property accuracyMeters dokładność pomiaru miejsca w metrach; `null`, gdy zgłoszenie jej nie ma
 * @property isManualCorrection czy miejsce poprawiono ręcznie na mapie
 */
public data class AcceptedBarrier(
    val id: String,
    val location: GeoPoint,
    val severity: Severity,
    val type: BarrierType?,
    val buildingSymbol: String?,
    val verifiedAt: Instant?,
    val entranceId: String? = null,
    val floor: SubmissionFloor? = null,
    val photoIds: List<String> = emptyList(),
    val photoUrl: String? = null,
    val description: String? = null,
    val isQuick: Boolean = false,
    val replacesSubmissionId: String? = null,
    val accuracyMeters: Double? = null,
    val isManualCorrection: Boolean = false,
)

/** Bariery ze zgłoszeń przyjętych dla mapy. Wymagania: US1.3, BR-6 */
public fun interface AcceptedBarriers {
    /**
     * Bariery z ostatniej odpowiedzi serwera, a gdy serwer ich nie podał (brak sieci, błąd serwera), z ostatniej
     * kopii. Pusta lista, gdy nie ma ani odpowiedzi, ani kopii, więc mapa działa dalej bez znaków barier.
     *
     * Wymagania: NFR-10, NFR-11
     */
    public suspend fun barriers(): List<AcceptedBarrier>

    /**
     * Chwila pobrania z serwera barier z ostatniego wywołania [barriers]: odpowiedzi albo kopii;
     * `null`, gdy bariery nie są ani z serwera, ani z kopii.
     *
     * Wymagania: NFR-10
     */
    public fun syncedAt(): Instant? = null

    /**
     * Bariery z ostatniego wywołania [barriers] bez pytania serwera: z odpowiedzi albo kopii; `null` przed pierwszym
     * wywołaniem i wtedy, gdy nie były ani z serwera, ani z kopii.
     *
     * Wymagania: NFR-10, NFR-56
     */
    public fun known(): List<AcceptedBarrier>? = null

    /**
     * Bariery budynku [symbol] z [barriers]; `null`, gdy bariery nie są ani z serwera, ani z kopii.
     *
     * Wymagania: BR-25
     */
    public suspend fun barriersOf(symbol: String): List<AcceptedBarrier>? {
        val accepted = barriers()
        return syncedAt()?.let { accepted.filter { barrier -> barrier.buildingSymbol == symbol } }
    }
}

/**
 * [AcceptedBarriers] ze zgłoszeń przyjętych z serwera (`GET /submissions?status=ACCEPTED`).
 *
 * Każde wywołanie pyta serwer przez [accepted]. Udana odpowiedź daje bariery tylko z niej i zastępuje kopię w bazie
 * [copy], więc zgłoszenie, które przestało być przyjęte, znika także z kopii. Gdy serwer nie odpowie, bariery
 * przychodzą z kopii, a bez niej lista jest pusta. Zmiana oznaczenia wejścia, zgłoszenie „bariera
 * usunięta” i zgłoszenie bez uciążliwości nie są barierą do pokazania.
 *
 * Wymagania: NFR-10
 *
 * @param copy kopia ostatnich barier w bazie; `null` zostawia źródło bez kopii
 * @param accepted zgłoszenia przyjęte z serwera
 * @param nowMillis zegar chwili pobrania z serwera
 */
internal class ServerAcceptedBarriers internal constructor(
    private val copy: ServerCopy<List<AcceptedBarrier>>?,
    private val accepted: suspend () -> ServerReply<List<Submission>>,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : AcceptedBarriers {
    @Volatile private var synced: Instant? = null

    @Volatile private var last: List<AcceptedBarrier>? = null

    /**
     * Bariery bez kopii w bazie.
     *
     * @param accepted zgłoszenia przyjęte z serwera
     */
    public constructor(accepted: suspend () -> ServerReply<List<Submission>>) : this(null, accepted)

    override suspend fun barriers(): List<AcceptedBarrier> {
        val result = accepted()
        return if (result is ServerReply.Ok) {
            val shown = result.value.mapNotNull { it.toBarrier() }
            val syncedAt = Instant.ofEpochMilli(nowMillis())
            copy?.save(shown, syncedAt)
            synced = syncedAt
            last = shown
            shown
        } else {
            val restored = copy?.restore()
            synced = restored?.syncedAt
            last = restored?.value
            restored?.value.orEmpty()
        }
    }

    override fun syncedAt(): Instant? = synced

    override fun known(): List<AcceptedBarrier>? = last
}

internal fun Submission.toBarrier(): AcceptedBarrier? {
    val severity = content.severity?.let(Severity::fromValue)
    val isShown = content.kind != SubmissionKind.ENTRANCE_MARKING && content.isBarrierRemoved != true
    return if (severity == null || !isShown) {
        null
    } else {
        AcceptedBarrier(
            id = id,
            location = content.location,
            severity = severity,
            type = content.barrierType?.let(BarrierType::fromCode),
            buildingSymbol = content.buildingSymbol,
            verifiedAt = verifiedAt,
            entranceId = content.entranceId,
            floor = content.floor,
            photoIds = content.photoIds,
            description = content.description,
            isQuick = content.kind == SubmissionKind.QUICK,
            replacesSubmissionId = content.replacesSubmissionId,
            accuracyMeters = content.accuracyMeters,
            isManualCorrection = content.isManualCorrection == true,
        )
    }
}
