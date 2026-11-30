/*
 * Dostępny Kampus
 * Author: Yevhenii Lukianenko
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.submission.own

import io.github.dostepnykampus.core.data.server.ServerEdit
import io.github.dostepnykampus.core.data.server.ServerReply
import io.github.dostepnykampus.core.database.submission.OwnSubmissionState
import io.github.dostepnykampus.core.model.GeoPoint
import io.github.dostepnykampus.core.model.submission.Submission
import io.github.dostepnykampus.core.model.submission.SubmissionContent
import io.github.dostepnykampus.core.model.submission.SubmissionKind
import io.github.dostepnykampus.core.model.submission.SubmissionStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

/** Kod odmowy i wersja z odpowiedzi serwera dla historii C3. Wymagania: US9.5, BR-10 */
class OwnSubmissionMapperTest {
    @Test
    fun mapsRefusalCode() {
        val codes =
            listOf(
                ServerReply.Fault(code = 422),
                ServerReply.Missing,
                ServerReply.Ok(ServerEdit.Conflict(submission)),
                ServerReply.Ok(ServerEdit.Saved(submission)),
                ServerReply.Offline,
            ).map { refusalCodeOf(it) }

        assertEquals(listOf(422, 404, 409, null, null), codes, "kody odmowy z odpowiedzi serwera")
    }

    /** 403 to brak uprawnień, 409 konflikt wersji, inne kody to nieprzyjęte, brak kodu to nieodczytane. */
    @Test
    fun mapsReasonFromCode() {
        val reasons = listOf(403, 409, 400, 404, 413, 422, null).map { refusalReasonOf(OwnSubmissionState.REFUSED, it) }

        val others = List(4) { RefusalReason.NOT_ACCEPTED }
        val expected = listOf(RefusalReason.NO_PERMISSION, RefusalReason.CHANGED_ON_SERVER) + others
        assertEquals(expected + RefusalReason.UNREADABLE, reasons, "powód odmowy zależy od kodu")
        assertEquals(null, refusalReasonOf(OwnSubmissionState.SENT, 403), "wysłane zgłoszenie nie ma powodu odmowy")
    }

    /** 400 `poza-terenem-pwr` to miejsce poza terenem PWr, nie ogólne „Serwer nie przyjął”. Wymagania: US4.9 */
    @Test
    fun mapsOutsideCampusFromProblem() {
        val fault = ServerReply.Fault(code = 400, problemType = OUTSIDE)
        assertEquals(OUTSIDE, refusalProblemOf(fault), "typ problemu z odpowiedzi")
        assertEquals(null, refusalProblemOf(ServerReply.Missing), "brak zasobu nie ma typu problemu")
        val reason = refusalReasonOf(state = OwnSubmissionState.REFUSED, code = 400, problem = OUTSIDE)
        assertEquals(RefusalReason.OUTSIDE_CAMPUS, reason, "miejsce poza terenem PWr")
        val other = refusalReasonOf(state = OwnSubmissionState.REFUSED, code = 400, problem = "about:blank")
        assertEquals(RefusalReason.NOT_ACCEPTED, other, "inny problem 400 to nieprzyjęte")
    }

    /** 409 zgłoszenia, którego serwer jeszcze nie miał, to zmieniane zgłoszenie już nieprzyjęte. Wymagania: BR-23 */
    @Test
    fun mapsCreateConflict() {
        val reason = refusalReasonOf(OwnSubmissionState.REFUSED, 409, isOnServer = false)
        assertEquals(RefusalReason.TARGET_NOT_ACCEPTED, reason, "409 przy wysłaniu zmiany przyjętego zgłoszenia")
    }

    @Test
    fun takesVersionFromReply() {
        val versions =
            listOf(
                ServerReply.Ok(submission),
                ServerReply.Ok(ServerEdit.Saved(submission)),
                ServerReply.Ok(ServerEdit.Conflict(submission)),
                ServerReply.Missing,
            ).map { versionOf(it) }

        assertEquals(listOf(7, 7, null, null), versions, "wersja tylko z przyjętych odpowiedzi")
    }
}

private val submission =
    Submission(
        id = "s1",
        version = 7,
        status = SubmissionStatus.SENT,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        content =
            SubmissionContent(
                kind = SubmissionKind.PRECISE,
                location = GeoPoint(longitude = 17.06209, latitude = 51.10785),
                photoIds = listOf("p1"),
            ),
    )

private const val OUTSIDE = "urn:dostepny-kampus:poza-terenem-pwr"
