/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko, Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.own

import io.github.dostepnykampus.core.data.server.ServerEdit
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.submission.OwnSubmissionEntity
import io.github.dostepnykampus.core.database.submission.OwnSubmissionState
import io.github.dostepnykampus.core.database.submission.PendingSubmissionEntity
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionKind

private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_CONFLICT = 409

private const val OUTSIDE_CAMPUS = "urn:dostepny-kampus:poza-terenem-pwr"

/** Czy zgłoszenie trafia na listę C3; szybkie zgłoszenie Odwiedzającego nie trafia. Wymagania: US4.4, US8 */
internal fun PendingSubmissionEntity.isOwnHistory(): Boolean = kind != SubmissionKind.QUICK.name

/** Wiersz listy C3 ze stanem „W telefonie” dla zgłoszenia zapisanego w kolejce. Wymagania: US8, NFR-5 */
internal fun PendingSubmissionEntity.toOwnSubmissionEntity(): OwnSubmissionEntity =
    OwnSubmissionEntity(
        id = id,
        savedAtMillis = savedAtMillis,
        kind = kind,
        buildingSymbol = buildingSymbol,
        floorNumber = floorNumber,
        floorId = floorId,
        barrierType = barrierType,
        severity = severity,
        ownerSub = ownerSub,
        isBarrierRemoved = isBarrierRemoved,
        entranceId = entranceId,
        entranceMarking = entranceMarking,
    )

/**
 * Wiersz C3 po ponownym zapisie zgłoszenia: gdy serwer ma już zgłoszenie [known], nowa treść zachowuje jego stan
 * wysyłki, wersję i status z serwera; w innym razie zostaje wiersz „W telefonie”.
 *
 * Wymagania: US8.3, BR-3
 */
internal fun OwnSubmissionEntity.keepingServerState(known: OwnSubmissionEntity?): OwnSubmissionEntity =
    if (known?.state == OwnSubmissionState.SENT) {
        copy(
            state = known.state,
            serverVersion = known.serverVersion,
            serverStatus = known.serverStatus,
            rejectionReason = known.rejectionReason,
        )
    } else {
        this
    }

/** Wersja z serwera po przyjęciu treści; `null`, gdy serwer nie przyjął treści. Wymagania: BR-10 */
internal fun versionOf(result: ServerReply<*>): Int? {
    val value = (result as? ServerReply.Ok)?.value
    return when (value) {
        is Submission -> value.version
        is ServerEdit.Saved -> value.submission.version
        else -> null
    }
}

/** Kod odpowiedzi HTTP odmowy do pokazania przy „Nie wysłano”; `null`, gdy serwer nie odmówił. */
internal fun refusalCodeOf(result: ServerReply<*>): Int? =
    when (result) {
        is ServerReply.Fault -> result.code
        ServerReply.Missing -> HTTP_NOT_FOUND
        is ServerReply.Ok -> HTTP_CONFLICT.takeIf { result.value is ServerEdit.Conflict }
        ServerReply.Offline -> null
    }

/** Typ problemu odmowy do zapisania w historii obok [refusalCodeOf]; `null`, gdy serwer go nie podał. */
internal fun refusalProblemOf(result: ServerReply<*>): String? = (result as? ServerReply.Fault)?.problemType

/**
 * Powód „Nie wysłano” z kodu odmowy i typu problemu zapisanych w historii obok [refusalCodeOf], jedyne miejsce,
 * które zna ich znaczenie: problem `poza-terenem-pwr` to miejsce poza terenem PWr, 403 to brak uprawnień, 409
 * konflikt wersji, a 409 zgłoszenia, którego serwer jeszcze nie miał (zmiana przyjętego zgłoszenia), to zmieniane
 * zgłoszenie już nieprzyjęte. Brak kodu to zgłoszenie, którego telefon nie odczytał, a inne kody, także 404, to
 * „Serwer nie przyjął zgłoszenia”.
 *
 * Wymagania: US4.9, US9.5, BR-10, BR-23, BR-26
 *
 * @param state stan zgłoszenia w historii
 * @param code kod HTTP odmowy; `null`, gdy telefon nie odczytał zgłoszenia
 * @param problem typ problemu z odpowiedzi odmowy; `null`, gdy serwer go nie podał
 * @param isOnServer czy serwer miał już to zgłoszenie (zna jego wersję)
 */
internal fun refusalReasonOf(
    state: OwnSubmissionState,
    code: Int?,
    problem: String? = null,
    isOnServer: Boolean = true,
): RefusalReason? =
    when {
        state != OwnSubmissionState.REFUSED -> null
        problem == OUTSIDE_CAMPUS -> RefusalReason.OUTSIDE_CAMPUS
        code == null -> RefusalReason.UNREADABLE
        code == HTTP_FORBIDDEN -> RefusalReason.NO_PERMISSION
        code == HTTP_CONFLICT && !isOnServer -> RefusalReason.TARGET_NOT_ACCEPTED
        code == HTTP_CONFLICT -> RefusalReason.CHANGED_ON_SERVER
        else -> RefusalReason.NOT_ACCEPTED
    }
