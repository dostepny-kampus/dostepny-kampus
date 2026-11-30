/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.core.data.server

import io.github.dostepnykampus.core.network.ApiResult
import io.github.dostepnykampus.core.network.submission.SubmissionEdit

/**
 * Odpowiedź serwera z wyniku klienta HTTP: treść przez [content], brak zasobu jako [ServerReply.Missing], brak
 * połączenia jako [ServerReply.Offline], błąd serwera jako [ServerReply.Fault] z kodem HTTP i typem problemu.
 *
 * Wymagania: NFR-10
 */
internal fun <T, R> ApiResult<T>.toReply(content: (T) -> R): ServerReply<R> =
    when (this) {
        is ApiResult.Success -> ServerReply.Ok(content(value))
        ApiResult.NotFound -> ServerReply.Missing
        is ApiResult.NetworkError -> ServerReply.Offline
        is ApiResult.ServerError -> ServerReply.Fault(code = code, problemType = problemType)
    }

/** Wynik edycji zgłoszenia bez typów klienta HTTP. Wymagania: US9.3, BR-10 */
internal fun SubmissionEdit.toServerEdit(): ServerEdit =
    when (this) {
        is SubmissionEdit.Saved -> ServerEdit.Saved(submission)
        is SubmissionEdit.Conflict -> ServerEdit.Conflict(server)
    }

/**
 * Ta sama odpowiedź z treścią zamienioną przez [content]; brak zasobu, brak połączenia i błąd serwera bez zmian.
 */
internal fun <T, R> ServerReply<T>.map(content: (T) -> R): ServerReply<R> =
    when (this) {
        is ServerReply.Ok -> ServerReply.Ok(content(value))
        ServerReply.Missing -> ServerReply.Missing
        ServerReply.Offline -> ServerReply.Offline
        is ServerReply.Fault -> this
    }
