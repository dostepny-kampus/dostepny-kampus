/*
 * Dostępny Kampus
 * Author: Vladyslav Yevkov
 * Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko
 */
package io.github.dostepnykampus.inspection.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.dostepnykampus.shared.error.InvalidInput;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.JsonNode;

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
    UUID clientOperationId, String outcome, @Nullable JsonNode submission, @Nullable Reason problem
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

    static SyncResultResponse invalid(final UUID id, final InvalidInput error) {
        final HttpStatus status = HttpStatus.BAD_REQUEST;
        return new SyncResultResponse(
            id, "REJECTED", null,
            new Reason(
                status.getReasonPhrase(), status.value(),
                Objects.requireNonNull(error.getMessage()), error.type().orElse(null)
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
