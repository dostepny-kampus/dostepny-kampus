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
import java.util.Objects;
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

    static SyncResultResponse submission(final UUID id, final Result result) {
        final HttpStatus status = HttpStatus.valueOf(result.status());
        return switch (status) {
            case OK -> new SyncResultResponse(id, "APPLIED", result.submission(), null);
            case CONFLICT -> new SyncResultResponse(
                id, "CONFLICT", result.submission(), null
            );
            default -> new SyncResultResponse(
                id, "REJECTED", null,
                new Reason(
                    status.getReasonPhrase(), result.status(),
                    Objects.requireNonNullElse(result.detail(), ""), result.type()
                )
            );
        };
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
