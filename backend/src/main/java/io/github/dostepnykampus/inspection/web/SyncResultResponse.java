/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;
import io.github.dostepnykampus.inspection.application.SyncSubmissionOperations.Result;
import java.net.URI;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;

/**
 * Wynik jednej operacji z paczki, schematy AppliedResult i RejectedResult w OpenAPI.
 *
 * @param clientOperationId Identyfikator operacji z żądania
 * @param outcome Rodzaj wyniku: APPLIED, CONFLICT albo REJECTED
 * @param submission Zgłoszenie po zapisie lub przy konflikcie, poza tym null
 * @param problem Powód odrzucenia albo null przy zapisie
 * @since 0.1.0
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
record SyncResultResponse(
    UUID clientOperationId, String outcome, @JsonRawValue @Nullable String submission,
    @Nullable Reason problem
) {

    /**
     * Wynik operacji zapisanej.
     *
     * @param id Identyfikator operacji z żądania
     * @return Wynik APPLIED
     */
    static SyncResultResponse applied(final UUID id) {
        return new SyncResultResponse(id, "APPLIED", null, null);
    }

    /**
     * Wynik operacji odrzuconej.
     *
     * @param id Identyfikator operacji z żądania
     * @param status Kod z odpowiedzi HTTP, jaką dałaby operacja wysłana osobno
     * @param detail Opis dla klienta
     * @return Wynik REJECTED z powodem
     */
    static SyncResultResponse rejected(
        final UUID id, final HttpStatus status, final String detail
    ) {
        return new SyncResultResponse(
            id, "REJECTED", null, new Reason(status.getReasonPhrase(), status.value(), detail, null)
        );
    }

    /**
     * Wynik operacji zgłoszenia; kod odmowy jak w odpowiedzi HTTP na ten sam błąd.
     *
     * @param id Identyfikator operacji z żądania
     * @param result Wynik zapisu zgłoszenia
     * @return Wynik APPLIED, CONFLICT albo REJECTED
     */
    static SyncResultResponse submission(final UUID id, final Result result) {
        return switch (result) {
            case Result.Applied applied -> new SyncResultResponse(
                id, "APPLIED", applied.submission(), null
            );
            case Result.Conflict conflict -> new SyncResultResponse(
                id, "CONFLICT", conflict.submission(), null
            );
            case Result.Rejected rejected -> SyncResultResponse.refused(id, rejected);
            case null -> throw new IllegalStateException("Brak wyniku operacji zgłoszenia");
        };
    }

    private static SyncResultResponse refused(final UUID id, final Result.Rejected rejected) {
        final HttpStatus status = switch (rejected.refusal()) {
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case MISSING -> HttpStatus.NOT_FOUND;
            case INVALID -> HttpStatus.BAD_REQUEST;
        };
        return new SyncResultResponse(
            id, "REJECTED", null,
            new Reason(
                status.getReasonPhrase(), status.value(), rejected.detail(), rejected.type()
            )
        );
    }

    /**
     * Powód odrzucenia operacji, schemat Problem w OpenAPI.
     *
     * @param title Krótki opis rodzaju błędu
     * @param status Kod odpowiedzi HTTP
     * @param detail Opis tego wystąpienia błędu
     * @param type Rodzaj błędu albo null, gdy domyślny
     * @since 0.1.0
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Reason(String title, int status, String detail, @Nullable URI type) {
    }
}
